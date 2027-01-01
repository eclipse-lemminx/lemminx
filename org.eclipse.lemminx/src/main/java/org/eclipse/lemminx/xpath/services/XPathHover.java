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

import java.util.EnumSet;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lemminx.xpath.XPathAtomicType;
import org.eclipse.lemminx.xpath.XPathAxis;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lemminx.xpath.XPathFunction;
import org.eclipse.lemminx.xpath.XPathFunctionCatalog;
import org.eclipse.lemminx.xpath.XPathKindTestEntry;
import org.eclipse.lemminx.xpath.XPathOperator;
import org.eclipse.lemminx.xpath.XPathVariable;
import org.eclipse.lemminx.xpath.parser.XPathTokenType;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.MarkupContent;
import org.eclipse.lsp4j.MarkupKind;

/**
 * XPath hover feature: uses XPathSymbol to map the token under the cursor to its
 * documentation from the JSON catalog (axes, operators, kind tests, atomic types,
 * functions) or from XSLT definitions (variables, local functions).
 */
public class XPathHover {

	private final XPathContextManager contextManager;

	public XPathHover(XPathContextManager contextManager) {
		this.contextManager = contextManager;
	}

	public Hover doHover(DOMAttr attr, int offset, SharedSettings settings) {
		if (attr == null || contextManager.getProvider(attr) == null) {
			return null;
		}

		XPathSymbol symbol = XPathSymbol.findAt(attr, offset);
		if (symbol == null) {
			return null;
		}

		DOMDocument xmlDoc = attr.getOwnerElement() != null
				? attr.getOwnerElement().getOwnerDocument() : null;
		if (xmlDoc == null) {
			return null;
		}

		boolean markdown = settings.getHoverSettings().canSupportMarkupKind(MarkupKind.MARKDOWN);

		switch (symbol.getKind()) {
			case VARIABLE:
				return getVariableHover(attr, symbol, xmlDoc, markdown);
			case FUNCTION:
				return getFunctionHover(attr, symbol, xmlDoc, markdown);
			case ELEMENT:
			case ATTRIBUTE:
				return getStepHover(attr, symbol, xmlDoc, markdown);
			case TYPE:
				return getTypeHover(symbol, xmlDoc, markdown);
			case KEYWORD:
				return getKeywordHover(symbol, xmlDoc, markdown);
			default:
				return null;
		}
	}

	private Hover getVariableHover(DOMAttr attr, XPathSymbol symbol, DOMDocument xmlDoc, boolean markdown) {
		String varName = symbol.getLocalName();
		XPathVariable[] localVar = { null };
		contextManager.collectVariables(attr, var -> {
			if (var.getName().equals(varName)) {
				localVar[0] = var;
				return false;
			}
			return true;
		});

		if (localVar[0] != null) {
			MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT,
					localVar[0].toHoverMarkdown());
			Hover hover = new Hover(mc);
			hover.setRange(XMLPositionUtility.createRange(symbol.getFullStart(), symbol.getEnd(), xmlDoc));
			return hover;
		}
		return null;
	}

	private Hover getFunctionHover(DOMAttr attr, XPathSymbol symbol, DOMDocument xmlDoc, boolean markdown) {
		String funcName = symbol.getLocalName();
		String qualifiedName = symbol.getQualifiedName();

		// Try built-in function from catalog
		XPathFunction fn = XPathFunctionCatalog.getInstance().getFunction(qualifiedName);
		if (fn != null) {
			MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT,
					fn.toHoverMarkdown());
			Hover hover = new Hover(mc);
			hover.setRange(XMLPositionUtility.createRange(symbol.getStart(), symbol.getEnd(), xmlDoc));
			return hover;
		}

		// Try local XSLT function
		XPathFunction[] localFunc = { null };
		contextManager.collectFunctions(attr, fnLocal -> {
			if (fnLocal.getName().equals(qualifiedName) || fnLocal.getName().equals(funcName)) {
				localFunc[0] = fnLocal;
				return false;
			}
			return true;
		});

		if (localFunc[0] != null) {
			MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT,
					localFunc[0].toHoverMarkdown());
			Hover hover = new Hover(mc);
			hover.setRange(XMLPositionUtility.createRange(symbol.getStart(), symbol.getEnd(), xmlDoc));
			return hover;
		}

		return null;
	}

	private Hover getStepHover(DOMAttr attr, XPathSymbol symbol, DOMDocument xmlDoc, boolean markdown) {
		String stepName = symbol.getLocalName();
		String xpathPrefix = symbol.getPathPrefix();
		boolean isAttribute = symbol.getKind() == XPathSymbol.Kind.ATTRIBUTE;

		String content = contextManager.getStepHover(attr, xpathPrefix, stepName, isAttribute, markdown);
		if (content == null) {
			return null;
		}

		MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, content);
		Hover hover = new Hover(mc);
		hover.setRange(XMLPositionUtility.createRange(symbol.getStart(), symbol.getEnd(), xmlDoc));
		return hover;
	}

	private Hover getTypeHover(XPathSymbol symbol, DOMDocument xmlDoc, boolean markdown) {
		String localName = symbol.getLocalName();
		String qualifiedName = symbol.getQualifiedName();

		// Try xs: atomic type first
		XPathAtomicType atomicType = XPathFunctionCatalog.getInstance().getAtomicType("xs:" + localName);
		if (atomicType != null) {
			MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT,
					atomicType.toHoverMarkdown());
			Hover hover = new Hover(mc);
			hover.setRange(XMLPositionUtility.createRange(symbol.getStart(), symbol.getEnd(), xmlDoc));
			return hover;
		}

		return null;
	}

	private Hover getKeywordHover(XPathSymbol symbol, DOMDocument xmlDoc, boolean markdown) {
		XPathTokenType type = symbol.getTokenType();
		String text = symbol.getLocalName();

		String content = resolveKeywordHover(type, text);
		if (content == null) {
			return null;
		}

		MarkupContent mc = new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, content);
		Hover hover = new Hover(mc);
		hover.setRange(XMLPositionUtility.createRange(symbol.getStart(), symbol.getEnd(), xmlDoc));
		return hover;
	}

	private String resolveKeywordHover(XPathTokenType type, String text) {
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
			// --- Kind tests (catalog) ---
			case KeywordNode:                  return kindTestHover("node()");
			case KeywordElement:               return kindTestHover("element()");
			case KeywordText:                  return kindTestHover("text()");
			case KeywordComment:               return kindTestHover("comment()");
			case KeywordProcessingInstruction: return kindTestHover("processing-instruction()");
			case KeywordDocumentNode:          return kindTestHover("document-node()");
			case KeywordNamespaceNode:         return kindTestHover("namespace-node()");
			case KeywordSchemaElement:         return kindTestHover("schema-element()");
			case KeywordSchemaAttribute:       return kindTestHover("schema-attribute()");
			case KeywordItem:                  return kindTestHover("item()");
			case KeywordEmptySequence:         return kindTestHover("empty-sequence()");
			case KeywordFunction:              return kindTestHover("function(*)");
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
			default:
				return null;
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
}
