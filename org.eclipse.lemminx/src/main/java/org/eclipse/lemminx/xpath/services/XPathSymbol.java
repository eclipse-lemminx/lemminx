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
import java.util.Set;
import java.util.function.Predicate;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.xpath.parser.XPathScanner;
import org.eclipse.lemminx.xpath.parser.XPathTokenType;

/** A name or keyword found in an XPath expression. Offsets are document offsets. */
public final class XPathSymbol {

	public enum Kind {
		VARIABLE, FUNCTION, TYPE, ELEMENT, ATTRIBUTE, KEYWORD
	}

	private final Kind kind;
	private final XPathTokenType tokenType;
	private final int fullStart;
	private final int start;
	private final int localStart;
	private final int end;
	private final CharSequence text;
	private final int valueStart;

	private XPathSymbol(Kind kind, XPathTokenType tokenType, int fullStart, int start,
			int localStart, int end, CharSequence text, int valueStart) {
		this.kind = kind;
		this.tokenType = tokenType;
		this.localStart = localStart;
		this.fullStart = fullStart;
		this.start = start;
		this.end = end;
		this.text = text;
		this.valueStart = valueStart;
	}

	public Kind getKind() {
		return kind;
	}

	/** Token type of the local name (used to resolve keyword documentation). */
	public XPathTokenType getTokenType() {
		return tokenType;
	}

	/** Returns the prefix, or null. Creates a String. */
	public String getPrefix() {
		return localStart == start ? null : substring(start, localStart - 1);
	}

	/** Creates a String. */
	public String getLocalName() {
		return substring(localStart, end);
	}

	/** Creates a String. */
	public String getQualifiedName() {
		return substring(start, end);
	}

	/** Compares the qualified name without creating a String. */
	public boolean matches(String qualifiedName) {
		int length = end - start;
		if (qualifiedName.length() != length) {
			return false;
		}
		for (int i = 0; i < length; i++) {
			if (text.charAt(start + i) != qualifiedName.charAt(i)) {
				return false;
			}
		}
		return true;
	}

	private String substring(int from, int to) {
		return text.subSequence(from, to).toString();
	}

	/** Start including the leading '$' or '@'. */
	public int getFullStart() {
		return fullStart;
	}

	/** Start of the qualified name. */
	public int getStart() {
		return start;
	}

	/** Start of the local name (after the prefix and colon, if any). */
	public int getLocalStart() {
		return localStart;
	}

	public int getEnd() {
		return end;
	}

	/** Location path preceding this symbol. Computed on demand. */
	public String getPathPrefix() {
		return XPathPrefixExtractor.extractPrefix(text, valueStart, kind == Kind.ATTRIBUTE ? fullStart : start);
	}

	/** Returns the symbol covering the offset, or null. */
	public static XPathSymbol findAt(DOMAttr attr, int offset) {
		XPathSymbol[] found = { null };
		scan(attr, EnumSet.allOf(Kind.class), offset, symbol -> {
			found[0] = symbol;
			return false;
		});
		return found[0];
	}

	/** Visits the symbols of the wanted kinds. The visitor returns false to stop. */
	public static void visit(DOMAttr attr, Set<Kind> kinds, Predicate<XPathSymbol> visitor) {
		scan(attr, kinds, -1, visitor);
	}

	private static void scan(DOMAttr attr, Set<Kind> kinds, int offset, Predicate<XPathSymbol> visitor) {
		DOMRange range = attr.getNodeAttrValue();
		if (range == null || attr.getOwnerDocument() == null) {
			return;
		}
		CharSequence text = attr.getOwnerDocument().getTextSequence();
		int start = range.getStart();
		int end = range.getEnd();
		char quote = text.charAt(start);
		if (quote == '"' || quote == '\'') {
			start++;
			if (end > start && text.charAt(end - 1) == quote) {
				end--;
			}
		}
		if (offset >= 0 && (offset < start || offset >= end)) {
			return;
		}
		scan(text, start, end, kinds, offset, visitor);
	}

	/** A significant token. Six instances are reused during a whole scan. */
	private static final class Token {
		XPathTokenType type = XPathTokenType.EOS;
		int start = -1;
		int end = -1;

		boolean isName() {
			return type == XPathTokenType.NCName || type.name().startsWith("Keyword");
		}

		void read(XPathScanner scanner) {
			do {
				type = scanner.scan();
			} while (type == XPathTokenType.Whitespace || type == XPathTokenType.Comment);
			start = scanner.getTokenOffset();
			end = scanner.getTokenEnd();
		}
	}

	static void scan(CharSequence text, int valueStart, int valueEnd, Set<Kind> kinds, int offset,
			Predicate<XPathSymbol> visitor) {
		XPathScanner scanner = new XPathScanner(text.subSequence(valueStart, valueEnd), valueStart);
		// p1 is the token before current, p4 the oldest one
		Token p4 = new Token();
		Token p3 = new Token();
		Token p2 = new Token();
		Token p1 = new Token();
		Token current = new Token();
		Token next = new Token();
		current.read(scanner);
		while (current.type != XPathTokenType.EOS) {
			next.read(scanner);
			boolean isPrefix = next.type == XPathTokenType.Colon && next.start == current.end;
			if (current.isName() && !isPrefix) {
				boolean prefixed = p1.type == XPathTokenType.Colon && p2.isName() && p2.end == p1.start
						&& p1.end == current.start;
				int start = prefixed ? p2.start : current.start;
				if (offset >= 0 && start > offset) {
					return;
				}
				if (offset < 0 || offset < current.end) {
					// The two tokens preceding the qualified name
					Token before = prefixed ? p3 : p1;
					Token before2 = prefixed ? p4 : p2;
					Kind kind = kindOf(current, next, before, before2, prefixed);
					if (kinds.contains(kind)) {
						boolean sigil = before.type == XPathTokenType.Dollar || before.type == XPathTokenType.At;
						XPathSymbol symbol = new XPathSymbol(kind, current.type, sigil ? before.start : start,
								start, current.start, current.end, text, valueStart);
						if (!visitor.test(symbol)) {
							return;
						}
					}
				}
			}
			Token recycled = p4;
			p4 = p3;
			p3 = p2;
			p2 = p1;
			p1 = current;
			current = next;
			next = recycled;
		}
	}

	private static Kind kindOf(Token current, Token next, Token before, Token before2, boolean prefixed) {
		if (before.type == XPathTokenType.Dollar) {
			return Kind.VARIABLE;
		}
		if (next.type == XPathTokenType.ColonColon) {
			return Kind.KEYWORD; // axis
		}
		boolean attribute = before.type == XPathTokenType.At
				|| (before.type == XPathTokenType.ColonColon && before2.type == XPathTokenType.KeywordAttribute);
		boolean step = attribute || before.type == XPathTokenType.ColonColon || before.type == XPathTokenType.Slash
				|| before.type == XPathTokenType.SlashSlash;
		if (current.type != XPathTokenType.NCName && !prefixed && !step) {
			return isKindTest(current.type) && next.type != XPathTokenType.OpenParen ? Kind.ELEMENT : Kind.KEYWORD;
		}
		if (attribute) {
			return Kind.ATTRIBUTE;
		}
		if (next.type == XPathTokenType.OpenParen || next.type == XPathTokenType.Hash) {
			return isKindTest(current.type) && !prefixed ? Kind.KEYWORD : Kind.FUNCTION;
		}
		if (before.type == XPathTokenType.KeywordAs || before.type == XPathTokenType.KeywordOf) {
			return Kind.TYPE;
		}
		return Kind.ELEMENT;
	}

	private static boolean isKindTest(XPathTokenType type) {
		switch (type) {
			case KeywordNode:
			case KeywordElement:
			case KeywordAttribute:
			case KeywordText:
			case KeywordComment:
			case KeywordItem:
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
}