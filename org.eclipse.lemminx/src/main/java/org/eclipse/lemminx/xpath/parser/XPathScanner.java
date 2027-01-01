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

import java.util.function.Predicate;

import org.eclipse.lemminx.utils.StringUtils;

/**
 * A scanner (lexer/tokenizer) for XPath 3.0 expressions.
 *
 * <p>
 * Produces a stream of {@link XPathTokenType} tokens by scanning the input
 * character-by-character. The scanner is forward-only: call {@link #scan()}
 * repeatedly to advance through the token stream until {@link XPathTokenType#EOS}
 * is returned.
 * </p>
 *
 * <p>
 * Use case: all XPath language features (semantic tokens, completion, hover,
 * diagnostics, folding) use this scanner to tokenize XPath content in attribute
 * values (e.g. {@code assert/@test}, {@code xsl:value-of/@select}) without
 * building a full parse tree. This keeps each feature lightweight and fast.
 * </p>
 *
 * <p>
 * Example usage:
 * </p>
 *
 * <pre>
 * CharSequence text = "child::element[1]";
 * XPathScanner scanner = XPathScanner.createScanner(text);
 * XPathTokenType token = scanner.scan();
 * while (token != XPathTokenType.EOS) {
 *     System.out.println(token + ": " + scanner.getTokenText()
 *         + " [" + scanner.getTokenOffset() + ".." + scanner.getTokenEnd() + ")");
 *     token = scanner.scan();
 * }
 * // Output:
 * // KeywordChild:   child   [0..5)
 * // ColonColon:     ::      [5..7)
 * // KeywordElement: element [7..14)
 * // OpenBracket:    [       [14..15)
 * // IntegerLiteral: 1       [15..16)
 * // CloseBracket:   ]       [16..17)
 * </pre>
 *
 * <h3>Design Notes</h3>
 * <ul>
 * <li>Uses char-by-char scanning (no regex or substring) for performance on
 * large attribute values.</li>
 * <li>Keywords are recognized context-free: the word {@code element} always
 * produces {@link XPathTokenType#KeywordElement}, regardless of whether it
 * is used as an axis name, kind-test name, or expression keyword. The parser
 * resolves context.</li>
 * <li>Names may contain hyphens ({@code -}) to support XPath axis names such
 * as {@code ancestor-or-self} and {@code following-sibling}, which are valid
 * XML NCNames.</li>
 * <li>XPath comments {@code (: ... :)} support nesting: {@code (: a (: b :) c :)}
 * is a single comment token.</li>
 * <li>Whitespace tokens are emitted (not skipped) so that formatters and
 * semantic-token providers can inspect and adjust them.</li>
 * <li>The scanner accepts an {@code initialOffset} parameter so that token
 * offsets are relative to the containing document rather than the expression
 * string — enabling correct LSP position calculations when the XPath is
 * embedded inside an XML attribute value.</li>
 * </ul>
 *
 * @see XPathTokenType
 * @see XPathScannerState
 * @see XPathKeywords
 */
public class XPathScanner {

	/**
	 * Predicate for the first character of a name: underscore or any character
	 * that starts a Unicode identifier (covers all XML NameStartChar categories
	 * including combining marks, beyond the basic letter check).
	 */
	private static final Predicate<Integer> NAME_START_PREDICATE = ch ->
		ch == '_' || Character.isUnicodeIdentifierStart(ch);

	/**
	 * Predicate for subsequent characters of a name. Uses
	 * {@link Character#isUnicodeIdentifierPart} which covers letters, digits,
	 * combining marks, non-spacing marks, and connector punctuation (including
	 * underscore). Hyphens and periods are added explicitly since they are valid
	 * in XML NCNames (e.g. {@code ancestor-or-self}, {@code foo.bar}).
	 * Standalone {@code .} and {@code ..} remain separate tokens because the
	 * name-start predicate excludes {@code .}.
	 */
	private static final Predicate<Integer> NAME_CHAR_PREDICATE = ch ->
		ch == '-' || ch == '.' || Character.isUnicodeIdentifierPart(ch);

	/** Predicate for whitespace characters. */
	private static final Predicate<Integer> WHITESPACE_PREDICATE = ch ->
		ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r' || ch == '\f';

	/** Predicate for decimal digit characters. */
	private static final Predicate<Integer> DIGIT_PREDICATE = ch ->
		ch >= '0' && ch <= '9';

	/** The input text being scanned. */
	private final CharSequence source;

	/** The total length of the input text. */
	private final int len;

	/**
	 * Document-level bias added to all reported offsets so that token positions
	 * are absolute (relative to the containing XML document) rather than
	 * relative to the start of the XPath expression string.
	 */
	private final int initialOffset;

	/** The current scan position (0-based index into {@link #source}). */
	private int position;

	/** The current scanner state. */
	private XPathScannerState state;

	/** The 0-based source index of the start of the current token. */
	private int tokenOffset;

	/** The type of the current token. */
	private XPathTokenType tokenType;

	/** An error message associated with the current token, if any. */
	private String tokenError;

	/**
	 * Creates a scanner starting at the given offset within the source text.
	 *
	 * @param source        the XPath expression text to scan.
	 * @param initialOffset the offset to start scanning from (0-based).
	 */
	public XPathScanner(CharSequence source, int initialOffset) {
		this.source = source;
		this.len = source.length();
		this.initialOffset = initialOffset;
		this.position = 0;
		this.state = XPathScannerState.WithinExpression;
		this.tokenOffset = 0;
		this.tokenType = XPathTokenType.Unknown;
	}

	/**
	 * Creates a scanner for the given input, starting from the beginning.
	 *
	 * <p>
	 * Use case: most callers scan the entire expression from offset 0.
	 * </p>
	 *
	 * @param source the XPath expression text to scan.
	 * @return a new scanner positioned at offset 0.
	 */
	public static XPathScanner createScanner(CharSequence source) {
		return new XPathScanner(source, 0);
	}

	/**
	 * Creates a scanner for the given input, starting at a specific offset.
	 *
	 * <p>
	 * Use case: when the XPath expression is embedded inside an XML attribute
	 * value, pass the absolute document offset of the first character so that
	 * all token offsets are document-relative and usable directly in LSP
	 * responses.
	 * </p>
	 *
	 * @param source        the XPath expression text to scan.
	 * @param initialOffset the absolute document offset of the first character.
	 * @return a new scanner positioned at the given offset.
	 */
	public static XPathScanner createScanner(CharSequence source, int initialOffset) {
		return new XPathScanner(source, initialOffset);
	}

	/**
	 * Scans and returns the next token.
	 *
	 * <p>
	 * After this call, use {@link #getTokenOffset()}, {@link #getTokenEnd()},
	 * {@link #getTokenLength()}, and {@link #getTokenText()} to inspect the
	 * returned token.
	 * </p>
	 *
	 * @return the next token type, or {@link XPathTokenType#EOS} when the input
	 *         is exhausted.
	 */
	public XPathTokenType scan() {
		if (position >= len) {
			tokenOffset = len;
			return finishToken(len, XPathTokenType.EOS);
		}
		int beforePosition = position;
		XPathTokenType type = internalScan();
		if (type != XPathTokenType.EOS && beforePosition == position) {
			position++;
			return finishToken(beforePosition, XPathTokenType.Unknown);
		}
		return type;
	}

	/**
	 * Core scanning logic. Examines the character at the current position and
	 * dispatches to the appropriate token-recognition routine.
	 *
	 * @return the recognized token type.
	 */
	private XPathTokenType internalScan() {
		tokenOffset = position;
		int ch = peekChar();

		// Whitespace
		if (isWhitespace(ch)) {
			advanceWhileChar(WHITESPACE_PREDICATE);
			return finishToken(tokenOffset, XPathTokenType.Whitespace);
		}

		// Names and keywords (letter or underscore start)
		if (NAME_START_PREDICATE.test(ch)) {
			advance(Character.charCount(ch));
			advanceWhileChar(NAME_CHAR_PREDICATE);
			String word = getText(tokenOffset, position);
			XPathTokenType type = resolveKeyword(word);
			// 'item' is only a kind-test keyword when immediately followed by '(' (skipping
			// whitespace); otherwise it is a plain element-name NCName.
			if (type == XPathTokenType.KeywordItem && !isFollowedByOpenParen()) {
				type = XPathTokenType.NCName;
			}
			return finishToken(tokenOffset, type);
		}

		// Decimal starting with a digit
		if (DIGIT_PREDICATE.test(ch)) {
			return scanNumber();
		}

		// Dot, DotDot, or decimal starting with a dot
		if (ch == '.') {
			advance(1);
			if (peekChar() == '.') {
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.DotDot);
			}
			if (DIGIT_PREDICATE.test(peekChar())) {
				return scanDecimalFromDot();
			}
			return finishToken(tokenOffset, XPathTokenType.Dot);
		}

		// String literals
		if (ch == '"' || ch == '\'') {
			return scanStringLiteral(ch);
		}

		// Operators and delimiters
		switch (ch) {
			case '/':
				advance(1);
				if (peekChar() == '/') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.SlashSlash);
				}
				return finishToken(tokenOffset, XPathTokenType.Slash);

			case ':':
				advance(1);
				if (peekChar() == ':') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.ColonColon);
				}
				return finishToken(tokenOffset, XPathTokenType.Colon);

			case '(':
				advance(1);
				if (peekChar() == ':') {
					return scanComment();
				}
				return finishToken(tokenOffset, XPathTokenType.OpenParen);

			case ')':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.CloseParen);

			case '[':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.OpenBracket);

			case ']':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.CloseBracket);

			case '{':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.OpenBrace);

			case '}':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.CloseBrace);

			case ',':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Comma);

			case ';':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Semicolon);

			case '@':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.At);

			case '$':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Dollar);

			case '#':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Hash);

			case '+':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Plus);

			case '-':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Minus);

			case '*':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Star);

			case '?':
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Question);

			case '!':
				advance(1);
				if (peekChar() == '=') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.NotEquals);
				}
				return finishToken(tokenOffset, XPathTokenType.Exclamation);

			case '=':
				advance(1);
				if (peekChar() == '>') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.Arrow);
				}
				return finishToken(tokenOffset, XPathTokenType.Equals);

			case '<':
				advance(1);
				if (peekChar() == '=') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.LessThanOrEquals);
				}
				if (peekChar() == '<') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.LessLess);
				}
				return finishToken(tokenOffset, XPathTokenType.LessThan);

			case '>':
				advance(1);
				if (peekChar() == '=') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.GreaterThanOrEquals);
				}
				if (peekChar() == '>') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.GreaterGreater);
				}
				return finishToken(tokenOffset, XPathTokenType.GreaterThan);

			case '|':
				advance(1);
				if (peekChar() == '|') {
					advance(1);
					return finishToken(tokenOffset, XPathTokenType.PipePipe);
				}
				return finishToken(tokenOffset, XPathTokenType.Pipe);

			default:
				advance(1);
				return finishToken(tokenOffset, XPathTokenType.Unknown);
		}
	}

	/**
	 * Scans a numeric literal starting at the current position (which is a digit).
	 *
	 * <p>
	 * Handles integer, decimal, and double literals:
	 * </p>
	 * <ul>
	 * <li>{@code 42} → {@link XPathTokenType#IntegerLiteral}</li>
	 * <li>{@code 3.14} → {@link XPathTokenType#DecimalLiteral}</li>
	 * <li>{@code 1e5}, {@code 2.5E-3} → {@link XPathTokenType#DoubleLiteral}</li>
	 * </ul>
	 *
	 * @return the numeric literal token type.
	 */
	private XPathTokenType scanNumber() {
		advanceWhileChar(DIGIT_PREDICATE);
		if (peekChar() == '.') {
			advance(1);
			advanceWhileChar(DIGIT_PREDICATE);
			int exp = peekChar();
			if ((exp == 'e' || exp == 'E') && isValidExponentStart(1)) {
				return scanExponent();
			}
			return finishToken(tokenOffset, XPathTokenType.DecimalLiteral);
		}
		int exp = peekChar();
		if ((exp == 'e' || exp == 'E') && isValidExponentStart(1)) {
			return scanExponent();
		}
		return finishToken(tokenOffset, XPathTokenType.IntegerLiteral);
	}

	/**
	 * Scans a decimal literal that began with {@code .} followed by a digit.
	 *
	 * <p>
	 * Called after the {@code .} has already been consumed and the next character
	 * is confirmed to be a digit.
	 * </p>
	 *
	 * @return {@link XPathTokenType#DecimalLiteral} or {@link XPathTokenType#DoubleLiteral}.
	 */
	private XPathTokenType scanDecimalFromDot() {
		advanceWhileChar(DIGIT_PREDICATE);
		int exp = peekChar();
		if ((exp == 'e' || exp == 'E') && isValidExponentStart(1)) {
			return scanExponent();
		}
		return finishToken(tokenOffset, XPathTokenType.DecimalLiteral);
	}

	/**
	 * Returns {@code true} if the character at position {@code position + offset}
	 * starts a valid exponent: an optional {@code +} or {@code -} followed by at
	 * least one decimal digit. Used to avoid emitting {@code DoubleLiteral} for
	 * incomplete exponents such as {@code 1e} or {@code 1e+}.
	 */
	private boolean isValidExponentStart(int offset) {
		int sign = peekChar(offset);
		int digitOffset = (sign == '+' || sign == '-') ? offset + 1 : offset;
		return DIGIT_PREDICATE.test(peekChar(digitOffset));
	}

	/**
	 * Scans an optional exponent suffix ({@code e} or {@code E}, optional sign,
	 * digits) and returns {@link XPathTokenType#DoubleLiteral}.
	 *
	 * <p>
	 * Called when the current character is {@code e} or {@code E}.
	 * </p>
	 *
	 * @return {@link XPathTokenType#DoubleLiteral}.
	 */
	private XPathTokenType scanExponent() {
		advance(1); // consume 'e' or 'E'
		int sign = peekChar();
		if (sign == '+' || sign == '-') {
			advance(1);
		}
		advanceWhileChar(DIGIT_PREDICATE);
		return finishToken(tokenOffset, XPathTokenType.DoubleLiteral);
	}

	/**
	 * Scans a quoted string literal (single or double quotes).
	 *
	 * <p>
	 * Handles unterminated literals (missing closing quote) by returning the
	 * token at end of input, to allow error reporting by diagnostics.
	 * </p>
	 *
	 * @param quoteChar the opening quote character ({@code '"'} or {@code '\''}).
	 * @return {@link XPathTokenType#StringLiteral}.
	 */
	private XPathTokenType scanStringLiteral(int quoteChar) {
		advance(1); // consume opening quote
		while (position < len) {
			int c = peekChar();
			if (c == quoteChar) {
				advance(1);
				// XPath doubled-quote escape: '' inside '...' or "" inside "..."
				if (peekChar() == quoteChar) {
					advance(1); // consume the second quote and continue the literal
					continue;
				}
				return finishToken(tokenOffset, XPathTokenType.StringLiteral);
			}
			advance(1);
		}
		return finishToken(tokenOffset, XPathTokenType.StringLiteral);
	}

	/**
	 * Scans an XPath comment {@code (: ... :)}, supporting arbitrary nesting.
	 *
	 * <p>
	 * Called after {@code (} has been consumed and {@code :} has been confirmed
	 * as the next character. This method consumes the {@code :} and then scans
	 * until the matching {@code :)} is found, tracking nesting depth.
	 * </p>
	 *
	 * <p>
	 * Example: {@code (: outer (: inner :) outer :)} is returned as a single
	 * {@code Comment} token because the depth reaches 0 only at the last {@code :)}.
	 * </p>
	 *
	 * @return {@link XPathTokenType#Comment}.
	 */
	/** Set to {@code true} by {@link #scanComment()} when the comment is not terminated. */
	private boolean unterminatedComment;

	/** Returns {@code true} if the most recently scanned Comment token was unterminated. */
	public boolean isLastCommentUnterminated() {
		return unterminatedComment;
	}

	private XPathTokenType scanComment() {
		unterminatedComment = false;
		advance(1); // consume the ':' after '('
		int depth = 1;
		while (position < len && depth > 0) {
			int c = peekChar();
			if (c == '(' && peekChar(1) == ':') {
				advance(2);
				depth++;
			} else if (c == ':' && peekChar(1) == ')') {
				advance(2);
				depth--;
			} else {
				advance(1);
			}
		}
		if (depth > 0) {
			unterminatedComment = true;
		}
		return finishToken(tokenOffset, XPathTokenType.Comment);
	}

	/**
	 * Returns {@code true} if the next non-whitespace character at the current
	 * position is {@code (}.  Used to disambiguate {@code item} as a kind-test
	 * keyword vs. a plain element-name NCName.
	 */
	private boolean isFollowedByOpenParen() {
		int i = 0;
		while (position + i < len && Character.isWhitespace(source.charAt(position + i))) {
			i++;
		}
		return position + i < len && source.charAt(position + i) == '(';
	}

	/**
	 * Resolves a scanned word to a keyword token type, or {@link XPathTokenType#NCName}
	 * if the word is not a recognized XPath 3.0 keyword.
	 *
	 * <p>
	 * All XPath 3.0 keywords (kind-test names, axis names, expression keywords)
	 * are recognized context-free. The parser resolves whether e.g. {@code element}
	 * is used as an axis name, kind-test name, or element name in context.
	 * </p>
	 *
	 * @param word the scanned word.
	 * @return the keyword token type, or {@link XPathTokenType#NCName}.
	 */
	private static XPathTokenType resolveKeyword(String word) {
		switch (word) {
			// Kind-test names
			case XPathKeywords.NODE: return XPathTokenType.KeywordNode;
			case XPathKeywords.ELEMENT: return XPathTokenType.KeywordElement;
			case XPathKeywords.ATTRIBUTE: return XPathTokenType.KeywordAttribute;
			case XPathKeywords.DOCUMENT_NODE: return XPathTokenType.KeywordDocumentNode;
			case XPathKeywords.SCHEMA_ELEMENT: return XPathTokenType.KeywordSchemaElement;
			case XPathKeywords.SCHEMA_ATTRIBUTE: return XPathTokenType.KeywordSchemaAttribute;
			case XPathKeywords.PROCESSING_INSTRUCTION: return XPathTokenType.KeywordProcessingInstruction;
			case XPathKeywords.COMMENT: return XPathTokenType.KeywordComment;
			case XPathKeywords.TEXT: return XPathTokenType.KeywordText;
			case XPathKeywords.NAMESPACE_NODE: return XPathTokenType.KeywordNamespaceNode;
			case XPathKeywords.ITEM: return XPathTokenType.KeywordItem;
			case XPathKeywords.EMPTY_SEQUENCE: return XPathTokenType.KeywordEmptySequence;
			case XPathKeywords.FUNCTION: return XPathTokenType.KeywordFunction;
			case XPathKeywords.MAP: return XPathTokenType.KeywordMap;
			case XPathKeywords.ARRAY: return XPathTokenType.KeywordArray;
			// Axis names
			case XPathKeywords.ANCESTOR: return XPathTokenType.KeywordAncestor;
			case XPathKeywords.ANCESTOR_OR_SELF: return XPathTokenType.KeywordAncestorOrSelf;
			case XPathKeywords.CHILD: return XPathTokenType.KeywordChild;
			case XPathKeywords.DESCENDANT: return XPathTokenType.KeywordDescendant;
			case XPathKeywords.DESCENDANT_OR_SELF: return XPathTokenType.KeywordDescendantOrSelf;
			case XPathKeywords.FOLLOWING: return XPathTokenType.KeywordFollowing;
			case XPathKeywords.FOLLOWING_SIBLING: return XPathTokenType.KeywordFollowingSibling;
			case XPathKeywords.NAMESPACE: return XPathTokenType.KeywordNamespace;
			case XPathKeywords.PARENT: return XPathTokenType.KeywordParent;
			case XPathKeywords.PRECEDING: return XPathTokenType.KeywordPreceding;
			case XPathKeywords.PRECEDING_SIBLING: return XPathTokenType.KeywordPrecedingSibling;
			case XPathKeywords.SELF: return XPathTokenType.KeywordSelf;
			// Expression keywords
			case XPathKeywords.FOR: return XPathTokenType.KeywordFor;
			case XPathKeywords.LET: return XPathTokenType.KeywordLet;
			case XPathKeywords.IN: return XPathTokenType.KeywordIn;
			case XPathKeywords.RETURN: return XPathTokenType.KeywordReturn;
			case XPathKeywords.EVERY: return XPathTokenType.KeywordEvery;
			case XPathKeywords.SOME: return XPathTokenType.KeywordSome;
			case XPathKeywords.SATISFIES: return XPathTokenType.KeywordSatisfies;
			case XPathKeywords.IF: return XPathTokenType.KeywordIf;
			case XPathKeywords.THEN: return XPathTokenType.KeywordThen;
			case XPathKeywords.ELSE: return XPathTokenType.KeywordElse;
			case XPathKeywords.AND: return XPathTokenType.KeywordAnd;
			case XPathKeywords.OR: return XPathTokenType.KeywordOr;
			case XPathKeywords.DIV: return XPathTokenType.KeywordDiv;
			case XPathKeywords.IDIV: return XPathTokenType.KeywordIDiv;
			case XPathKeywords.MOD: return XPathTokenType.KeywordMod;
			case XPathKeywords.UNION: return XPathTokenType.KeywordUnion;
			case XPathKeywords.INTERSECT: return XPathTokenType.KeywordIntersect;
			case XPathKeywords.EXCEPT: return XPathTokenType.KeywordExcept;
			case XPathKeywords.INSTANCE: return XPathTokenType.KeywordInstance;
			case XPathKeywords.OF: return XPathTokenType.KeywordOf;
			case XPathKeywords.TREAT: return XPathTokenType.KeywordTreat;
			case XPathKeywords.AS: return XPathTokenType.KeywordAs;
			case XPathKeywords.CASTABLE: return XPathTokenType.KeywordCastable;
			case XPathKeywords.CAST: return XPathTokenType.KeywordCast;
			case XPathKeywords.IS: return XPathTokenType.KeywordIs;
			default: return XPathTokenType.NCName;
		}
	}

	// ---- Stream primitives ----

	/**
	 * Returns the character at the current position without advancing.
	 *
	 * @return the code point at the current position, or -1 if at end of input.
	 */
	private int peekChar() {
		return peekChar(0);
	}

	/**
	 * Returns the character at an offset from the current position without advancing.
	 *
	 * @param offset the look-ahead distance (0 = current position).
	 * @return the code point at {@code position + offset}, or -1 if out of bounds.
	 */
	private int peekChar(int offset) {
		int pos = position + offset;
		if (pos >= len) {
			return -1;
		}
		return Character.codePointAt(source, pos);
	}

	/**
	 * Advances the position by {@code n} characters.
	 *
	 * @param n the number of characters to advance.
	 */
	private void advance(int n) {
		position += n;
	}

	/**
	 * Advances the position while the character at the current position satisfies
	 * the given predicate.
	 *
	 * @param condition the predicate to test each character.
	 */
	private void advanceWhileChar(Predicate<Integer> condition) {
		while (position < len) {
			int ch = peekChar();
			if (!condition.test(ch)) {
				break;
			}
			position += Character.charCount(ch);
		}
	}

	/**
	 * Returns whether a character is whitespace.
	 *
	 * @param ch the character code point.
	 * @return {@code true} for space, tab, newline, carriage return, form feed.
	 */
	private static boolean isWhitespace(int ch) {
		return ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r' || ch == '\f';
	}

	/**
	 * Extracts text from the source between the given offsets.
	 *
	 * @param start the start offset (inclusive).
	 * @param end   the end offset (exclusive).
	 * @return the extracted text.
	 */
	private String getText(int start, int end) {
		return StringUtils.getString(source, start, end);
	}

	/**
	 * Records the token type and start offset.
	 *
	 * @param offset the token's start offset.
	 * @param type   the token type.
	 * @return the token type (for convenient return).
	 */
	private XPathTokenType finishToken(int offset, XPathTokenType type) {
		this.tokenType = type;
		this.tokenOffset = offset;
		return type;
	}

	// ---- Public API ----

	/**
	 * Returns the type of the current token (set by the last {@link #scan()} call).
	 *
	 * @return the current token type.
	 */
	public XPathTokenType getTokenType() {
		return tokenType;
	}

	/**
	 * Returns the absolute document offset of the start of the current token.
	 *
	 * @return the token's start offset (inclusive), relative to the containing document.
	 */
	public int getTokenOffset() {
		return tokenOffset + initialOffset;
	}

	/**
	 * Returns the absolute document offset of the end of the current token.
	 *
	 * @return the token's end offset (exclusive), relative to the containing document.
	 */
	public int getTokenEnd() {
		return position + initialOffset;
	}

	/**
	 * Returns the length of the current token.
	 *
	 * @return {@code getTokenEnd() - getTokenOffset()}.
	 */
	public int getTokenLength() {
		return position - tokenOffset;
	}

	/**
	 * Returns the text content of the current token.
	 *
	 * <p>
	 * Use case: extracting the name or literal value after scanning.
	 * </p>
	 *
	 * @return the token's text as a {@code String}.
	 */
	public String getTokenText() {
		return getText(tokenOffset, position);
	}

	/**
	 * Returns any error message associated with the current token.
	 *
	 * @return the error message, or {@code null} if none.
	 */
	public String getTokenError() {
		return tokenError;
	}

	/**
	 * Returns the current scanner state.
	 *
	 * @return the scanner state.
	 */
	public XPathScannerState getScannerState() {
		return state;
	}
}
