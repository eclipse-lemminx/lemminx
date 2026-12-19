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

import static org.eclipse.lemminx.xpath.XPathAssert.assertCompletion;
import static org.eclipse.lemminx.xpath.XPathAssert.assertCompletionWithSnippets;
import static org.eclipse.lemminx.xpath.XPathAssert.assertHighlight;
import static org.eclipse.lemminx.xpath.XPathAssert.assertHover;
import static org.eclipse.lemminx.xpath.XPathAssert.assertNoHighlight;
import static org.eclipse.lemminx.xpath.XPathAssert.assertNoHover;
import static org.eclipse.lemminx.xpath.XPathAssert.assertNoDefinition;
import static org.eclipse.lemminx.xpath.XPathAssert.c;
import static org.eclipse.lemminx.xpath.XPathAssert.getCompletions;
import static org.eclipse.lemminx.xpath.XPathAssert.r;
import static org.eclipse.lemminx.xpath.XPathAssert.XSD_SERVICE;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
	// Hover — axes (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnChildAxis() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"chi|ld::street\"/>"),
				"**`child::`**");
	}

	@Test
	public void testHoverOnChildAxisHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"chi|ld::street\"/>"),
				"W3C Specification");
	}

	@Test
	public void testHoverOnParentAxis() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"par|ent::node()\"/>"),
				"**`parent::`**");
	}

	@Test
	public void testHoverOnDescendantOrSelf() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"descendant-or-se|lf::node()\"/>"),
				"**`descendant-or-self::`**");
	}

	// ======================================================================
	// Hover — operators (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnOrOperator() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"a o|r b\"/>"),
				"**`or`**");
	}

	@Test
	public void testHoverOnOrOperatorHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"a o|r b\"/>"),
				"W3C Specification");
	}

	@Test
	public void testHoverOnAndOperator() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"a an|d b\"/>"),
				"**`and`**");
	}

	@Test
	public void testHoverOnInstanceOf() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"$x instan|ce of xs:integer\"/>"),
				"**`instance of`**");
	}

	// ======================================================================
	// Hover — kind tests (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnNodeKindTest() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"child::no|de()\"/>"),
				"**`node()`**");
	}

	@Test
	public void testHoverOnElementKindTest() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"child::elem|ent(street)\"/>"),
				"**`element()`**");
	}

	@Test
	public void testHoverOnElementKindTestHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"child::elem|ent(street)\"/>"),
				"W3C Specification");
	}

	// ======================================================================
	// Hover — functions (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnCount() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"cou|nt(streets)\"/>"),
				"**count**");
	}

	@Test
	public void testHoverOnCountHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"cou|nt(streets)\"/>"),
				"W3C Specification");
	}

	@Test
	public void testHoverOnDistinctValues() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"distinct-val|ues(items)\"/>"),
				"**distinct-values**");
	}

	// ======================================================================
	// Hover — atomic types (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnXsString() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"$x instance of xs:str|ing\"/>"),
				"**`xs:string`**");
	}

	@Test
	public void testHoverOnXsStringHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"$x instance of xs:str|ing\"/>"),
				"W3C Specification");
	}

	@Test
	public void testHoverOnXsInteger() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"$x instance of xs:integ|er\"/>"),
				"**`xs:integer`**");
	}

	// ======================================================================
	// Hover — no hover on non-XPath content
	// ======================================================================

	@Test
	public void testNoHoverOnNonXPathAttr() throws BadLocationException {
		assertNoHover("<foo bar=\"hel|lo\"/>");
	}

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
		List<CompletionItem> items = getCompletions(xsd("<xs:assert test=\"|\"/>"));

		// Axis has doc with W3C link
		items.stream().filter(i -> "child::".equals(i.getLabel())).findFirst()
				.ifPresent(i -> {
					assertNotNull(i.getDocumentation());
					assertTrue(i.getDocumentation().getRight().getValue().contains("W3C Specification"),
							"child:: should have W3C Specification link in documentation");
				});

		// Function has doc with W3C link
		items.stream().filter(i -> "count()".equals(i.getLabel())).findFirst()
				.ifPresent(i -> {
					assertNotNull(i.getDocumentation());
					assertTrue(i.getDocumentation().getRight().getValue().contains("W3C Specification"),
							"count() should have W3C Specification link in documentation");
				});

		// Operator has doc with W3C link
		items.stream().filter(i -> "or".equals(i.getLabel())).findFirst()
				.ifPresent(i -> {
					assertNotNull(i.getDocumentation());
					assertTrue(i.getDocumentation().getRight().getValue().contains("W3C Specification"),
							"'or' should have W3C Specification link in documentation");
				});

		// Kind test has doc with W3C link
		items.stream().filter(i -> "element()".equals(i.getLabel())).findFirst()
				.ifPresent(i -> {
					assertNotNull(i.getDocumentation());
					assertTrue(i.getDocumentation().getRight().getValue().contains("W3C Specification"),
							"element() should have W3C Specification link in documentation");
				});

		// Atomic type has doc with W3C link
		items.stream().filter(i -> "xs:string".equals(i.getLabel())).findFirst()
				.ifPresent(i -> {
					assertNotNull(i.getDocumentation());
					assertTrue(i.getDocumentation().getRight().getValue().contains("W3C Specification"),
							"xs:string should have W3C Specification link in documentation");
				});
	}

	// ======================================================================
	// Completion — version filtering (XPath 1.0 vs 2.0)
	// ======================================================================

	@Test
	public void testXPath10DoesNotOfferXPath20Items() throws BadLocationException {
		// XSLT 1.0 uses XPath 1.0 — distinct-values() and element() are 2.0+
		String xml = xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>");
		int offset = xml.indexOf('|');
		xml = xml.replace("|", "");
		org.eclipse.lemminx.dom.DOMDocument doc =
				org.eclipse.lemminx.dom.DOMParser.getInstance().parse(xml, XPathAssert.XSLT_URI, null);
		org.eclipse.lemminx.dom.DOMAttr attr = XPathAssert.findAttrAt(doc, offset);
		assertNotNull(attr, "Should find select attribute");

		List<CompletionItem> items = XPathAssert.XSLT_SERVICE.doCompletion(attr, offset, false);
		List<String> labels = items.stream().map(CompletionItem::getLabel).collect(Collectors.toList());

		assertFalse(labels.contains("distinct-values()"), "distinct-values() is XPath 2.0+, not in 1.0");
		assertFalse(labels.contains("element()"),         "element() kind test is XPath 2.0+, not in 1.0");
		assertTrue(labels.contains("count()"),            "count() is XPath 1.0");
		assertTrue(labels.contains("node()"),             "node() is XPath 1.0");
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
	// Hover — XPath 1.0 newly-added functions
	// ======================================================================

	@Test
	public void testHoverOnBoolean() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"boole|an(x)\"/>"),
				"**boolean**");
	}

	@Test
	public void testHoverOnBooleanHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"boole|an(x)\"/>"),
				"W3C Specification");
	}

	@Test
	public void testHoverOnFloor() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"flo|or(3.7)\"/>"),
				"**floor**");
	}

	@Test
	public void testHoverOnCeiling() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"ceil|ing(3.2)\"/>"),
				"**ceiling**");
	}

	@Test
	public void testHoverOnRound() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"rou|nd(3.5)\"/>"),
				"**round**");
	}

	@Test
	public void testHoverOnSubstringBefore() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"substring-bef|ore('a-b', '-')\"/>"),
				"**substring-before**");
	}

	@Test
	public void testHoverOnSubstringAfter() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"substring-aft|er('a-b', '-')\"/>"),
				"**substring-after**");
	}

	@Test
	public void testHoverOnTranslate() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"trans|late('abc', 'abc', 'ABC')\"/>"),
				"**translate**");
	}

	@Test
	public void testHoverOnLang() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"la|ng('en')\"/>"),
				"**lang**");
	}

	@Test
	public void testHoverOnId() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"i|d('ref1')\"/>"),
				"**id**");
	}

	// ======================================================================
	// Hover — XPath 2.0 newly-added functions
	// ======================================================================

	@Test
	public void testHoverOnAbs() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"ab|s(-3)\"/>"),
				"**abs**");
	}

	@Test
	public void testHoverOnAbsHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"ab|s(-3)\"/>"),
				"W3C Specification");
	}

	@Test
	public void testHoverOnRoundHalfToEven() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"round-half-to-ev|en(2.5)\"/>"),
				"**round-half-to-even**");
	}

	@Test
	public void testHoverOnDeepEqual() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"deep-equ|al($a, $b)\"/>"),
				"**deep-equal**");
	}

	@Test
	public void testHoverOnUpperCase() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"upper-ca|se('hello')\"/>"),
				"**upper-case**");
	}

	@Test
	public void testHoverOnLowerCase() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"lower-ca|se('HELLO')\"/>"),
				"**lower-case**");
	}

	@Test
	public void testHoverOnEncodeForUri() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"encode-for-u|ri($uri)\"/>"),
				"**encode-for-uri**");
	}

	@Test
	public void testHoverOnQName() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"QNa|me('http://example.com', 'xs:int')\"/>"),
				"**QName**");
	}

	@Test
	public void testHoverOnTrace() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"tra|ce($x, 'debug')\"/>"),
				"**trace**");
	}

	@Test
	public void testHoverOnDocAvailable() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"doc-availa|ble('foo.xml')\"/>"),
				"**doc-available**");
	}

	@Test
	public void testHoverOnBaseUri() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"base-u|ri()\"/>"),
				"**base-uri**");
	}

	@Test
	public void testHoverOnNodeName() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"node-na|me(.)\"/>"),
				"**node-name**");
	}

	// ======================================================================
	// Hover — XPath 3.0 math: / map: / array: functions
	// ======================================================================

	@Test
	public void testHoverOnMathPi() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"math:p|i()\"/>"),
				"**math:pi**");
	}

	@Test
	public void testHoverOnMathPiHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"math:p|i()\"/>"),
				"W3C Specification");
	}

	@Test
	public void testHoverOnMathSqrt() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"math:sq|rt(4)\"/>"),
				"**math:sqrt**");
	}

	@Test
	public void testHoverOnMapGet() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"map:g|et($m, 'key')\"/>"),
				"**map:get**");
	}

	@Test
	public void testHoverOnMapGetHasW3CLink() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"map:g|et($m, 'key')\"/>"),
				"W3C Specification");
	}

	@Test
	public void testHoverOnArraySize() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"array:si|ze($arr)\"/>"),
				"**array:size**");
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
		int offset = xml.indexOf('|');
		xml = xml.replace("|", "");
		org.eclipse.lemminx.dom.DOMDocument doc =
				org.eclipse.lemminx.dom.DOMParser.getInstance().parse(xml, XPathAssert.XSLT_URI, null);
		org.eclipse.lemminx.dom.DOMAttr attr = XPathAssert.findAttrAt(doc, offset);

		List<CompletionItem> items = XPathAssert.XSLT_SERVICE.doCompletion(attr, offset, false);
		List<String> labels = items.stream().map(CompletionItem::getLabel).collect(Collectors.toList());

		assertFalse(labels.contains("abs()"),             "abs() is XPath 2.0+, not in 1.0");
		assertFalse(labels.contains("deep-equal()"),      "deep-equal() is XPath 2.0+, not in 1.0");
		assertFalse(labels.contains("upper-case()"),      "upper-case() is XPath 2.0+, not in 1.0");
		assertFalse(labels.contains("round-half-to-even()"), "round-half-to-even() is XPath 2.0+, not in 1.0");
		assertTrue(labels.contains("count()"),            "count() is XPath 1.0");
		assertTrue(labels.contains("floor()"),            "floor() is XPath 1.0");
		assertTrue(labels.contains("boolean()"),          "boolean() is XPath 1.0");
	}

	@Test
	public void testXPath10DoesNotOfferMathOrMapFunctions() throws BadLocationException {
		String xml = xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>");
		int offset = xml.indexOf('|');
		xml = xml.replace("|", "");
		org.eclipse.lemminx.dom.DOMDocument doc =
				org.eclipse.lemminx.dom.DOMParser.getInstance().parse(xml, XPathAssert.XSLT_URI, null);
		org.eclipse.lemminx.dom.DOMAttr attr = XPathAssert.findAttrAt(doc, offset);

		List<CompletionItem> items = XPathAssert.XSLT_SERVICE.doCompletion(attr, offset, false);
		List<String> labels = items.stream().map(CompletionItem::getLabel).collect(Collectors.toList());

		assertFalse(labels.contains("math:pi()"),    "math:pi() is XPath 3.0, not in 1.0");
		assertFalse(labels.contains("map:get()"),    "map:get() is XPath 3.0, not in 1.0");
		assertFalse(labels.contains("array:size()"), "array:size() is XPath 3.0, not in 1.0");
	}

	// ======================================================================
	// Hover — XPath version label
	// ======================================================================

	@Test
	public void testHoverShowsXPathVersionForFunction() throws BadLocationException {
		// count() is XPath 1.0: hover must show "*XPath 1.0*".
		assertHover(xsd("<xs:assert test=\"cou|nt(x)\"/>"), "XPath 1.0");
	}

	@Test
	public void testHoverShowsXPathVersionForXPath2Function() throws BadLocationException {
		// abs() is XPath 2.0: hover must show "*XPath 2.0*".
		assertHover(xsd("<xs:assert test=\"ab|s(x)\"/>"), "XPath 2.0");
	}

	@Test
	public void testHoverShowsXPathVersionForAxis() throws BadLocationException {
		// child:: is XPath 1.0: hover must show "*XPath 1.0*".
		assertHover(xsd("<xs:assert test=\"chi|ld::street\"/>"), "XPath 1.0");
	}

	// ======================================================================
	// Hover — XPath comment between name and '('
	// ======================================================================

	@Test
	public void testHoverOnFunctionWithXPathComment() throws BadLocationException {
		// XPath comments between a function name and '(' must not suppress function hover.
		assertHover(xsd("<xs:assert test=\"cou|nt(: ignore :)(x)\"/>"), "count");
	}

	// ======================================================================
	// Hover — kind-test keyword used as step name
	// ======================================================================

	@Test
	public void testNoKindTestHoverOnElementUsedAsStepName() throws BadLocationException {
		// 'element' as a step name (not followed by '(') must not show kind-test hover.
		assertNoHover(xsd("<xs:assert test=\"child::elem|ent\"/>"));
	}

	// ======================================================================
	// Hover — predicate-aware prefix extraction
	// ======================================================================

	@Test
	public void testHoverOnStepAfterPredicatedPrefix() throws BadLocationException {
		// items[1]/price — the prefix "items[1]" must be preserved so the provider
		// can strip the predicate, resolve the Items type, and hover "price".
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"items[1]/pri|ce\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"price\" type=\"xs:decimal\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		assertHover(xml, "**price**");
	}

	@Test
	public void testHoverOnStepAfterBooleanExpressionPrefix() throws BadLocationException {
		// count(items)>0 and items/item/price — buildStepHover must extract only
		// "items/item" as the prefix, not the full expression from valueStart.
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"count(items)>0 and items/item/pri|ce\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"Item\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"price\" type=\"xs:decimal\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		assertHover(xml, "**price**");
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
		int offset = xml.indexOf('|');
		xml = xml.replace("|", "");
		org.eclipse.lemminx.dom.DOMDocument doc =
				org.eclipse.lemminx.dom.DOMParser.getInstance().parse(xml, XPathAssert.XSLT_URI, null);
		org.eclipse.lemminx.dom.DOMAttr attr = XPathAssert.findAttrAt(doc, offset);
		List<CompletionItem> items = XPathAssert.XSLT_SERVICE.doCompletion(attr, offset, false);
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
		int offset = xml.indexOf('|');
		xml = xml.replace("|", "");
		org.eclipse.lemminx.dom.DOMDocument doc =
				org.eclipse.lemminx.dom.DOMParser.getInstance().parse(xml, XPathAssert.XSLT_URI, null);
		org.eclipse.lemminx.dom.DOMAttr attr = XPathAssert.findAttrAt(doc, offset);
		List<CompletionItem> items = XPathAssert.XSLT_SERVICE.doCompletion(attr, offset, false);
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
