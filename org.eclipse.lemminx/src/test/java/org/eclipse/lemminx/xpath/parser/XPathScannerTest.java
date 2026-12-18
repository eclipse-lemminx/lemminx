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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Token-level tests for {@link XPathScanner}.
 *
 * <p>Each test scans an XPath expression and asserts on the sequence of
 * {@code "value:TokenType"} label strings produced. This mirrors the approach
 * used by the vscode-xslt-tokenizer project's {@code xpLexer.spec.ts} suite
 * (DeltaXML), making it easy to verify equivalent tokenization behaviour.</p>
 *
 * <p>Whitespace tokens are excluded from the label output by default so that
 * expected arrays stay readable.</p>
 */
public class XPathScannerTest {

	// -------------------------------------------------------------------------
	// Helper
	// -------------------------------------------------------------------------

	/**
	 * Scans {@code xpath} and returns a list of {@code "value:TokenType"} strings,
	 * one per non-whitespace token (EOS excluded).
	 */
	private static List<String> labels(String xpath) {
		return labels(xpath, false);
	}

	/**
	 * Scans {@code xpath} and returns label strings. When {@code includeWhitespace}
	 * is {@code true}, whitespace tokens are included in the output.
	 */
	private static List<String> labels(String xpath, boolean includeWhitespace) {
		XPathScanner scanner = XPathScanner.createScanner(xpath);
		List<String> result = new ArrayList<>();
		XPathTokenType token;
		while ((token = scanner.scan()) != XPathTokenType.EOS) {
			if (!includeWhitespace && token == XPathTokenType.Whitespace) {
				continue;
			}
			int start = scanner.getTokenOffset();
			int end = scanner.getTokenEnd();
			String value = xpath.substring(start, end);
			result.add(value + ":" + token.name());
		}
		return result;
	}

	private static List<String> list(String... items) {
		return Arrays.asList(items);
	}

	// -------------------------------------------------------------------------
	// Variables
	// -------------------------------------------------------------------------

	@Test
	public void testVariableSimple() {
		assertEquals(list("$:Dollar", "foo:NCName"), labels("$foo"));
	}

	@Test
	public void testVariableHyphenated() {
		assertEquals(list("$:Dollar", "my-var:NCName"), labels("$my-var"));
	}

	@Test
	public void testVariableQName() {
		assertEquals(list("$:Dollar", "ns:NCName", "::Colon", "local:NCName"), labels("$ns:local"));
	}

	@Test
	public void testVariableInExpression() {
		assertEquals(list("$:Dollar", "x:NCName", "+:Plus", "$:Dollar", "y:NCName"),
				labels("$x + $y"));
	}

	// -------------------------------------------------------------------------
	// Attribute tests (@)
	// -------------------------------------------------------------------------

	@Test
	public void testAttributeSimple() {
		assertEquals(list("@:At", "price:NCName"), labels("@price"));
	}

	@Test
	public void testAttributeWildcard() {
		assertEquals(list("@:At", "*:Star"), labels("@*"));
	}

	@Test
	public void testAttributeQName() {
		assertEquals(list("@:At", "ns:NCName", "::Colon", "attr:NCName"), labels("@ns:attr"));
	}

	@Test
	public void testAttributeInPredicate() {
		assertEquals(list("@:At", "price:NCName", ">:GreaterThan", "10:IntegerLiteral"),
				labels("@price > 10"));
	}

	// -------------------------------------------------------------------------
	// Arithmetic operators
	// -------------------------------------------------------------------------

	@Test
	public void testArithmeticPlus() {
		assertEquals(list("1:IntegerLiteral", "+:Plus", "2:IntegerLiteral"), labels("1 + 2"));
	}

	@Test
	public void testArithmeticMinus() {
		assertEquals(list("5:IntegerLiteral", "-:Minus", "3:IntegerLiteral"), labels("5 - 3"));
	}

	@Test
	public void testArithmeticMultiply() {
		assertEquals(list("@:At", "price:NCName", "*:Star", "@:At", "qty:NCName"),
				labels("@price * @qty"));
	}

	@Test
	public void testArithmeticDiv() {
		assertEquals(list("10:IntegerLiteral", "div:KeywordDiv", "3:IntegerLiteral"), labels("10 div 3"));
	}

	@Test
	public void testArithmeticIDiv() {
		assertEquals(list("10:IntegerLiteral", "idiv:KeywordIDiv", "3:IntegerLiteral"), labels("10 idiv 3"));
	}

	@Test
	public void testArithmeticMod() {
		assertEquals(list("10:IntegerLiteral", "mod:KeywordMod", "3:IntegerLiteral"), labels("10 mod 3"));
	}

	// -------------------------------------------------------------------------
	// General comparison operators
	// -------------------------------------------------------------------------

	@Test
	public void testComparisonEquals() {
		assertEquals(list("@:At", "id:NCName", "=:Equals", "'x':StringLiteral"), labels("@id = 'x'"));
	}

	@Test
	public void testComparisonNotEquals() {
		assertEquals(list("@:At", "type:NCName", "!=:NotEquals", "'bar':StringLiteral"),
				labels("@type != 'bar'"));
	}

	@Test
	public void testComparisonLessThan() {
		assertEquals(list("@:At", "count:NCName", "<:LessThan", "10:IntegerLiteral"),
				labels("@count < 10"));
	}

	@Test
	public void testComparisonLessThanOrEqual() {
		assertEquals(list("@:At", "count:NCName", "<=:LessThanOrEquals", "10:IntegerLiteral"),
				labels("@count <= 10"));
	}

	@Test
	public void testComparisonGreaterThan() {
		assertEquals(list("@:At", "count:NCName", ">:GreaterThan", "0:IntegerLiteral"),
				labels("@count > 0"));
	}

	@Test
	public void testComparisonGreaterThanOrEqual() {
		assertEquals(list("@:At", "count:NCName", ">=:GreaterThanOrEquals", "1:IntegerLiteral"),
				labels("@count >= 1"));
	}

	// -------------------------------------------------------------------------
	// Value comparison operators (XPath 2.0+)
	// -------------------------------------------------------------------------

	@Test
	public void testValueComparisonEq() {
		assertEquals(list("$:Dollar", "a:NCName", "eq:NCName", "$:Dollar", "b:NCName"), labels("$a eq $b"));
	}

	@Test
	public void testValueComparisonNe() {
		assertEquals(list("$:Dollar", "a:NCName", "ne:NCName", "$:Dollar", "b:NCName"), labels("$a ne $b"));
	}

	@Test
	public void testValueComparisonLt() {
		assertEquals(list("$:Dollar", "a:NCName", "lt:NCName", "$:Dollar", "b:NCName"), labels("$a lt $b"));
	}

	@Test
	public void testValueComparisonLe() {
		assertEquals(list("$:Dollar", "a:NCName", "le:NCName", "$:Dollar", "b:NCName"), labels("$a le $b"));
	}

	@Test
	public void testValueComparisonGt() {
		assertEquals(list("$:Dollar", "a:NCName", "gt:NCName", "$:Dollar", "b:NCName"), labels("$a gt $b"));
	}

	@Test
	public void testValueComparisonGe() {
		assertEquals(list("$:Dollar", "a:NCName", "ge:NCName", "$:Dollar", "b:NCName"), labels("$a ge $b"));
	}

	@Test
	public void testNodeComparisonIs() {
		assertEquals(list("$:Dollar", "a:NCName", "is:KeywordIs", "$:Dollar", "b:NCName"), labels("$a is $b"));
	}

	@Test
	public void testNodeComparisonPrecedes() {
		assertEquals(list("$:Dollar", "a:NCName", "<<:LessLess", "$:Dollar", "b:NCName"), labels("$a << $b"));
	}

	@Test
	public void testNodeComparisonFollows() {
		assertEquals(list("$:Dollar", "a:NCName", ">>:GreaterGreater", "$:Dollar", "b:NCName"),
				labels("$a >> $b"));
	}

	// -------------------------------------------------------------------------
	// Logical operators
	// -------------------------------------------------------------------------

	@Test
	public void testLogicalAnd() {
		assertEquals(list("@:At", "a:NCName", "and:KeywordAnd", "@:At", "b:NCName"), labels("@a and @b"));
	}

	@Test
	public void testLogicalOr() {
		assertEquals(list("@:At", "a:NCName", "or:KeywordOr", "@:At", "b:NCName"), labels("@a or @b"));
	}

	// -------------------------------------------------------------------------
	// Set operators
	// -------------------------------------------------------------------------

	@Test
	public void testUnionPipe() {
		assertEquals(list("//:SlashSlash", "a:NCName", "|:Pipe", "//:SlashSlash", "b:NCName"),
				labels("//a | //b"));
	}

	@Test
	public void testUnionKeyword() {
		assertEquals(list("//:SlashSlash", "a:NCName", "union:KeywordUnion", "//:SlashSlash", "b:NCName"),
				labels("//a union //b"));
	}

	@Test
	public void testIntersect() {
		assertEquals(list("//:SlashSlash", "a:NCName", "intersect:KeywordIntersect",
				"//:SlashSlash", "b:NCName"), labels("//a intersect //b"));
	}

	@Test
	public void testExcept() {
		assertEquals(list("//:SlashSlash", "a:NCName", "except:KeywordExcept",
				"//:SlashSlash", "b:NCName"), labels("//a except //b"));
	}

	// -------------------------------------------------------------------------
	// String concatenation (XPath 3.0)
	// -------------------------------------------------------------------------

	@Test
	public void testStringConcatenation() {
		assertEquals(list("'a':StringLiteral", "||:PipePipe", "'b':StringLiteral"), labels("'a' || 'b'"));
	}

	// -------------------------------------------------------------------------
	// Path expressions
	// -------------------------------------------------------------------------

	@Test
	public void testAbsolutePath() {
		assertEquals(list("/:Slash", "root:NCName", "/:Slash", "child:KeywordChild"), labels("/root/child"));
	}

	@Test
	public void testDescendantOrSelfAbbreviation() {
		assertEquals(list("//:SlashSlash", "element:KeywordElement"), labels("//element"));
	}

	@Test
	public void testContextDot() {
		assertEquals(list(".:Dot", "/:Slash", "child:KeywordChild"), labels("./child"));
	}

	@Test
	public void testParentDotDot() {
		assertEquals(list("..:DotDot", "/:Slash", "sibling:NCName"), labels("../sibling"));
	}

	// -------------------------------------------------------------------------
	// Axes (full :: syntax)
	// -------------------------------------------------------------------------

	@Test
	public void testAxisChild() {
		assertEquals(list("child:KeywordChild", ":::ColonColon", "element:KeywordElement"),
				labels("child::element"));
	}

	@Test
	public void testAxisParent() {
		assertEquals(list("parent:KeywordParent", ":::ColonColon", "node:KeywordNode"),
				labels("parent::node"));
	}

	@Test
	public void testAxisSelf() {
		assertEquals(list("self:KeywordSelf", ":::ColonColon", "element:KeywordElement"),
				labels("self::element"));
	}

	@Test
	public void testAxisAncestor() {
		assertEquals(list("ancestor:KeywordAncestor", ":::ColonColon", "section:NCName"),
				labels("ancestor::section"));
	}

	@Test
	public void testAxisAncestorOrSelf() {
		assertEquals(list("ancestor-or-self:KeywordAncestorOrSelf", ":::ColonColon", "node:KeywordNode"),
				labels("ancestor-or-self::node"));
	}

	@Test
	public void testAxisDescendant() {
		assertEquals(list("descendant:KeywordDescendant", ":::ColonColon", "text:KeywordText"),
				labels("descendant::text"));
	}

	@Test
	public void testAxisDescendantOrSelf() {
		assertEquals(list("descendant-or-self:KeywordDescendantOrSelf", ":::ColonColon", "node:KeywordNode"),
				labels("descendant-or-self::node"));
	}

	@Test
	public void testAxisFollowing() {
		assertEquals(list("following:KeywordFollowing", ":::ColonColon", "section:NCName"),
				labels("following::section"));
	}

	@Test
	public void testAxisFollowingSibling() {
		assertEquals(list("following-sibling:KeywordFollowingSibling", ":::ColonColon", "item:NCName"),
				labels("following-sibling::item"));
	}

	@Test
	public void testAxisPreceding() {
		assertEquals(list("preceding:KeywordPreceding", ":::ColonColon", "note:NCName"),
				labels("preceding::note"));
	}

	@Test
	public void testAxisPrecedingSibling() {
		assertEquals(list("preceding-sibling:KeywordPrecedingSibling", ":::ColonColon", "item:NCName"),
				labels("preceding-sibling::item"));
	}

	@Test
	public void testAxisAttribute() {
		assertEquals(list("attribute:KeywordAttribute", ":::ColonColon", "id:NCName"),
				labels("attribute::id"));
	}

	@Test
	public void testAxisNamespace() {
		assertEquals(list("namespace:KeywordNamespace", ":::ColonColon", "xs:NCName"),
				labels("namespace::xs"));
	}

	// -------------------------------------------------------------------------
	// Kind tests
	// -------------------------------------------------------------------------

	@Test
	public void testKindTestNode() {
		assertEquals(list("node:KeywordNode", "(:OpenParen", "):CloseParen"), labels("node()"));
	}

	@Test
	public void testKindTestElement() {
		assertEquals(list("element:KeywordElement", "(:OpenParen", "):CloseParen"), labels("element()"));
	}

	@Test
	public void testKindTestText() {
		assertEquals(list("text:KeywordText", "(:OpenParen", "):CloseParen"), labels("text()"));
	}

	@Test
	public void testKindTestComment() {
		assertEquals(list("comment:KeywordComment", "(:OpenParen", "):CloseParen"), labels("comment()"));
	}

	@Test
	public void testKindTestProcessingInstruction() {
		assertEquals(list("processing-instruction:KeywordProcessingInstruction", "(:OpenParen", "):CloseParen"),
				labels("processing-instruction()"));
	}

	@Test
	public void testKindTestDocumentNode() {
		assertEquals(list("document-node:KeywordDocumentNode", "(:OpenParen", "):CloseParen"),
				labels("document-node()"));
	}

	@Test
	public void testKindTestNamespaceNode() {
		assertEquals(list("namespace-node:KeywordNamespaceNode", "(:OpenParen", "):CloseParen"),
				labels("namespace-node()"));
	}

	@Test
	public void testKindTestSchemaElement() {
		assertEquals(list("schema-element:KeywordSchemaElement", "(:OpenParen", "book:NCName", "):CloseParen"),
				labels("schema-element(book)"));
	}

	@Test
	public void testKindTestSchemaAttribute() {
		assertEquals(list("schema-attribute:KeywordSchemaAttribute", "(:OpenParen", "id:NCName", "):CloseParen"),
				labels("schema-attribute(id)"));
	}

	@Test
	public void testKindTestItem() {
		assertEquals(list("item:KeywordItem", "(:OpenParen", "):CloseParen"), labels("item()"));
	}

	@Test
	public void testKindTestEmptySequence() {
		assertEquals(list("empty-sequence:KeywordEmptySequence", "(:OpenParen", "):CloseParen"),
				labels("empty-sequence()"));
	}

	@Test
	public void testKindTestFunction() {
		assertEquals(list("function:KeywordFunction", "(:OpenParen", "*:Star", "):CloseParen"),
				labels("function(*)"));
	}

	// -------------------------------------------------------------------------
	// XS / QName types
	// -------------------------------------------------------------------------

	@Test
	public void testXsInteger() {
		assertEquals(list("xs:NCName", "::Colon", "integer:NCName"), labels("xs:integer"));
	}

	@Test
	public void testXsString() {
		assertEquals(list("xs:NCName", "::Colon", "string:NCName"), labels("xs:string"));
	}

	@Test
	public void testXsBoolean() {
		assertEquals(list("xs:NCName", "::Colon", "boolean:NCName"), labels("xs:boolean"));
	}

	@Test
	public void testXsDate() {
		assertEquals(list("xs:NCName", "::Colon", "date:NCName"), labels("xs:date"));
	}

	@Test
	public void testInstanceOf() {
		assertEquals(list("$:Dollar", "x:NCName", "instance:KeywordInstance", "of:KeywordOf",
				"xs:NCName", "::Colon", "integer:NCName"), labels("$x instance of xs:integer"));
	}

	@Test
	public void testCastAs() {
		assertEquals(list("$:Dollar", "s:NCName", "cast:KeywordCast", "as:KeywordAs",
				"xs:NCName", "::Colon", "integer:NCName"), labels("$s cast as xs:integer"));
	}

	@Test
	public void testCastableAs() {
		assertEquals(list("$:Dollar", "s:NCName", "castable:KeywordCastable", "as:KeywordAs",
				"xs:NCName", "::Colon", "integer:NCName"), labels("$s castable as xs:integer"));
	}

	// -------------------------------------------------------------------------
	// String literals
	// -------------------------------------------------------------------------

	@Test
	public void testStringLiteralSingleQuote() {
		assertEquals(list("'hello':StringLiteral"), labels("'hello'"));
	}

	@Test
	public void testStringLiteralDoubleQuote() {
		assertEquals(list("\"world\":StringLiteral"), labels("\"world\""));
	}

	@Test
	public void testStringLiteralEmpty() {
		assertEquals(list("'':StringLiteral"), labels("''"));
	}

	@Test
	public void testStringLiteralEscapedSingleQuote() {
		assertEquals(list("'it''s':StringLiteral"), labels("'it''s'"));
	}

	// -------------------------------------------------------------------------
	// Numeric literals
	// -------------------------------------------------------------------------

	@Test
	public void testIntegerLiteral() {
		assertEquals(list("42:IntegerLiteral"), labels("42"));
	}

	@Test
	public void testDecimalLiteralWithLeadingDigit() {
		assertEquals(list("3.14:DecimalLiteral"), labels("3.14"));
	}

	@Test
	public void testDecimalLiteralLeadingDot() {
		assertEquals(list(".5:DecimalLiteral"), labels(".5"));
	}

	@Test
	public void testDoubleLiteralExponent() {
		assertEquals(list("1e5:DoubleLiteral"), labels("1e5"));
	}

	@Test
	public void testDoubleLiteralNegativeExponent() {
		assertEquals(list("1.5e-3:DoubleLiteral"), labels("1.5e-3"));
	}

	// -------------------------------------------------------------------------
	// Function calls
	// -------------------------------------------------------------------------

	@Test
	public void testFunctionCallCount() {
		assertEquals(list("count:NCName", "(:OpenParen", "items:NCName", "):CloseParen"),
				labels("count(items)"));
	}

	@Test
	public void testFunctionCallStringLength() {
		assertEquals(list("string-length:NCName", "(:OpenParen", "$:Dollar", "x:NCName", "):CloseParen"),
				labels("string-length($x)"));
	}

	@Test
	public void testFunctionCallConcat() {
		assertEquals(list("concat:NCName", "(:OpenParen",
				"$:Dollar", "a:NCName", ",:Comma",
				"$:Dollar", "b:NCName", "):CloseParen"),
				labels("concat($a, $b)"));
	}

	@Test
	public void testFunctionCallNamespaced() {
		assertEquals(list("fn:NCName", "::Colon", "count:NCName", "(:OpenParen", "):CloseParen"),
				labels("fn:count()"));
	}

	@Test
	public void testNamedFunctionReference() {
		assertEquals(list("fn:NCName", "::Colon", "count:NCName", "#:Hash", "1:IntegerLiteral"),
				labels("fn:count#1"));
	}

	// -------------------------------------------------------------------------
	// Control-flow keywords
	// -------------------------------------------------------------------------

	@Test
	public void testForExpression() {
		assertEquals(list("for:KeywordFor", "$:Dollar", "x:NCName", "in:KeywordIn",
				"//:SlashSlash", "item:NCName", "return:KeywordReturn",
				"$:Dollar", "x:NCName", "/:Slash", "name:NCName"),
				labels("for $x in //item return $x/name"));
	}

	@Test
	public void testLetExpression() {
		// XPath let uses := (Colon then Equals)
		assertEquals(list("let:KeywordLet", "$:Dollar", "x:NCName", "::Colon", "=:Equals",
				"count:NCName", "(:OpenParen", "):CloseParen", "return:KeywordReturn",
				"$:Dollar", "x:NCName"),
				labels("let $x := count() return $x"));
	}

	@Test
	public void testIfExpression() {
		assertEquals(list("if:KeywordIf", "(:OpenParen", "$:Dollar", "x:NCName", "):CloseParen",
				"then:KeywordThen", "$:Dollar", "x:NCName",
				"else:KeywordElse", "0:IntegerLiteral"),
				labels("if ($x) then $x else 0"));
	}

	@Test
	public void testSomeExpression() {
		assertEquals(list("some:KeywordSome", "$:Dollar", "x:NCName", "in:KeywordIn",
				"//:SlashSlash", "item:NCName", "satisfies:KeywordSatisfies",
				"$:Dollar", "x:NCName", ">:GreaterThan", "0:IntegerLiteral"),
				labels("some $x in //item satisfies $x > 0"));
	}

	@Test
	public void testEveryExpression() {
		assertEquals(list("every:KeywordEvery", "$:Dollar", "x:NCName", "in:KeywordIn",
				"//:SlashSlash", "item:NCName", "satisfies:KeywordSatisfies",
				"$:Dollar", "x:NCName", ">:GreaterThan", "0:IntegerLiteral"),
				labels("every $x in //item satisfies $x > 0"));
	}

	// -------------------------------------------------------------------------
	// Predicates
	// -------------------------------------------------------------------------

	@Test
	public void testSimplePredicate() {
		assertEquals(list("//:SlashSlash", "item:NCName",
				"[:OpenBracket", "@:At", "price:NCName", ">:GreaterThan", "10:IntegerLiteral",
				"]:CloseBracket"),
				labels("//item[@price > 10]"));
	}

	@Test
	public void testPositionPredicate() {
		assertEquals(list("book:NCName", "[:OpenBracket", "1:IntegerLiteral", "]:CloseBracket"),
				labels("book[1]"));
	}

	@Test
	public void testLastPredicate() {
		assertEquals(list("item:NCName", "[:OpenBracket",
				"last:NCName", "(:OpenParen", "):CloseParen",
				"]:CloseBracket"),
				labels("item[last()]"));
	}

	// -------------------------------------------------------------------------
	// Complex expressions
	// -------------------------------------------------------------------------

	@Test
	public void testComplexCountBooksByAuthor() {
		assertEquals(list("count:NCName", "(:OpenParen",
				"//:SlashSlash", "book:NCName",
				"[:OpenBracket", "author:NCName",
				"=:Equals", "'Smith':StringLiteral", "]:CloseBracket",
				"):CloseParen"),
				labels("count(//book[author = 'Smith'])"));
	}

	@Test
	public void testComplexAxisWithKindTest() {
		assertEquals(list("ancestor-or-self:KeywordAncestorOrSelf", ":::ColonColon",
				"node:KeywordNode", "(:OpenParen", "):CloseParen"),
				labels("ancestor-or-self::node()"));
	}

	@Test
	public void testComplexElementWithTypeArg() {
		assertEquals(list("element:KeywordElement", "(:OpenParen",
				"book:NCName", ",:Comma",
				"xs:NCName", "::Colon", "anyType:NCName",
				"):CloseParen"),
				labels("element(book, xs:anyType)"));
	}

	@Test
	public void testComplexInstanceOfInPredicate() {
		assertEquals(list("//:SlashSlash", "item:NCName",
				"[:OpenBracket",
				".:Dot", "instance:KeywordInstance", "of:KeywordOf",
				"xs:NCName", "::Colon", "integer:NCName",
				"]:CloseBracket"),
				labels("//item[. instance of xs:integer]"));
	}

	// -------------------------------------------------------------------------
	// XPath comment
	// -------------------------------------------------------------------------

	@Test
	public void testXPathComment() {
		List<String> all = labels("(: this is a comment :)", true);
		assertEquals(1, all.size());
		assertEquals("(: this is a comment :):Comment", all.get(0));
	}

	@Test
	public void testXPathCommentNestedIgnored() {
		List<String> all = labels("count((: skip :))", true);
		long commentCount = all.stream().filter(l -> l.endsWith(":Comment")).count();
		assertEquals(1, commentCount);
	}

	// -------------------------------------------------------------------------
	// XPath 3.0 operators
	// -------------------------------------------------------------------------

	@Test
	public void testSimpleMapOperator() {
		assertEquals(list("//:SlashSlash", "book:NCName", "!:Exclamation",
				"string:NCName", "(:OpenParen", "@:At", "isbn:NCName", "):CloseParen"),
				labels("//book ! string(@isbn)"));
	}

	@Test
	public void testArrowOperator() {
		assertEquals(list("$:Dollar", "s:NCName", "=>:Arrow",
				"upper-case:NCName", "(:OpenParen", "):CloseParen"),
				labels("$s => upper-case()"));
	}

	// -------------------------------------------------------------------------
	// Sequence type occurrence indicators
	// -------------------------------------------------------------------------

	@Test
	public void testOccurrenceZeroOrOne() {
		assertEquals(list("xs:NCName", "::Colon", "integer:NCName", "?:Question"), labels("xs:integer?"));
	}

	@Test
	public void testOccurrenceZeroOrMore() {
		assertEquals(list("xs:NCName", "::Colon", "string:NCName", "*:Star"), labels("xs:string*"));
	}

	@Test
	public void testOccurrenceOneOrMore() {
		assertEquals(list("xs:NCName", "::Colon", "integer:NCName", "+:Plus"), labels("xs:integer+"));
	}

	// -------------------------------------------------------------------------
	// Whitespace handling
	// -------------------------------------------------------------------------

	@Test
	public void testWhitespaceIsEmitted() {
		List<String> withWs = labels("a + b", true);
		long wsCount = withWs.stream().filter(l -> l.endsWith(":Whitespace")).count();
		assertEquals(2, wsCount, "Spaces around + should produce 2 Whitespace tokens");
	}

	@Test
	public void testWhitespaceExcludedByDefault() {
		assertEquals(list("a:NCName", "+:Plus", "b:NCName"), labels("a + b"));
	}

	// -------------------------------------------------------------------------
	// Unicode name characters (XML NCName compliance)
	// -------------------------------------------------------------------------

	@Test
	public void testNameWithCombiningMark() {
		// U+0300 COMBINING GRAVE ACCENT is a combining mark — valid in NCName continuations
		// (isUnicodeIdentifierPart returns true for it)
		String name = "caf\u0300e"; // "café" with combining accent
		List<String> result = labels(name);
		assertEquals(1, result.size(), "Name with combining mark should be a single NCName token");
		assertEquals(name + ":NCName", result.get(0));
	}

	@Test
	public void testNameWithSurrogatePair() {
		// U+1F600 (😀) encoded as surrogate pair: isUnicodeIdentifierStart returns true
		// for most supplementary characters in letters category.
		// Use a CJK extension character (U+20000, encoded as surrogate pair D840 DC00)
		// which is a valid letter per Unicode.
		String surrogatePair = "\uD840\uDC00"; // U+20000, CJK Unified Ideograph Extension B
		String name = surrogatePair + "abc";
		List<String> result = labels(name);
		assertEquals(1, result.size(), "Name starting with surrogate pair should be a single NCName token");
		assertEquals(name + ":NCName", result.get(0));
	}

	@Test
	public void testUnterminatedComment() {
		// "(: unterminated" — missing ":)" — scanner should still return a Comment token
		// and isLastCommentUnterminated() should be true
		String xpath = "(: unterminated";
		XPathScanner scanner = XPathScanner.createScanner(xpath);
		XPathTokenType token = scanner.scan();
		assertEquals(XPathTokenType.Comment, token, "Unterminated comment should still produce a Comment token");
		assertEquals(true, scanner.isLastCommentUnterminated(),
				"isLastCommentUnterminated() must be true for '(: unterminated'");
	}

	@Test
	public void testTerminatedCommentIsNotUnterminated() {
		// "(: properly closed :)" — isLastCommentUnterminated() should be false
		String xpath = "(: properly closed :)";
		XPathScanner scanner = XPathScanner.createScanner(xpath);
		XPathTokenType token = scanner.scan();
		assertEquals(XPathTokenType.Comment, token);
		assertEquals(false, scanner.isLastCommentUnterminated(),
				"isLastCommentUnterminated() must be false for a properly closed comment");
	}
}
