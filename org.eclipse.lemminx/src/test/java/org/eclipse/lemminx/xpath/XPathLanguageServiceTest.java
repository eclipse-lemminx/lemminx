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
package org.eclipse.lemminx.xpath;

import static org.eclipse.lemminx.XMLAssert.c;
import static org.eclipse.lemminx.XMLAssert.r;
import static org.eclipse.lemminx.xpath.XPathAssert.assertCompletion;
import static org.eclipse.lemminx.xpath.XPathAssert.assertCompletionWithSnippets;
import static org.eclipse.lemminx.xpath.XPathAssert.assertCompletionXSLT;
import static org.eclipse.lemminx.xpath.XPathAssert.assertHighlight;
import static org.eclipse.lemminx.xpath.XPathAssert.assertNoDefinition;
import static org.eclipse.lemminx.xpath.XPathAssert.assertNoHighlight;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lsp4j.CompletionItem;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Comprehensive tests for all XPath language features via {@link XPathAssert}.
 *
 * <p>All tests go through {@link org.eclipse.lemminx.xpath.services.XPathLanguageService}
 * directly — no full XML language server pipeline needed.</p>
 */
public class XPathLanguageServiceTest {

	private static final String XS_NS  = "http://www.w3.org/2001/XMLSchema";
	private static final String XSL_NS = "http://www.w3.org/1999/XSL/Transform";


	// ======================================================================
	// Completion — axes
	// ======================================================================

	@Test
	public void testCompletionAxesNoSnippets() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("child::",              "child::"),
				c("parent::",             "parent::"),
				c("attribute::",          "attribute::"),
				c("descendant-or-self::", "descendant-or-self::"),
				c("namespace::",          "namespace::"));
	}

	@Test
	public void testCompletionAxesWithSnippets() throws BadLocationException {
		assertCompletionWithSnippets(xsd("<xs:assert test=\"|\"/>"),
				c("child::",     "child::${1:node()}"),
				c("parent::",    "parent::${1:node()}"),
				c("attribute::", "attribute::${1:*}"),
				c("namespace::", "namespace::${1:*}"));
	}

	// ======================================================================
	// Completion — functions
	// ======================================================================

	@Test
	public void testCompletionFunctionsNoSnippets() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("count()",   "count()"),
				c("string()",  "string()"),
				c("not()",     "not()"),
				c("true()",    "true()"),
				c("false()",   "false()"),
				c("distinct-values()", "distinct-values()"));
	}

	@Test
	public void testCompletionFunctionsWithSnippets() throws BadLocationException {
		assertCompletionWithSnippets(xsd("<xs:assert test=\"|\"/>"),
				c("count()",     "count(${1:sequence})"),
				c("not()",       "not(${1:expression})"),
				c("contains()",  "contains(${1:string}, ${2:substring})"),
				c("true()",      "true()"),
				c("false()",     "false()"));
	}

	// ======================================================================
	// Completion — operators
	// ======================================================================

	@Test
	public void testCompletionOperatorsNoSnippets() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("or",          "or"),
				c("and",         "and"),
				c("div",         "div"),
				c("mod",         "mod"),
				c("instance of", "instance of"),
				c("cast as",     "cast as"),
				c("idiv",        "idiv"));
	}

	@Test
	public void testCompletionOperatorsWithSnippets() throws BadLocationException {
		assertCompletionWithSnippets(xsd("<xs:assert test=\"|\"/>"),
				c("or",          "or ${1:condition}"),
				c("and",         "and ${1:condition}"),
				c("div",         "div ${1:divisor}"),
				c("instance of", "instance of ${1:type}"),
				c("cast as",     "cast as ${1:type}"),
				c("castable as", "castable as ${1:type}"),
				c("treat as",    "treat as ${1:type}"));
	}

	// ======================================================================
	// Completion — kind tests
	// ======================================================================

	@Test
	public void testCompletionKindTestsNoSnippets() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("node()",    "node()"),
				c("text()",    "text()"),
				c("comment()", "comment()"),
				c("element()", "element()"),
				c("item()",    "item()"));
	}

	@Test
	public void testCompletionKindTestsWithSnippets() throws BadLocationException {
		assertCompletionWithSnippets(xsd("<xs:assert test=\"|\"/>"),
				c("element()",        "element(${1:name})"),
				c("attribute()",      "attribute(${1:name})"),
				c("schema-element()", "schema-element(${1:name})"),
				c("node()",           "node()"),
				c("document-node()",  "document-node()"));
	}

	// ======================================================================
	// Completion — atomic types
	// ======================================================================

	@Test
	public void testCompletionAtomicTypes() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("xs:string",  "xs:string"),
				c("xs:integer", "xs:integer"),
				c("xs:boolean", "xs:boolean"),
				c("xs:date",    "xs:date"),
				c("xs:anyURI",  "xs:anyURI"));
	}

	// ======================================================================
	// Completion — documentation in popup
	// ======================================================================

	@Test
	public void testCompletionItemsHaveDocumentation() throws BadLocationException {
		String xml = xsd("<xs:assert test=\"|\"/>");
		
		// Get completion items
		List<CompletionItem> items = assertCompletion(xml,
				c("child::", "child::"),
				c("count()", "count()"),
				c("or", "or"),
				c("element()", "element()"),
				c("xs:string", "xs:string"));

		// Verify items have documentation with W3C links
		XPathAssert.assertCompletionHasDocumentation(items, "child::", "W3C Specification");
		XPathAssert.assertCompletionHasDocumentation(items, "count()", "W3C Specification");
		XPathAssert.assertCompletionHasDocumentation(items, "or", "W3C Specification");
		XPathAssert.assertCompletionHasDocumentation(items, "element()", "W3C Specification");
		XPathAssert.assertCompletionHasDocumentation(items, "xs:string", "W3C Specification");
	}

	// ======================================================================
	// Completion — version filtering (XPath 1.0 vs 2.0)
	// ======================================================================

	@Test
	public void testXPath10DoesNotOfferXPath20Items() throws BadLocationException {
		// XSLT 1.0 uses XPath 1.0 — distinct-values() and element() are 2.0+
		String xml = xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>");
		
		// Verify XPath 1.0 items are present, get full list for negative checks
		List<CompletionItem> items = assertCompletionXSLT(xml, c("count()", "count()"), c("node()", "node()"));
		List<String> labels = items.stream().map(CompletionItem::getLabel).collect(Collectors.toList());

		// Verify XPath 2.0+ items are absent
		assertFalse(labels.contains("distinct-values()"), "distinct-values() is XPath 2.0+, not in 1.0");
		assertFalse(labels.contains("element()"),         "element() kind test is XPath 2.0+, not in 1.0");
	}

	// ======================================================================
	// Document highlight
	// ======================================================================

	@Test
	public void testHighlightXPathNameInXSD() throws BadLocationException {
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\">"
				+ "<xs:complexType name=\"Addr\">"
				+ "<xs:sequence>"
				+ "<xs:element name=\"street\" type=\"xs:string\"/>"
				+ "</xs:sequence>"
				+ "<xs:assert test=\"str|eet != ''\"/>"
				+ "</xs:complexType>"
				+ "</xs:schema>";
		// The XPath step "street" resolves to xs:element name="street"; the provider
		// highlights the name attribute value (including quotes) of that declaration.
		assertHighlight(xml, r(0, 113, 0, 121));
	}

	@Test
	public void testNoHighlightOnNonXPathAttr() throws BadLocationException {
		assertNoHighlight("<foo bar=\"hel|lo\"/>");
	}

	// ======================================================================
	// Definition
	// ======================================================================

	@Test
	public void testNoDefinitionOnNonXPath() throws BadLocationException {
		assertNoDefinition("<foo bar=\"hel|lo\"/>");
	}

	// ======================================================================
	// Completion — XPath 1.0 newly-added functions present
	// ======================================================================

	@Test
	public void testCompletionIncludesBoolean() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("boolean()", "boolean()"));
	}

	@Test
	public void testCompletionIncludesFloor() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("floor()", "floor()"));
	}

	@Test
	public void testCompletionIncludesCeiling() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("ceiling()", "ceiling()"));
	}

	@Test
	public void testCompletionIncludesRound() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("round()", "round()"));
	}

	@Test
	public void testCompletionIncludesTranslate() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("translate()", "translate()"));
	}

	@Test
	public void testCompletionIncludesSubstringBefore() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("substring-before()", "substring-before()"));
	}

	@Test
	public void testCompletionIncludesId() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("id()", "id()"));
	}

	// ======================================================================
	// Completion — XPath 2.0 newly-added functions present
	// ======================================================================

	@Test
	public void testCompletionIncludesAbs() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("abs()", "abs()"));
	}

	@Test
	public void testCompletionIncludesRoundHalfToEven() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("round-half-to-even()", "round-half-to-even()"));
	}

	@Test
	public void testCompletionIncludesDeepEqual() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("deep-equal()", "deep-equal()"));
	}

	@Test
	public void testCompletionIncludesUpperCase() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("upper-case()", "upper-case()"));
	}

	@Test
	public void testCompletionIncludesLowerCase() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("lower-case()", "lower-case()"));
	}

	@Test
	public void testCompletionIncludesEncodeForUri() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("encode-for-uri()", "encode-for-uri()"));
	}

	@Test
	public void testCompletionIncludesQName() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("QName()", "QName()"));
	}

	@Test
	public void testCompletionIncludesTrace() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("trace()", "trace()"));
	}

	@Test
	public void testCompletionIncludesDocAvailable() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("doc-available()", "doc-available()"));
	}

	@Test
	public void testCompletionIncludesBaseUri() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("base-uri()", "base-uri()"));
	}

	@Test
	public void testCompletionIncludesNodeName() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("node-name()", "node-name()"));
	}

	// ======================================================================
	// Completion — XPath 3.0 math: / map: / array: functions present
	// ======================================================================

	@Test
	@Disabled("XPath 3.0+ math functions deferred; currently only XPath 2.0 functions available")
	public void testCompletionIncludesMathPi() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("math:pi()", "math:pi()"));
	}

	@Test
	@Disabled("XPath 3.0+ math functions deferred; currently only XPath 2.0 functions available")
	public void testCompletionIncludesMathSqrt() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("math:sqrt()", "math:sqrt()"));
	}

	@Test
	@Disabled("XPath 3.0+ map functions deferred; currently only XPath 2.0 functions available")
	public void testCompletionIncludesMapGet() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("map:get()", "map:get()"));
	}

	@Test
	@Disabled("XPath 3.0+ map functions deferred; currently only XPath 2.0 functions available")
	public void testCompletionIncludesMapKeys() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("map:keys()", "map:keys()"));
	}

	@Test
	@Disabled("XPath 3.0+ array functions deferred; currently only XPath 2.0 functions available")
	public void testCompletionIncludesArraySize() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("array:size()", "array:size()"));
	}

	@Test
	@Disabled("XPath 3.0+ array functions deferred; currently only XPath 2.0 functions available")
	public void testCompletionIncludesArrayGet() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("array:get()", "array:get()"));
	}

	// ======================================================================
	// Completion — XPath 2.0 functions with snippets
	// ======================================================================

	@Test
	public void testCompletionAbsWithSnippet() throws BadLocationException {
		assertCompletionWithSnippets(xsd("<xs:assert test=\"|\"/>"),
				c("abs()", "abs(${1:arg})"));
	}

	@Test
	public void testCompletionDeepEqualWithSnippet() throws BadLocationException {
		assertCompletionWithSnippets(xsd("<xs:assert test=\"|\"/>"),
				c("deep-equal()", "deep-equal(${1:parameter1}, ${2:parameter2})"));
	}

	@Test
	public void testCompletionUpperCaseWithSnippet() throws BadLocationException {
		assertCompletionWithSnippets(xsd("<xs:assert test=\"|\"/>"),
				c("upper-case()", "upper-case(${1:arg})"));
	}

	// ======================================================================
	// Completion — XPath 2.0 derived atomic types
	// ======================================================================

	@Test
	public void testCompletionIncludesXsLong() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("xs:long", "xs:long"));
	}

	@Test
	public void testCompletionIncludesXsFloat() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("xs:float", "xs:float"));
	}

	@Test
	public void testCompletionIncludesXsNCName() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("xs:NCName", "xs:NCName"));
	}

	@Test
	public void testCompletionIncludesXsHexBinary() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("xs:hexBinary", "xs:hexBinary"));
	}

	@Test
	public void testCompletionIncludesXsUntypedAtomic() throws BadLocationException {
		assertCompletion(xsd("<xs:assert test=\"|\"/>"),
				c("xs:untypedAtomic", "xs:untypedAtomic"));
	}

	// ======================================================================
	// Completion — version filtering (XPath 1.0 must NOT have 2.0 functions)
	// ======================================================================

	@Test
	public void testXPath10DoesNotOfferAbs() throws BadLocationException {
		String xml = xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>");
		
		// Verify XPath 1.0 functions are present, get full list for negative checks
		List<CompletionItem> items = assertCompletionXSLT(xml, 
				c("count()", "count()"), 
				c("floor()", "floor()"), 
				c("boolean()", "boolean()"));
		List<String> labels = items.stream().map(CompletionItem::getLabel).collect(Collectors.toList());

		// Verify XPath 2.0+ functions are absent
		assertFalse(labels.contains("abs()"),             "abs() is XPath 2.0+, not in 1.0");
		assertFalse(labels.contains("deep-equal()"),      "deep-equal() is XPath 2.0+, not in 1.0");
		assertFalse(labels.contains("upper-case()"),      "upper-case() is XPath 2.0+, not in 1.0");
		assertFalse(labels.contains("round-half-to-even()"), "round-half-to-even() is XPath 2.0+, not in 1.0");
	}

	@Test
	public void testXPath10DoesNotOfferMathOrMapFunctions() throws BadLocationException {
		String xml = xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>");
		
		// Get completion items (no need to verify XPath 1.0 items are present, just check 3.0 items are absent)
		List<CompletionItem> items = assertCompletionXSLT(xml);
		List<String> labels = items.stream().map(CompletionItem::getLabel).collect(Collectors.toList());

		// Verify XPath 3.0 functions are absent
		assertFalse(labels.contains("math:pi()"),    "math:pi() is XPath 3.0, not in 1.0");
		assertFalse(labels.contains("map:get()"),    "map:get() is XPath 3.0, not in 1.0");
		assertFalse(labels.contains("array:size()"), "array:size() is XPath 3.0, not in 1.0");
	}

	// ======================================================================
	// Completion — $variable trigger must not duplicate the '$' marker
	// ======================================================================

	@Test
	public void testVariableCompletionNoDollarDuplication() throws BadLocationException {
		// When cursor is after '$', accepting a variable must replace '$' + typed prefix,
		// not insert a second '$'. Check that the completion item range covers the '$'.
		String xml = xsl10("<xsl:template match=\"/\"><xsl:variable name=\"foo\"/>"
				+ "<xsl:value-of select=\"$f|\"/></xsl:template>");
		
		// Get completion items
		List<CompletionItem> items = assertCompletionXSLT(xml);
		List<String> labels = items.stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		
		// $foo must appear in suggestions
		assertTrue(labels.contains("$foo"), "Expected $foo in variable completions but got: " + labels);
		// No item should start with @$ (variable mixed into attribute completion)
		assertFalse(labels.stream().anyMatch(l -> l.startsWith("@$")),
				"Variable names must not appear as @$foo in completions");
	}

	// ======================================================================
	// Completion — '@' trigger must not include variable names
	// ======================================================================

	@Test
	public void testAtTriggerExcludesVariableNames() throws BadLocationException {
		// After '@', the provider should not suggest '$foo' (would produce @$foo)
		String xml = xsl10("<xsl:template match=\"/\"><xsl:variable name=\"foo\"/>"
				+ "<xsl:value-of select=\"@|\"/></xsl:template>");
		
		// Get completion items
		List<CompletionItem> items = assertCompletionXSLT(xml);
		List<String> labels = items.stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		
		assertFalse(labels.stream().anyMatch(l -> l.startsWith("@$")),
				"Variable names must not appear as @$foo after '@' trigger");
	}

	// ======================================================================
	// Scanner — exponent without digits is not a DoubleLiteral
	// ======================================================================

	@Test
	public void testScannerIncompleteExponentIsNotDouble() {
		// "1e" and "1e+" should not be scanned as DoubleLiteral
		org.eclipse.lemminx.xpath.parser.XPathScanner s1 =
				org.eclipse.lemminx.xpath.parser.XPathScanner.createScanner("1e");
		org.eclipse.lemminx.xpath.parser.XPathTokenType t1 = s1.scan();
		assertFalse(t1 == org.eclipse.lemminx.xpath.parser.XPathTokenType.DoubleLiteral,
				"'1e' should not be DoubleLiteral");

		org.eclipse.lemminx.xpath.parser.XPathScanner s2 =
				org.eclipse.lemminx.xpath.parser.XPathScanner.createScanner("1e+");
		org.eclipse.lemminx.xpath.parser.XPathTokenType t2 = s2.scan();
		assertFalse(t2 == org.eclipse.lemminx.xpath.parser.XPathTokenType.DoubleLiteral,
				"'1e+' should not be DoubleLiteral");

		// Valid case: "1e2" must remain DoubleLiteral
		org.eclipse.lemminx.xpath.parser.XPathScanner s3 =
				org.eclipse.lemminx.xpath.parser.XPathScanner.createScanner("1e2");
		org.eclipse.lemminx.xpath.parser.XPathTokenType t3 = s3.scan();
		assertTrue(t3 == org.eclipse.lemminx.xpath.parser.XPathTokenType.DoubleLiteral,
				"'1e2' must be DoubleLiteral");
	}

	// ======================================================================
	// Parser — schema-element() without name must report an error
	// ======================================================================

	@Test
	public void testParserSchemaElementRequiresName() {
		org.eclipse.lemminx.xpath.parser.XPathParser parser =
				org.eclipse.lemminx.xpath.parser.XPathParser.getInstance();
		org.eclipse.lemminx.xpath.XPathExpression expr =
				parser.parse("schema-element()", 0);
		assertFalse(expr.getErrors().isEmpty(),
				"schema-element() without name must produce a parser error");
	}

	// ======================================================================
	// Parser — trailing garbage after sequence type must report an error
	// ======================================================================

	@Test
	public void testParserTrailingGarbageReportsError() {
		org.eclipse.lemminx.xpath.parser.XPathParser parser =
				org.eclipse.lemminx.xpath.parser.XPathParser.getInstance();
		org.eclipse.lemminx.xpath.XPathExpression expr =
				parser.parse("xs:string garbage", 0);
		assertFalse(expr.getErrors().isEmpty(),
				"Trailing content after sequence type must produce a parser error");
	}

	// ======================================================================
	// Helpers
	// ======================================================================

	private static String xsd(String fragment) {
		return "<xs:schema xmlns:xs=\"" + XS_NS + "\">" + fragment + "</xs:schema>";
	}

	private static String xsl10(String body) {
		return "<xsl:stylesheet version=\"1.0\" xmlns:xsl=\"" + XSL_NS + "\">" + body + "</xsl:stylesheet>";
	}
}
