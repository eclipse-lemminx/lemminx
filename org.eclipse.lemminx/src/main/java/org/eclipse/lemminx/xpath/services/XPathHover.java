/*******************************************************************************
* Copyright (c) 2026 IBM Corporation and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     IBM Corporation - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.xpath.services;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lemminx.xpath.IXPathContextProvider;
import org.eclipse.lemminx.xpath.XPathAtomicType;
import org.eclipse.lemminx.xpath.XPathAxis;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lemminx.xpath.XPathFunction;
import org.eclipse.lemminx.xpath.XPathFunctionCatalog;
import org.eclipse.lemminx.xpath.XPathKindTestEntry;
import org.eclipse.lemminx.xpath.XPathOperator;
import org.eclipse.lemminx.xpath.parser.XPathScanner;
import org.eclipse.lemminx.xpath.parser.XPathTokenType;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.MarkupContent;
import org.eclipse.lsp4j.MarkupKind;
import org.eclipse.lsp4j.Range;

/**
 * XPath hover feature: maps the token under the cursor to its documentation
 * from the JSON catalog (axes, operators, kind tests, atomic types, functions).
 */
public class XPathHover {

	private final XPathContextManager contextManager;

	public XPathHover(XPathContextManager contextManager) {
		this.contextManager = contextManager;
	}

	public Hover doHover(DOMAttr attr, int offset, SharedSettings settings) {
		if (attr == null) {
			return null;
		}
		IXPathContextProvider provider = contextManager.getProvider(attr);
		if (provider == null) {
			return null;
		}

		DOMRange valueRange = attr.getNodeAttrValue();
		if (valueRange == null) {
			return null;
		}

		DOMDocument xmlDoc = attr.getOwnerElement() != null
				? attr.getOwnerElement().getOwnerDocument() : null;
		if (xmlDoc == null) {
			return null;
		}

		CharSequence docText = xmlDoc.getTextSequence();
		int valueStart = valueRange.getStart() + 1;
		int rawEnd = valueRange.getEnd();
		// Subtract 1 only when the last character is the closing quote (not for unclosed values).
		char lastChar = rawEnd > 0 && rawEnd <= docText.length() ? docText.charAt(rawEnd - 1) : 0;
		int valueEnd = (lastChar == '"' || lastChar == '\'') ? rawEnd - 1 : rawEnd;
		if (valueStart > valueEnd || offset < valueStart || offset >= valueEnd) {
			return null;
		}

		CharSequence source = docText.subSequence(valueStart, valueEnd);
		XPathScanner scanner = new XPathScanner(source, valueStart);
		// Track the previous two non-whitespace tokens for prefix:localname( detection.
		XPathTokenType prevType1 = null;
		String prevText1 = null;
		XPathTokenType prevType2 = null;
		String prevText2 = null;

		XPathTokenType type = scanner.scan();
		while (type != XPathTokenType.EOS) {
			int tokenStart = scanner.getTokenOffset();
			int tokenEnd   = scanner.getTokenEnd();
			String tokenText = scanner.getTokenText().toString();
			if (tokenStart <= offset && offset < tokenEnd) {
				XPathTokenType next = scanner.scan();
				// Skip whitespace and XPath comments so "count (x)" and "count(:c:)(x)"
				// are still recognized as function calls.
				while (next == XPathTokenType.Whitespace || next == XPathTokenType.Comment) {
					next = scanner.scan();
				}
				// Prefixed function call: cursor on local-name in prefix:localname()
				// e.g. math:pi(), map:get(), array:size()
				// Note: map/array are keywords so prevType2 may not be NCName.
				if (type == XPathTokenType.NCName && next == XPathTokenType.OpenParen
						&& prevType1 == XPathTokenType.Colon && prevText2 != null) {
					XPathFunction fn = XPathFunctionCatalog.getInstance().getFunction(prevText2 + ":" + tokenText);
					if (fn != null) {
						boolean markdown = settings.getHoverSettings().canSupportMarkupKind(MarkupKind.MARKDOWN);
						MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, fn.toHoverMarkdown());
						Hover hover = new Hover(mc);
						hover.setRange(XMLPositionUtility.createRange(tokenStart, tokenEnd, xmlDoc));
						return hover;
					}
				}
				// For plain names (NCName not followed by '('): vocabulary context (XSD/XML)
				// takes priority over the xs: atomic-type fallback, so e.g. "number" in an
				// XSLT select shows the XSD element hover rather than xs:number.
				Hover hover = null;
				if (next != XPathTokenType.OpenParen
						&& (type == XPathTokenType.NCName || isKindTestKeyword(type))) {
					hover = buildStepHover(attr, tokenText, tokenStart, tokenEnd,
							valueStart, docText, xmlDoc, settings);
				}
				if (hover == null) {
					hover = buildHover(type, tokenText, next, tokenStart, tokenEnd, xmlDoc, settings);
				}
				return hover;
			}
			if (type != XPathTokenType.Whitespace) {
				prevType2 = prevType1;
				prevText2 = prevText1;
				prevType1 = type;
				prevText1 = tokenText;
			}
			type = scanner.scan();
		}
		return null;
	}

	private Hover buildStepHover(DOMAttr attr, String stepName, int tokenStart, int tokenEnd,
			int valueStart, CharSequence docText, DOMDocument xmlDoc, SharedSettings settings) {
		// Find the last '/' before the token to determine the xpath prefix
		int slashPos = tokenStart - 1;
		while (slashPos >= valueStart && docText.charAt(slashPos) != '/') {
			slashPos--;
		}
		String xpathPrefix;
		if (slashPos >= valueStart && docText.charAt(slashPos) == '/') {
			// Scan backwards from the slash to extract only the current location path,
			// stopping at whitespace, ')' (end of function/grouping), or operators at
			// depth 0. Predicates ([...]) are included and later stripped by the provider.
			int pathStart = slashPos;
			int depth = 0;
			while (pathStart > valueStart) {
				char c = docText.charAt(pathStart - 1);
				if (depth == 0) {
					if (c == ']') {
						depth++;
						pathStart--;
					} else if (c == ')' || Character.isWhitespace(c)
							|| c == '>' || c == '<' || c == '=' || c == '!'
							|| c == '+' || c == '|' || c == ',' || c == ';') {
						break;
					} else {
						pathStart--;
					}
				} else {
					if (c == ']') depth++;
					else if (c == '[') depth--;
					pathStart--;
				}
			}
			xpathPrefix = docText.subSequence(pathStart, slashPos).toString().trim();
		} else {
			xpathPrefix = "";
		}
		// Check if preceded by '@'
		int prevChar = tokenStart - 1;
		while (prevChar >= valueStart && Character.isWhitespace(docText.charAt(prevChar))) {
			prevChar--;
		}
		boolean isAttribute = prevChar >= valueStart && docText.charAt(prevChar) == '@';

		String content = contextManager.getStepHover(attr, xpathPrefix, stepName, isAttribute);
		if (content == null) {
			return null;
		}
		boolean markdown = settings.getHoverSettings().canSupportMarkupKind(MarkupKind.MARKDOWN);
		MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, content);
		Hover hover = new Hover(mc);
		hover.setRange(XMLPositionUtility.createRange(tokenStart, tokenEnd, xmlDoc));
		return hover;
	}

	private Hover buildHover(XPathTokenType type, String text, XPathTokenType next,
			int tokenStart, int tokenEnd, DOMDocument doc, SharedSettings settings) {
		String content = resolveHoverContent(type, text, next);
		if (content == null) {
			return null;
		}
		boolean markdown = settings.getHoverSettings().canSupportMarkupKind(MarkupKind.MARKDOWN);
		MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, content);
		Hover hover = new Hover(mc);
		Range range = XMLPositionUtility.createRange(tokenStart, tokenEnd, doc);
		hover.setRange(range);
		return hover;
	}

	private String resolveHoverContent(XPathTokenType type, String text, XPathTokenType next) {
		switch (type) {
			// --- Axes (catalog) ---
			case KeywordChild:            return axisHover("child::");
			case KeywordParent:           return axisHover("parent::");
			case KeywordSelf:             return axisHover("self::");
			case KeywordAncestor:         return axisHover("ancestor::");
			case KeywordAncestorOrSelf:   return axisHover("ancestor-or-self::");
			case KeywordDescendant:       return axisHover("descendant::");
			case KeywordDescendantOrSelf: return axisHover("descendant-or-self::");
			case KeywordFollowing:        return axisHover("following::");
			case KeywordFollowingSibling: return axisHover("following-sibling::");
			case KeywordPreceding:        return axisHover("preceding::");
			case KeywordPrecedingSibling: return axisHover("preceding-sibling::");
			case KeywordNamespace:        return axisHover("namespace::");
			case KeywordAttribute:        return axisHover("attribute::");
			// --- Operators (catalog) ---
			case KeywordAnd:       return operatorHover("and");
			case KeywordOr:        return operatorHover("or");
			case KeywordDiv:       return operatorHover("div");
			case KeywordIDiv:      return operatorHover("idiv");
			case KeywordMod:       return operatorHover("mod");
			case KeywordUnion:     return operatorHover("union");
			case KeywordIntersect: return operatorHover("intersect");
			case KeywordExcept:    return operatorHover("except");
			case KeywordInstance:  return operatorHover("instance of");
			case KeywordCast:      return operatorHover("cast as");
			case KeywordCastable:  return operatorHover("castable as");
			case KeywordTreat:     return operatorHover("treat as");
			case KeywordIs:        return operatorHover("is");
			// --- Kind tests (catalog): only show when followed by '(' ---
			case KeywordNode:                  return next == XPathTokenType.OpenParen ? kindTestHover("node()") : null;
			case KeywordElement:               return next == XPathTokenType.OpenParen ? kindTestHover("element()") : null;
			case KeywordText:                  return next == XPathTokenType.OpenParen ? kindTestHover("text()") : null;
			case KeywordComment:               return next == XPathTokenType.OpenParen ? kindTestHover("comment()") : null;
			case KeywordProcessingInstruction: return next == XPathTokenType.OpenParen ? kindTestHover("processing-instruction()") : null;
			case KeywordDocumentNode:          return next == XPathTokenType.OpenParen ? kindTestHover("document-node()") : null;
			case KeywordNamespaceNode:         return next == XPathTokenType.OpenParen ? kindTestHover("namespace-node()") : null;
			case KeywordSchemaElement:         return next == XPathTokenType.OpenParen ? kindTestHover("schema-element()") : null;
			case KeywordSchemaAttribute:       return next == XPathTokenType.OpenParen ? kindTestHover("schema-attribute()") : null;
			case KeywordItem:                  return next == XPathTokenType.OpenParen ? kindTestHover("item()") : null;
			case KeywordEmptySequence:         return next == XPathTokenType.OpenParen ? kindTestHover("empty-sequence()") : null;
			case KeywordFunction:              return next == XPathTokenType.OpenParen ? kindTestHover("function(*)") : null;
			// XPath 3.1 (not in catalog yet)
			case KeywordMap:   return "**map(key, value)**  \nMatches map items (XPath 3.1).";
			case KeywordArray: return "**array(item)**  \nMatches array items (XPath 3.1).";
			// --- Control-flow keywords (not in catalog) ---
			case KeywordFor:       return "**for**  \nFor expression: iterates over a sequence.  \n`for $x in //item return $x/name`";
			case KeywordLet:       return "**let**  \nLet expression: binds a variable to a value.  \n`let $x := count(//item) return $x * 2`";
			case KeywordReturn:    return "**return**  \nIntroduces the result expression of a `for` or `let` expression.";
			case KeywordIf:        return "**if**  \nConditional expression.  \n`if (condition) then trueExpr else falseExpr`";
			case KeywordThen:      return "**then**  \nIntroduces the true-branch of an `if` expression.";
			case KeywordElse:      return "**else**  \nIntroduces the false-branch of an `if` expression.";
			case KeywordSome:      return "**some**  \nExistential quantification. Returns `true` if any item satisfies the condition.  \n`some $x in //item satisfies $x > 0`";
			case KeywordEvery:     return "**every**  \nUniversal quantification. Returns `true` if all items satisfy the condition.  \n`every $x in //item satisfies $x > 0`";
			case KeywordSatisfies: return "**satisfies**  \nIntroduces the condition in a quantified expression.";
			case KeywordIn:        return "**in**  \nSeparates the variable from the sequence.";
			case KeywordAs:        return "**as**  \nUsed in `treat as`, `cast as`, etc.";
			case KeywordOf:        return "**of**  \nSecond word of `instance of`.";
			// --- NCName: xs: type or function call ---
			case NCName:
				return resolveNCNameHover(text, next);
			default:
				return null;
		}
	}

	private static boolean isKindTestKeyword(XPathTokenType type) {
		switch (type) {
			case KeywordNode:
			case KeywordElement:
			case KeywordText:
			case KeywordComment:
			case KeywordProcessingInstruction:
			case KeywordDocumentNode:
			case KeywordNamespaceNode:
			case KeywordSchemaElement:
			case KeywordSchemaAttribute:
			case KeywordEmptySequence:
			case KeywordFunction:
				return true;
			default:
				return false;
		}
	}

	private static String axisHover(String keyword) {
		XPathAxis ax = XPathFunctionCatalog.getInstance().getAxis(keyword);
		return ax != null ? ax.toHoverMarkdown() : null;
	}

	private static String kindTestHover(String keyword) {
		XPathKindTestEntry kt = XPathFunctionCatalog.getInstance().getKindTest(keyword);
		return kt != null ? kt.toHoverMarkdown() : null;
	}

	private static String operatorHover(String keyword) {
		XPathOperator op = XPathFunctionCatalog.getInstance().getOperator(keyword);
		return op != null ? op.toHoverMarkdown() : null;
	}

	private static String resolveNCNameHover(String text, XPathTokenType next) {
		// Function call takes priority: NCName followed by '(' is always a function
		if (next == XPathTokenType.OpenParen) {
			XPathFunction fn = XPathFunctionCatalog.getInstance().getFunction(text);
			if (fn != null) {
				return fn.toHoverMarkdown();
			}
		}
		// xs: atomic type (cursor is on the local part, e.g. "string" in "xs:string")
		XPathAtomicType atomicType = XPathFunctionCatalog.getInstance().getAtomicType("xs:" + text);
		if (atomicType != null) {
			return atomicType.toHoverMarkdown();
		}
		return null;
	}
}
