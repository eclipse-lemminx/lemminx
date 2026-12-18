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
package org.eclipse.lemminx.xpath.parser;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.lemminx.xpath.XPathAtomicOrUnionType;
import org.eclipse.lemminx.xpath.XPathExpression;
import org.eclipse.lemminx.xpath.XPathFunctionTest;
import org.eclipse.lemminx.xpath.XPathKindTest;
import org.eclipse.lemminx.xpath.XPathNode;
import org.eclipse.lemminx.xpath.XPathParenthesizedItemType;
import org.eclipse.lemminx.xpath.XPathSequenceType;
import org.eclipse.lemminx.xpath.XPathKindTest.KindTestKind;

/**
 * Fault-tolerant parser for XPath 3.0 expressions embedded in XML attribute values.
 *
 * <p>The parser produces an {@link XPathExpression} AST that covers the SequenceType
 * grammar (XPath 3.0 §2.5.4). It is designed to be called <em>lazily</em>: only when
 * a language feature (completion, hover, diagnostics) needs to inspect the structure
 * of an XPath expression inside an attribute value. XML document loading does not
 * invoke this parser.</p>
 *
 * <p>The parser is a singleton: all state is confined to the per-call
 * {@link ParseContext} helper, making the singleton thread-safe.</p>
 *
 * <p>Example usage inside a completion participant for {@code assert/@test}:</p>
 * <pre>
 * DOMAttr attr = ...;
 * DOMRange valueRange = attr.getNodeAttrValue();
 * if (valueRange == null) return;
 * int valueStart = valueRange.getStart() + 1; // skip opening quote
 * int valueEnd   = valueRange.getEnd()   - 1; // skip closing quote
 * CharSequence exprText = attr.getOwnerDocument()
 *         .getTextSequence().subSequence(valueStart, valueEnd);
 * XPathExpression xpath = XPathParser.getInstance().parse(exprText, valueStart);
 * // All AST node offsets are absolute, matching the XML document offsets.
 * </pre>
 *
 * <p>Grammar implemented (XPath 3.0 §2.5.4 SequenceType):</p>
 * <pre>
 * SequenceType       ::= ("empty-sequence" "(" ")")
 *                      | (ItemType OccurrenceIndicator?)
 * OccurrenceIndicator ::= "?" | "*" | "+"
 * ItemType           ::= KindTest | ("item" "()" ) | FunctionTest
 *                      | AtomicOrUnionType | ParenthesizedItemType
 * KindTest           ::= DocumentTest | ElementTest | AttributeTest
 *                      | SchemaElementTest | SchemaAttributeTest
 *                      | PITest | CommentTest | TextTest
 *                      | NamespaceNodeTest | AnyKindTest
 * </pre>
 *
 * @see XPathExpression
 * @see XPathScanner
 */
public class XPathParser {

	private static final XPathParser INSTANCE = new XPathParser();

	/**
	 * Returns the singleton parser instance.
	 *
	 * @return the parser.
	 */
	public static XPathParser getInstance() {
		return INSTANCE;
	}

	private XPathParser() {
	}

	/**
	 * Parses an XPath expression into an {@link XPathExpression} AST.
	 *
	 * <p>The {@code initialOffset} is the absolute position of the first character
	 * of {@code text} within the containing XML document. All offsets in the
	 * produced AST are absolute, matching those produced by the XML DOM parser.</p>
	 *
	 * @param text          the XPath expression text.
	 * @param initialOffset the absolute document offset of the first character.
	 * @return the parsed document (never {@code null}; may contain errors).
	 */
	public XPathExpression parse(CharSequence text, int initialOffset) {
		XPathExpression document = new XPathExpression(text, initialOffset);
		if (text.length() == 0) {
			return document;
		}
		ParseContext ctx = new ParseContext(XPathScanner.createScanner(text, initialOffset), document);
		if (!ctx.at(XPathTokenType.EOS)) {
			XPathSequenceType seq = parseSequenceType(ctx);
			if (seq != null) {
				document.addChild(seq);
			}
			// Fault-tolerant: report unexpected trailing content (e.g. "xs:string garbage")
			if (!ctx.at(XPathTokenType.EOS)) {
				document.addError("Unexpected token after sequence type: '" + ctx.token + "'",
						ctx.tokenOffset(), ctx.errorEnd());
			}
		}
		return document;
	}

	// -------------------------------------------------------------------------
	// SequenceType grammar
	// -------------------------------------------------------------------------

	private XPathSequenceType parseSequenceType(ParseContext ctx) {
		int start = ctx.tokenOffset();

		// empty-sequence()
		if (ctx.at(XPathTokenType.KeywordEmptySequence)) {
			ctx.advance();
			ctx.consume(XPathTokenType.OpenParen);
			int closeParen = ctx.consume(XPathTokenType.CloseParen);
			XPathSequenceType seq = new XPathSequenceType(start, ctx.lastEnd, true, -1, null);
			seq.setClosed(closeParen != -1);
			return seq;
		}

		// ItemType OccurrenceIndicator?
		XPathNode itemType = parseItemType(ctx);
		if (itemType == null) {
			return null;
		}
		int occOffset = -1;
		XPathTokenType occType = null;
		if (ctx.at(XPathTokenType.Question) || ctx.at(XPathTokenType.Star) || ctx.at(XPathTokenType.Plus)) {
			occOffset = ctx.tokenOffset();
			occType = ctx.token;
			ctx.advance();
		}
		int end = occOffset != -1 ? ctx.lastEnd : itemType.getEnd();
		XPathSequenceType seq = new XPathSequenceType(start, end, false, occOffset, occType);
		seq.addChild(itemType);
		return seq;
	}

	private XPathNode parseItemType(ParseContext ctx) {
		if (ctx.depth >= ParseContext.MAX_DEPTH) {
			ctx.document.addError("Expression nesting too deep", ctx.tokenOffset(), ctx.errorEnd());
			return null;
		}
		ctx.depth++;
		try {
			switch (ctx.token) {
				case KeywordNode:
					return parseSimpleKindTest(ctx, KindTestKind.AnyKind);
				case KeywordText:
					return parseSimpleKindTest(ctx, KindTestKind.Text);
				case KeywordComment:
					return parseSimpleKindTest(ctx, KindTestKind.Comment);
				case KeywordNamespaceNode:
					return parseSimpleKindTest(ctx, KindTestKind.NamespaceNode);
				case KeywordItem:
					return parseSimpleKindTest(ctx, KindTestKind.Item);
				case KeywordElement:
					return parseElementTest(ctx);
				case KeywordAttribute:
					return parseAttributeTest(ctx);
				case KeywordDocumentNode:
					return parseDocumentTest(ctx);
				case KeywordSchemaElement:
					return parseSchemaElementTest(ctx);
				case KeywordSchemaAttribute:
					return parseSchemaAttributeTest(ctx);
				case KeywordProcessingInstruction:
					return parsePITest(ctx);
				case KeywordFunction:
					return parseFunctionTest(ctx);
				case OpenParen:
					return parseParenthesizedItemType(ctx);
				default:
					if (isNameOrKeyword(ctx.token)) {
						return parseAtomicOrUnionType(ctx);
					}
					ctx.document.addError("Expected an item type", ctx.tokenOffset(), ctx.errorEnd());
					return null;
			}
		} finally {
			ctx.depth--;
		}
	}

	// --- Simple kind tests (no parameters): node(), text(), comment(), namespace-node(), item() ---

	private XPathKindTest parseSimpleKindTest(ParseContext ctx, KindTestKind kind) {
		int start = ctx.tokenOffset();
		ctx.advance();
		int openParen = ctx.consume(XPathTokenType.OpenParen);
		int closeParen = ctx.consume(XPathTokenType.CloseParen);
		XPathKindTest kt = new XPathKindTest(start, ctx.lastEnd, kind);
		kt.setOpenParenOffset(openParen);
		kt.setCloseParenOffset(closeParen);
		kt.setClosed(closeParen != -1);
		return kt;
	}

	// --- ElementTest: element "(" (ElementNameOrWildcard ("," TypeName "?"?)?)? ")" ---

	private XPathKindTest parseElementTest(ParseContext ctx) {
		int start = ctx.tokenOffset();
		ctx.advance();
		int openParen = ctx.consume(XPathTokenType.OpenParen);
		XPathKindTest kt = new XPathKindTest(start, -1, KindTestKind.Element);
		kt.setOpenParenOffset(openParen);

		if (!ctx.at(XPathTokenType.CloseParen) && !ctx.at(XPathTokenType.EOS)) {
			if (ctx.at(XPathTokenType.Star)) {
				kt.setWildcardName(true);
				ctx.advance();
			} else {
				int[] nameOffsets = new int[4];
				parseEQName(ctx, nameOffsets);
				kt.setNameOffsets(nameOffsets[0], nameOffsets[1], nameOffsets[2], nameOffsets[3]);
			}
			if (ctx.at(XPathTokenType.Comma)) {
				ctx.advance();
				int[] typeOffsets = new int[4];
				parseEQName(ctx, typeOffsets);
				kt.setTypeOffsets(typeOffsets[0], typeOffsets[1], typeOffsets[2], typeOffsets[3]);
				if (ctx.at(XPathTokenType.Question)) {
					kt.setTypeNillable(true);
					ctx.advance();
				}
			}
		}
		int closeParen = ctx.consume(XPathTokenType.CloseParen);
		kt.setCloseParenOffset(closeParen);
		kt.setEnd(ctx.lastEnd);
		kt.setClosed(closeParen != -1);
		return kt;
	}

	// --- AttributeTest: attribute "(" (AttribNameOrWildcard ("," TypeName)?)? ")" ---

	private XPathKindTest parseAttributeTest(ParseContext ctx) {
		int start = ctx.tokenOffset();
		ctx.advance();
		int openParen = ctx.consume(XPathTokenType.OpenParen);
		XPathKindTest kt = new XPathKindTest(start, -1, KindTestKind.Attribute);
		kt.setOpenParenOffset(openParen);

		if (!ctx.at(XPathTokenType.CloseParen) && !ctx.at(XPathTokenType.EOS)) {
			if (ctx.at(XPathTokenType.Star)) {
				kt.setWildcardName(true);
				ctx.advance();
			} else {
				int[] nameOffsets = new int[4];
				parseEQName(ctx, nameOffsets);
				kt.setNameOffsets(nameOffsets[0], nameOffsets[1], nameOffsets[2], nameOffsets[3]);
			}
			if (ctx.at(XPathTokenType.Comma)) {
				ctx.advance();
				int[] typeOffsets = new int[4];
				parseEQName(ctx, typeOffsets);
				kt.setTypeOffsets(typeOffsets[0], typeOffsets[1], typeOffsets[2], typeOffsets[3]);
				// Note: no trailing '?' for attribute type (unlike element)
			}
		}
		int closeParen = ctx.consume(XPathTokenType.CloseParen);
		kt.setCloseParenOffset(closeParen);
		kt.setEnd(ctx.lastEnd);
		kt.setClosed(closeParen != -1);
		return kt;
	}

	// --- DocumentTest: document-node "(" (ElementTest | SchemaElementTest)? ")" ---

	private XPathKindTest parseDocumentTest(ParseContext ctx) {
		int start = ctx.tokenOffset();
		ctx.advance();
		int openParen = ctx.consume(XPathTokenType.OpenParen);
		XPathKindTest kt = new XPathKindTest(start, -1, KindTestKind.DocumentNode);
		kt.setOpenParenOffset(openParen);

		if (ctx.at(XPathTokenType.KeywordElement)) {
			kt.addChild(parseElementTest(ctx));
		} else if (ctx.at(XPathTokenType.KeywordSchemaElement)) {
			kt.addChild(parseSchemaElementTest(ctx));
		}

		int closeParen = ctx.consume(XPathTokenType.CloseParen);
		kt.setCloseParenOffset(closeParen);
		kt.setEnd(ctx.lastEnd);
		kt.setClosed(closeParen != -1);
		return kt;
	}

	// --- SchemaElementTest: schema-element "(" ElementDeclaration ")" ---

	private XPathKindTest parseSchemaElementTest(ParseContext ctx) {
		int start = ctx.tokenOffset();
		ctx.advance();
		int openParen = ctx.consume(XPathTokenType.OpenParen);
		XPathKindTest kt = new XPathKindTest(start, -1, KindTestKind.SchemaElement);
		kt.setOpenParenOffset(openParen);

		if (ctx.at(XPathTokenType.CloseParen) || ctx.at(XPathTokenType.EOS)) {
			ctx.document.addError("schema-element() requires a declaration name", ctx.tokenOffset(), ctx.errorEnd());
		} else {
			int[] nameOffsets = new int[4];
			parseEQName(ctx, nameOffsets);
			kt.setNameOffsets(nameOffsets[0], nameOffsets[1], nameOffsets[2], nameOffsets[3]);
		}
		int closeParen = ctx.consume(XPathTokenType.CloseParen);
		kt.setCloseParenOffset(closeParen);
		kt.setEnd(ctx.lastEnd);
		kt.setClosed(closeParen != -1);
		return kt;
	}

	// --- SchemaAttributeTest: schema-attribute "(" AttributeDeclaration ")" ---

	private XPathKindTest parseSchemaAttributeTest(ParseContext ctx) {
		int start = ctx.tokenOffset();
		ctx.advance();
		int openParen = ctx.consume(XPathTokenType.OpenParen);
		XPathKindTest kt = new XPathKindTest(start, -1, KindTestKind.SchemaAttribute);
		kt.setOpenParenOffset(openParen);

		if (ctx.at(XPathTokenType.CloseParen) || ctx.at(XPathTokenType.EOS)) {
			ctx.document.addError("schema-attribute() requires a declaration name", ctx.tokenOffset(), ctx.errorEnd());
		} else {
			int[] nameOffsets = new int[4];
			parseEQName(ctx, nameOffsets);
			kt.setNameOffsets(nameOffsets[0], nameOffsets[1], nameOffsets[2], nameOffsets[3]);
		}
		int closeParen = ctx.consume(XPathTokenType.CloseParen);
		kt.setCloseParenOffset(closeParen);
		kt.setEnd(ctx.lastEnd);
		kt.setClosed(closeParen != -1);
		return kt;
	}

	// --- PITest: processing-instruction "(" (NCName | StringLiteral)? ")" ---

	private XPathKindTest parsePITest(ParseContext ctx) {
		int start = ctx.tokenOffset();
		ctx.advance();
		int openParen = ctx.consume(XPathTokenType.OpenParen);
		XPathKindTest kt = new XPathKindTest(start, -1, KindTestKind.PI);
		kt.setOpenParenOffset(openParen);

		if (isNameOrKeyword(ctx.token)) {
			kt.setPITarget(ctx.tokenOffset(), ctx.tokenEnd(), false);
			ctx.advance();
		} else if (ctx.at(XPathTokenType.StringLiteral)) {
			kt.setPITarget(ctx.tokenOffset(), ctx.tokenEnd(), true);
			ctx.advance();
		}
		int closeParen = ctx.consume(XPathTokenType.CloseParen);
		kt.setCloseParenOffset(closeParen);
		kt.setEnd(ctx.lastEnd);
		kt.setClosed(closeParen != -1);
		return kt;
	}

	// --- FunctionTest ---
	// AnyFunctionTest   ::= "function" "(" "*" ")"
	// TypedFunctionTest ::= "function" "(" (SequenceType ("," SequenceType)*)? ")" "as" SequenceType

	private XPathFunctionTest parseFunctionTest(ParseContext ctx) {
		int start = ctx.tokenOffset();
		ctx.advance();
		int openParen = ctx.consume(XPathTokenType.OpenParen);

		if (ctx.at(XPathTokenType.Star)) {
			ctx.advance();
			int closeParen = ctx.consume(XPathTokenType.CloseParen);
			return new XPathFunctionTest(start, ctx.lastEnd, true, openParen, closeParen, -1);
		}

		// Collect parameter SequenceTypes
		List<XPathSequenceType> params = new ArrayList<>();
		if (!ctx.at(XPathTokenType.CloseParen) && !ctx.at(XPathTokenType.EOS)) {
			XPathSequenceType param = parseSequenceType(ctx);
			if (param != null) {
				params.add(param);
			}
			while (ctx.at(XPathTokenType.Comma)) {
				ctx.advance();
				param = parseSequenceType(ctx);
				if (param != null) {
					params.add(param);
				}
			}
		}
		int closeParen = ctx.consume(XPathTokenType.CloseParen);

		int asOffset = -1;
		XPathSequenceType resultType = null;
		if (ctx.at(XPathTokenType.KeywordAs)) {
			asOffset = ctx.tokenOffset();
			ctx.advance();
			resultType = parseSequenceType(ctx);
		} else {
			ctx.document.addError("Missing 'as' return type for function test", ctx.tokenOffset(), ctx.errorEnd());
		}

		XPathFunctionTest ft = new XPathFunctionTest(start, ctx.lastEnd, false, openParen, closeParen, asOffset);
		for (XPathSequenceType p : params) {
			ft.addParameterType(p);
		}
		ft.setResultType(resultType);
		return ft;
	}

	// --- ParenthesizedItemType: "(" ItemType ")" ---

	private XPathParenthesizedItemType parseParenthesizedItemType(ParseContext ctx) {
		int start = ctx.tokenOffset();
		int openParen = ctx.consume(XPathTokenType.OpenParen);
		XPathNode itemType = parseItemType(ctx);
		int closeParen = ctx.consume(XPathTokenType.CloseParen);
		XPathParenthesizedItemType node = new XPathParenthesizedItemType(start, ctx.lastEnd, openParen, closeParen);
		if (itemType != null) {
			node.addChild(itemType);
		}
		return node;
	}

	// --- AtomicOrUnionType: EQName ---

	private XPathAtomicOrUnionType parseAtomicOrUnionType(ParseContext ctx) {
		int start = ctx.tokenOffset();
		int[] offsets = new int[4];
		parseEQName(ctx, offsets);
		return new XPathAtomicOrUnionType(start, ctx.lastEnd,
				offsets[0], offsets[1], offsets[2], offsets[3]);
	}

	// -------------------------------------------------------------------------
	// EQName helper: reads QName = (NCName ":")? NCName
	// Sets offsets[0..3] = prefixStart, prefixEnd, localStart, localEnd.
	// offsets[0] = -1 if no prefix.
	// -------------------------------------------------------------------------

	private void parseEQName(ParseContext ctx, int[] offsets) {
		if (!isNameOrKeyword(ctx.token)) {
			ctx.document.addError("Expected a name", ctx.tokenOffset(), ctx.errorEnd());
			// Consume the invalid token so the caller can still find the closing paren,
			// but do NOT consume CloseParen or EOS — that would break the outer construct.
			if (ctx.token != XPathTokenType.CloseParen && ctx.token != XPathTokenType.EOS) {
				ctx.advance();
			}
			offsets[0] = -1; offsets[1] = -1; offsets[2] = -1; offsets[3] = -1;
			return;
		}
		int firstStart = ctx.tokenOffset();
		int firstEnd = ctx.tokenEnd();
		ctx.advance();

		if (ctx.at(XPathTokenType.Colon)) {
			ctx.advance();
			if (isNameOrKeyword(ctx.token)) {
				int localStart = ctx.tokenOffset();
				int localEnd = ctx.tokenEnd();
				ctx.advance();
				offsets[0] = firstStart;
				offsets[1] = firstEnd;
				offsets[2] = localStart;
				offsets[3] = localEnd;
			} else {
				ctx.document.addError("Expected local name after ':'", ctx.tokenOffset(), ctx.errorEnd());
				offsets[0] = -1;
				offsets[1] = -1;
				offsets[2] = firstStart;
				offsets[3] = firstEnd;
			}
		} else {
			offsets[0] = -1;
			offsets[1] = -1;
			offsets[2] = firstStart;
			offsets[3] = firstEnd;
		}
	}

	// -------------------------------------------------------------------------
	// Token classification helpers
	// -------------------------------------------------------------------------

	private static boolean isNameOrKeyword(XPathTokenType token) {
		return token == XPathTokenType.NCName || isKeyword(token);
	}

	private static boolean isKeyword(XPathTokenType token) {
		switch (token) {
			case KeywordNode:
			case KeywordElement:
			case KeywordAttribute:
			case KeywordDocumentNode:
			case KeywordSchemaElement:
			case KeywordSchemaAttribute:
			case KeywordProcessingInstruction:
			case KeywordComment:
			case KeywordText:
			case KeywordNamespaceNode:
			case KeywordItem:
			case KeywordEmptySequence:
			case KeywordFunction:
			case KeywordMap:
			case KeywordArray:
			case KeywordAncestor:
			case KeywordAncestorOrSelf:
			case KeywordChild:
			case KeywordDescendant:
			case KeywordDescendantOrSelf:
			case KeywordFollowing:
			case KeywordFollowingSibling:
			case KeywordNamespace:
			case KeywordParent:
			case KeywordPreceding:
			case KeywordPrecedingSibling:
			case KeywordSelf:
			case KeywordFor:
			case KeywordLet:
			case KeywordIn:
			case KeywordReturn:
			case KeywordEvery:
			case KeywordSome:
			case KeywordSatisfies:
			case KeywordIf:
			case KeywordThen:
			case KeywordElse:
			case KeywordAnd:
			case KeywordOr:
			case KeywordDiv:
			case KeywordIDiv:
			case KeywordMod:
			case KeywordUnion:
			case KeywordIntersect:
			case KeywordExcept:
			case KeywordInstance:
			case KeywordOf:
			case KeywordTreat:
			case KeywordAs:
			case KeywordCastable:
			case KeywordCast:
			case KeywordIs:
				return true;
			default:
				return false;
		}
	}

	// -------------------------------------------------------------------------
	// ParseContext: holds per-parse state so the singleton stays stateless.
	// -------------------------------------------------------------------------

	private static final class ParseContext {

		static final int MAX_DEPTH = 50;

		final XPathScanner scanner;
		final XPathExpression document;
		XPathTokenType token;

		/** End offset of the last consumed or advanced-past token. */
		int lastEnd;

		/** Current nesting depth, incremented in parseItemType and checked against MAX_DEPTH. */
		int depth = 0;

		ParseContext(XPathScanner scanner, XPathExpression document) {
			this.scanner = scanner;
			this.document = document;
			advance();
		}

		/**
		 * Advances past the current token, skipping whitespace and XPath comments.
		 * Records an error when a comment is unterminated.
		 */
		void advance() {
			lastEnd = scanner.getTokenEnd();
			XPathTokenType t;
			do {
				t = scanner.scan();
				if (t == XPathTokenType.Comment && scanner.isLastCommentUnterminated()) {
					document.addError("Unterminated XPath comment", scanner.getTokenOffset(),
							scanner.getTokenEnd());
				}
			} while (t == XPathTokenType.Whitespace || t == XPathTokenType.Comment);
			this.token = t;
		}

		boolean at(XPathTokenType type) {
			return token == type;
		}

		int tokenOffset() {
			return scanner.getTokenOffset();
		}

		int tokenEnd() {
			return scanner.getTokenEnd();
		}

		String tokenText() {
			return scanner.getTokenText();
		}

		/**
		 * Returns a safe end offset for an error range: zero-width at EOS (the token
		 * does not exist in the text), actual token end for any other unexpected token.
		 */
		int errorEnd() {
			return token == XPathTokenType.EOS ? tokenOffset() : Math.max(tokenOffset() + 1, tokenEnd());
		}

		/**
		 * Consumes the current token if it matches {@code expected}; records an error
		 * otherwise. Returns the absolute start offset of the consumed token, or
		 * {@code -1} if the token was absent.
		 */
		int consume(XPathTokenType expected) {
			if (token == expected) {
				int offset = scanner.getTokenOffset();
				advance();
				return offset;
			}
			document.addError("Expected '" + expected + "' but found '" + token + "'",
					scanner.getTokenOffset(), errorEnd());
			return -1;
		}
	}
}
