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
package org.eclipse.lemminx.extensions.xpath.completion;

import static org.eclipse.lemminx.XMLAssert.c;
import static org.eclipse.lemminx.XMLAssert.createSharedSettings;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.eclipse.lemminx.XMLAssert;
import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.services.XMLLanguageService;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.CompletionList;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link XPathCompletionParticipant}.
 */
public class XPathCompletionParticipantTest {

	private static final String XSL_NS = "http://www.w3.org/1999/XSL/Transform";
	private static final String XS_NS  = "http://www.w3.org/2001/XMLSchema";

	// ======================================================================
	// XSD @test attribute — axes
	// ======================================================================

	@Test
	public void testAxesInTestAttr() throws BadLocationException {
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"),
				c("child::", "child::"),
				c("parent::", "parent::"),
				c("self::", "self::"),
				c("ancestor::", "ancestor::"),
				c("ancestor-or-self::", "ancestor-or-self::"),
				c("descendant::", "descendant::"),
				c("descendant-or-self::", "descendant-or-self::"),
				c("following::", "following::"),
				c("following-sibling::", "following-sibling::"),
				c("preceding::", "preceding::"),
				c("preceding-sibling::", "preceding-sibling::"),
				c("attribute::", "attribute::"),
				c("namespace::", "namespace::"));
	}

	@Test
	public void testAbbreviatedAxesInTestAttr() throws BadLocationException {
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"),
				c(".", "."),
				c("..", ".."),
				c("@", "@"));
	}

	// ======================================================================
	// XSD @test — axes insert text (without snippets)
	// ======================================================================

	@Test
	public void testAxesInsertTextWithoutSnippets() throws BadLocationException {
		// Without snippet support, axes insert just the keyword
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"),
				c("child::",              "child::"),
				c("parent::",             "parent::"),
				c("self::",               "self::"),
				c("attribute::",          "attribute::"),
				c("ancestor::",           "ancestor::"),
				c("ancestor-or-self::",   "ancestor-or-self::"),
				c("descendant::",         "descendant::"),
				c("descendant-or-self::", "descendant-or-self::"),
				c("following::",          "following::"),
				c("following-sibling::",  "following-sibling::"),
				c("preceding::",          "preceding::"),
				c("preceding-sibling::",  "preceding-sibling::"),
				c("namespace::",          "namespace::"));
	}

	@Test
	public void testAxesInsertTextWithSnippets() throws BadLocationException {
		// With snippet support, axes append the default node-test placeholder
		XMLAssert.testCompletionFor(new XMLLanguageService(), xsd("<xs:assert test=\"|\"/>"),
				null, null, null, null,
				createSharedSettings(true, false),
				c("child::",              "child::${1:node()}"),
				c("parent::",             "parent::${1:node()}"),
				c("self::",               "self::${1:node()}"),
				c("attribute::",          "attribute::${1:*}"),
				c("ancestor::",           "ancestor::${1:node()}"),
				c("ancestor-or-self::",   "ancestor-or-self::${1:node()}"),
				c("descendant::",         "descendant::${1:node()}"),
				c("descendant-or-self::", "descendant-or-self::${1:node()}"),
				c("following::",          "following::${1:node()}"),
				c("following-sibling::",  "following-sibling::${1:node()}"),
				c("preceding::",          "preceding::${1:node()}"),
				c("preceding-sibling::",  "preceding-sibling::${1:node()}"),
				c("namespace::",          "namespace::${1:*}"));
	}

	@Test
	public void testAxisCompletionHasDocumentation() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"));
		Optional<CompletionItem> item = list.getItems().stream()
				.filter(i -> "child::".equals(i.getLabel()))
				.findFirst();
		assertTrue(item.isPresent(), "child:: must appear in completions");
		assertNotNull(item.get().getDocumentation(), "child:: must have documentation");
		String doc = item.get().getDocumentation().getRight().getValue();
		assertTrue(doc.contains("W3C Specification"), "child:: documentation must contain W3C Specification link");
		assertTrue(doc.contains("xpath-10"), "child:: documentation must link to XPath 1.0 spec");
	}

	// ======================================================================
	// XSD @test — functions (without snippets)
	// ======================================================================

	@Test
	public void testFunctionsInTestAttrNoSnippets() throws BadLocationException {
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"),
				c("count()", "count()"),
				c("string()", "string()"),
				c("not()", "not()"),
				c("true()", "true()"),
				c("false()", "false()"),
				c("position()", "position()"),
				c("last()", "last()"),
				c("contains()", "contains()"),
				c("starts-with()", "starts-with()"),
				c("ends-with()", "ends-with()"),
				c("normalize-space()", "normalize-space()"),
				c("empty()", "empty()"),
				c("exists()", "exists()"),
				c("matches()", "matches()"),
				c("tokenize()", "tokenize()"),
				c("name()", "name()"),
				c("local-name()", "local-name()"));
	}

	// ======================================================================
	// XSD @test — functions (with snippets)
	// ======================================================================

	@Test
	public void testFunctionsInTestAttrWithSnippets() throws BadLocationException {
		XMLAssert.testCompletionFor(new XMLLanguageService(), xsd("<xs:assert test=\"|\"/>"),
				null, null, null, null,
				createSharedSettings(true, false),
				c("count()", "count(${1:sequence})"),
				c("not()", "not(${1:expression})"),
				c("contains()", "contains(${1:string}, ${2:substring})"),
				c("replace()", "replace(${1:string}, ${2:pattern}, ${3:replacement})"),
				c("true()", "true()"),
				c("false()", "false()"),
				c("position()", "position()"));
	}

	// ======================================================================
	// XSD @test — axes with snippets
	// ======================================================================

	@Test
	public void testAxesInTestAttrWithSnippets() throws BadLocationException {
		XMLAssert.testCompletionFor(new XMLLanguageService(), xsd("<xs:assert test=\"|\"/>"),
				null, null, null, null,
				createSharedSettings(true, false),
				c("child::", "child::${1:node()}"),
				c("parent::", "parent::${1:node()}"),
				c("ancestor-or-self::", "ancestor-or-self::${1:node()}"),
				c("attribute::", "attribute::${1:*}"),
				c("namespace::", "namespace::${1:*}"));
	}

	// ======================================================================
	// XSD @test — node tests
	// ======================================================================

	@Test
	public void testNodeTestsInTestAttr() throws BadLocationException {
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"),
				c("node()", "node()"),
				c("text()", "text()"),
				c("comment()", "comment()"),
				c("processing-instruction()", "processing-instruction()"));
	}

	// ======================================================================
	// XSD element/attribute names from context
	// ======================================================================

	@Test
	public void testElementNamesInGeneralContext() throws BadLocationException {
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Address\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"street\" type=\"xs:string\"/>" +
			"      <xs:element name=\"city\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		XMLAssert.testCompletionFor(xml,
				c("street", "street"),
				c("city", "city"));
	}

	@Test
	public void testElementNamesAfterSlash() throws BadLocationException {
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"T\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"item/|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		XMLAssert.testCompletionFor(xml);
	}

	@Test
	public void testAttributeNamesAfterAt() throws BadLocationException {
		// Label shows "@status" (XPath attr syntax); insert text is "status" only
		// because '@' is already in the document.
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence><xs:element name=\"number\"/></xs:sequence>" +
			"    <xs:attribute name=\"status\" type=\"xs:string\"/>" +
			"    <xs:assert test=\"@|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		XMLAssert.testCompletionFor(xml, c("@status", "status"));
	}


	@Test
	public void testElementNamesAfterDescendantOrSelf() throws BadLocationException {
		// Test // (descendant-or-self axis) - should suggest all elements from schema
		// Note: Only child elements are suggested, not the root element itself
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:element name=\"root\">" +
			"    <xs:complexType>" +
			"      <xs:sequence>" +
			"        <xs:element name=\"child1\" />" +
			"        <xs:element name=\"child2\" />" +
			"      </xs:sequence>" +
			"      <xs:assert test=\"//|\"/>" +
			"    </xs:complexType>" +
			"  </xs:element>" +
			"</xs:schema>";
		XMLAssert.testCompletionFor(xml,
				c("child1", "child1"),
				c("child2", "child2"));
	}

	@Test
	public void testElementNamesAfterDescendantOrSelfWithPrefix() throws BadLocationException {
		// Test path// pattern - should suggest all descendants of the context element
		// section// collects all descendants of section element (paragraph, title)
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:element name=\"document\">" +
			"    <xs:complexType>" +
			"      <xs:sequence>" +
			"        <xs:element name=\"section\" type=\"Section\"/>" +
			"      </xs:sequence>" +
			"      <xs:assert test=\"section//|\"/>" +
			"    </xs:complexType>" +
			"  </xs:element>" +
			"  <xs:complexType name=\"Section\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"paragraph\" type=\"xs:string\"/>" +
			"      <xs:element name=\"title\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		XMLAssert.testCompletionFor(xml,
				c("paragraph", "paragraph"),
				c("title", "title"));
	}


	// ======================================================================
	// extractXPathPrefix — stops at non-path characters (spaces, operators)
	// ======================================================================

	/**
	 * When the XPath expression contains an operator before the path step,
	 * e.g. {@code or items/}, extractXPathPrefix must stop at the space before
	 * {@code or} and extract only {@code items} — not {@code or items}.
	 * The completion must therefore propose children of the {@code Items} type,
	 * not reproduce {@code items} itself from the root context.
	 */
	@Test
	public void testElementNamesAfterOperatorThenPath() throws BadLocationException {
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"      <xs:element name=\"total\" type=\"xs:decimal\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"@status = 'ok' or items/|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		CompletionList list = XMLAssert.testCompletionFor(xml);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("item"),
				"After 'or items/' must propose children of Items (item), extractXPathPrefix must stop at space");
		assertFalse(labels.contains("items"),
				"After 'or items/' must not reproduce 'items' — that would mean the prefix was not trimmed at the operator");
	}

	/**
	 * Same as above but with {@code and} operator — extractXPathPrefix stops at
	 * the space before the boolean keyword.
	 */
	@Test
	public void testElementNamesAfterAndOperatorThenPath() throws BadLocationException {
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Invoice\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"lines\" type=\"Lines\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"count(lines) > 0 and lines/|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Lines\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"line\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		CompletionList list = XMLAssert.testCompletionFor(xml);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("line"),
				"After 'and lines/' must propose children of Lines (line)");
		assertFalse(labels.contains("lines"),
				"After 'and lines/' must not reproduce 'lines' from root context");
	}

	/** Multi-step path: {@code items/item/} should propose children of {@code Item}. */
	@Test
	public void testElementNamesAfterMultiStepPath() throws BadLocationException {
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"items/item/|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"Item\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"name\" type=\"xs:string\"/>" +
			"      <xs:element name=\"price\" type=\"xs:decimal\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		XMLAssert.testCompletionFor(xml,
				c("name", "name"),
				c("price", "price"));
	}

	// ======================================================================
	// extractXPathPrefix — predicate-aware scanning
	// ======================================================================

	/**
	 * Predicated step: {@code items[1]/|} — the prefix must be {@code items[1]},
	 * not empty. The provider strips predicates to look up {@code items} and
	 * proposes its children.
	 */
	@Test
	public void testElementNamesAfterPredicatedStep() throws BadLocationException {
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"items[1]/|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		CompletionList list = XMLAssert.testCompletionFor(xml);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("item"),
				"items[1]/ should propose children of Items type (item), not root children");
	}

	/**
	 * Multi-predicated path: {@code orders[1]/items[@type='A']/|} — the prefix
	 * must traverse both predicated steps correctly.
	 */
	@Test
	public void testElementNamesAfterMultiPredicatedPath() throws BadLocationException {
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"orders\" type=\"Orders\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"orders[1]/items[@type='A']/|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Orders\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"line\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		CompletionList list = XMLAssert.testCompletionFor(xml);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("line"),
				"orders[1]/items[@type='A']/ should propose children of Items (line)");
	}

	// ======================================================================
	// No XPath completions for unrelated attributes
	// ======================================================================

	@Test
	public void testNoXPathCompletionForUnknownAttr() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(xml("<foo bar=\"|\"/>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("child::"), "child:: should not appear for @bar");
		assertFalse(labels.contains("count()"), "count() should not appear for @bar");
	}

	@Test
	public void testNoXPathCompletionForNonXsdTestAttr() throws BadLocationException {
		// Same attribute name but no xs: namespace → not recognised
		CompletionList list = XMLAssert.testCompletionFor(xml("<foo test=\"|\"/>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("child::"));
		assertFalse(labels.contains("count()"));
	}

	// ======================================================================
	// Fault-tolerance: completion inside partially-typed expression
	// ======================================================================

	@Test
	public void testCompletionAfterPartialExpression() throws BadLocationException {
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"count(|)\"/>"),
				c("child::", "child::"),
				c("node()", "node()"));
	}

	@Test
	public void testCompletionInEmptyTestAttr() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("child::"));
		assertTrue(labels.contains("count()"));
		assertTrue(labels.contains("node()"));
	}

	// ======================================================================
	// XSLT completion
	// ======================================================================

	@Test
	public void testXslSelectCompletionXPath10() throws BadLocationException {
		XMLAssert.testCompletionFor(xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"),
				c("child::", "child::"),
				c("count()", "count()"),
				c(".", "."));
	}

	@Test
	public void testXslMatchCompletionXPath20() throws BadLocationException {
		XMLAssert.testCompletionFor(xsl20("<xsl:template match=\"|\"/>"),
				c("child::", "child::"),
				c("count()", "count()"),
				c("distinct-values()", "distinct-values()"));
	}

	@Test
	public void testXslVariableNamesOfferedInSelect() throws BadLocationException {
		String xml = xsl20(
			"<xsl:variable name=\"total\" select=\"0\"/>" +
			"<xsl:template match=\"/\">" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>");
		CompletionList list = XMLAssert.testCompletionFor(xml);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("$total"), "Expected '$total' variable in XSLT select completions");
	}

	// ======================================================================
	// Version-aware filtering
	// ======================================================================

	@Test
	public void testXPath10DoesNotOfferDistinctValues() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("distinct-values()"), "distinct-values() is XPath 2.0+, must not appear for XPath 1.0");
	}

	@Test
	public void testXPath10DoesNotOfferAvg() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("avg()"), "avg() is XPath 2.0+, must not appear for XPath 1.0");
	}

	@Test
	public void testXPath10OffersCount() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("count()"), "count() is XPath 1.0, must appear for XPath 1.0");
	}

	@Test
	public void testXPath20OffersDistinctValues() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl20("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("distinct-values()"), "distinct-values() must appear for XPath 2.0");
	}

	@Test
	public void testXPath30OffersSortAndHead() throws BadLocationException {
		String xsl30 = "<xsl:stylesheet version=\"3.0\" xmlns:xsl=\"" + XSL_NS + "\">" +
			"<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>" +
			"</xsl:stylesheet>";
		CompletionList list = XMLAssert.testCompletionFor(xsl30);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("sort()"), "sort() must appear for XPath 3.0+");
		assertTrue(labels.contains("head()"), "head() must appear for XPath 3.0+");
	}

	@Test
	public void testXPath10DoesNotOfferSortOrHead() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("sort()"), "sort() is XPath 3.0+, must not appear for XPath 1.0");
		assertFalse(labels.contains("head()"), "head() is XPath 3.0+, must not appear for XPath 1.0");
	}

	// ======================================================================
	// Keyword operators
	// ======================================================================

	@Test
	public void testXPath10OffersOrAndDivMod() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("or"),  "or is XPath 1.0, must appear");
		assertTrue(labels.contains("and"), "and is XPath 1.0, must appear");
		assertTrue(labels.contains("div"), "div is XPath 1.0, must appear");
		assertTrue(labels.contains("mod"), "mod is XPath 1.0, must appear");
	}

	@Test
	public void testXPath10DoesNotOfferIdivOrUnion() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("idiv"),  "idiv is XPath 2.0+, must not appear for XPath 1.0");
		assertFalse(labels.contains("union"), "union is XPath 2.0+, must not appear for XPath 1.0");
	}

	@Test
	public void testXPath20OffersIdivUnionIntersectExcept() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl20("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("idiv"),      "idiv must appear for XPath 2.0+");
		assertTrue(labels.contains("union"),     "union must appear for XPath 2.0+");
		assertTrue(labels.contains("intersect"), "intersect must appear for XPath 2.0+");
		assertTrue(labels.contains("except"),    "except must appear for XPath 2.0+");
	}

	@Test
	public void testXPath20OffersQuantifiersAndFor() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl20("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("some $x in ... satisfies"),  "some quantifier must appear for XPath 2.0+");
		assertTrue(labels.contains("every $x in ... satisfies"), "every quantifier must appear for XPath 2.0+");
		assertTrue(labels.contains("for $x in ... return"),      "for expression must appear for XPath 2.0+");
	}

	@Test
	public void testXPath10DoesNotOfferQuantifiersOrFor() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("some $x in ... satisfies"),  "some quantifier is XPath 2.0+, must not appear for 1.0");
		assertFalse(labels.contains("every $x in ... satisfies"), "every quantifier is XPath 2.0+, must not appear for 1.0");
		assertFalse(labels.contains("for $x in ... return"),      "for expression is XPath 2.0+, must not appear for 1.0");
	}

	@Test
	public void testXPath30OffersLetReturn() throws BadLocationException {
		String xsl30 = "<xsl:stylesheet version=\"3.0\" xmlns:xsl=\"" + XSL_NS + "\">" +
			"<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>" +
			"</xsl:stylesheet>";
		CompletionList list = XMLAssert.testCompletionFor(xsl30);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("let $x := ... return"), "let expression must appear for XPath 3.0+");
	}

	@Test
	public void testXPath10DoesNotOfferLetReturn() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(
			xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("let $x := ... return"), "let expression is XPath 3.0+, must not appear for XPath 1.0");
	}

	@Test
	public void testXsdOperatorsAreOffered() throws BadLocationException {
		// xs:assert uses XPath 2.0 → operators from 1.0 and 2.0 must both be present
		CompletionList list = XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels.contains("or"),          "or must appear in xs:assert completions");
		assertTrue(labels.contains("and"),         "and must appear in xs:assert completions");
		assertTrue(labels.contains("idiv"),        "idiv (XPath 2.0+) must appear in xs:assert completions");
		assertTrue(labels.contains("instance of"), "instance of must appear in xs:assert completions");
	}

	@Test
	public void testOperatorsNotOfferedAfterSlashTrigger() throws BadLocationException {
		// After '/', only element names should be proposed — not operators
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence><xs:element name=\"item\" type=\"xs:string\"/></xs:sequence>" +
			"    <xs:assert test=\"items/|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		CompletionList list = XMLAssert.testCompletionFor(xml);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("or"),  "or must not appear after '/' trigger");
		assertFalse(labels.contains("and"), "and must not appear after '/' trigger");
	}

	@Test
	public void testOperatorsNotOfferedAfterAtTrigger() throws BadLocationException {
		// After '@', only attribute names should be proposed — not operators
		String xml =
			"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:attribute name=\"status\" type=\"xs:string\"/>" +
			"    <xs:assert test=\"@|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>";
		CompletionList list = XMLAssert.testCompletionFor(xml);
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("or"),  "or must not appear after '@' trigger");
		assertFalse(labels.contains("and"), "and must not appear after '@' trigger");
	}

	// ======================================================================
	// Kind test insert text — without/with snippets
	// ======================================================================

	@Test
	public void testKindTestsInsertTextWithoutSnippets() throws BadLocationException {
		// Without snippets, kind tests insert just the keyword
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"),
				c("node()",                   "node()"),
				c("text()",                   "text()"),
				c("comment()",                "comment()"),
				c("processing-instruction()", "processing-instruction()"),
				c("element()",                "element()"),
				c("attribute()",              "attribute()"),
				c("document-node()",          "document-node()"),
				c("item()",                   "item()"));
	}

	@Test
	public void testKindTestsInsertTextWithSnippets() throws BadLocationException {
		// With snippets, parameterised kind tests include a placeholder
		XMLAssert.testCompletionFor(new XMLLanguageService(), xsd("<xs:assert test=\"|\"/>"),
				null, null, null, null,
				createSharedSettings(true, false),
				c("node()",                   "node()"),
				c("text()",                   "text()"),
				c("processing-instruction()", "processing-instruction('${1:name}')"),
				c("element()",                "element(${1:name})"),
				c("attribute()",              "attribute(${1:name})"),
				c("schema-element()",         "schema-element(${1:name})"),
				c("schema-attribute()",       "schema-attribute(${1:name})"),
				c("document-node()",          "document-node()"),
				c("item()",                   "item()"),
				c("empty-sequence()",         "empty-sequence()"));
	}

	@Test
	public void testKindTestCompletionHasDocumentation() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"));
		Optional<CompletionItem> item = list.getItems().stream()
				.filter(i -> "element()".equals(i.getLabel()))
				.findFirst();
		assertTrue(item.isPresent(), "element() must appear in XSD (XPath 2.0) completions");
		assertNotNull(item.get().getDocumentation(), "element() must have documentation");
		String doc = item.get().getDocumentation().getRight().getValue();
		assertTrue(doc.contains("W3C Specification"), "element() documentation must contain W3C Specification link");
		assertTrue(doc.contains("xpath20"), "element() documentation must link to XPath 2.0 spec");
	}

	@Test
	public void testKindTestsVersionFiltering() throws BadLocationException {
		// element() is XPath 2.0+, must NOT appear for XPath 1.0
		CompletionList list10 = XMLAssert.testCompletionFor(
				xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels10 = list10.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels10.contains("element()"), "element() is XPath 2.0+, must not appear for XPath 1.0");
		assertFalse(labels10.contains("item()"),    "item() is XPath 2.0+, must not appear for XPath 1.0");
		assertTrue(labels10.contains("node()"),    "node() is XPath 1.0, must appear for XPath 1.0");

		// element() must appear for XPath 2.0
		CompletionList list20 = XMLAssert.testCompletionFor(
				xsl20("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels20 = list20.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertTrue(labels20.contains("element()"), "element() must appear for XPath 2.0+");
		assertTrue(labels20.contains("item()"),    "item() must appear for XPath 2.0+");
	}

	// ======================================================================
	// Atomic type completions
	// ======================================================================

	@Test
	public void testAtomicTypesInsertText() throws BadLocationException {
		// Atomic types are always plain-text insert
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"),
				c("xs:string",  "xs:string"),
				c("xs:integer", "xs:integer"),
				c("xs:boolean", "xs:boolean"),
				c("xs:date",    "xs:date"),
				c("xs:anyURI",  "xs:anyURI"));
	}

	@Test
	public void testAtomicTypeCompletionHasDocumentation() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"));
		Optional<CompletionItem> item = list.getItems().stream()
				.filter(i -> "xs:string".equals(i.getLabel()))
				.findFirst();
		assertTrue(item.isPresent(), "xs:string must appear in XSD completions");
		assertNotNull(item.get().getDocumentation(), "xs:string must have documentation");
		String doc = item.get().getDocumentation().getRight().getValue();
		assertTrue(doc.contains("W3C Specification"), "xs:string documentation must contain W3C Specification link");
		assertTrue(doc.contains("xmlschema-2"), "xs:string documentation must link to XML Schema spec");
	}

	@Test
	public void testAtomicTypesNotOfferedForXPath10() throws BadLocationException {
		// Atomic types (xs:*) are XPath 2.0+, must not appear in XPath 1.0 contexts
		CompletionList list = XMLAssert.testCompletionFor(
				xsl10("<xsl:template match=\"/\"><xsl:value-of select=\"|\"/></xsl:template>"));
		List<String> labels = list.getItems().stream().map(CompletionItem::getLabel).collect(Collectors.toList());
		assertFalse(labels.contains("xs:string"),  "xs:string is XPath 2.0+, must not appear for XPath 1.0");
		assertFalse(labels.contains("xs:integer"), "xs:integer is XPath 2.0+, must not appear for XPath 1.0");
	}

	// ======================================================================
	// Operator insert text — without snippets
	// ======================================================================

	@Test
	public void testOperatorsInsertTextWithoutSnippets() throws BadLocationException {
		// Without snippet support, operators insert just the keyword
		XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"),
				c("or",           "or"),
				c("and",          "and"),
				c("div",          "div"),
				c("mod",          "mod"),
				c("instance of",  "instance of"),
				c("cast as",      "cast as"),
				c("castable as",  "castable as"),
				c("treat as",     "treat as"),
				c("idiv",         "idiv"),
				c("for $x in ... return",     "for $x in ... return"),
				c("if () then else",           "if () then else"),
				c("some $x in ... satisfies",  "some $x in ... satisfies"));
	}

	// ======================================================================
	// Operator insert text — with snippets
	// ======================================================================

	@Test
	public void testOperatorsInsertTextWithSnippets() throws BadLocationException {
		// With snippet support, simple operators get a right-hand placeholder
		XMLAssert.testCompletionFor(new XMLLanguageService(), xsd("<xs:assert test=\"|\"/>"),
				null, null, null, null,
				createSharedSettings(true, false),
				c("or",           "or ${1:condition}"),
				c("and",          "and ${1:condition}"),
				c("div",          "div ${1:divisor}"),
				c("mod",          "mod ${1:divisor}"),
				c("instance of",  "instance of ${1:type}"),
				c("cast as",      "cast as ${1:type}"),
				c("castable as",  "castable as ${1:type}"),
				c("treat as",     "treat as ${1:type}"),
				c("idiv",         "idiv ${1:divisor}"),
				c("to",           "to ${1:end}"),
				c("for $x in ... return",     "for $${1:var} in ${2:sequence} return ${3:expr}"),
				c("some $x in ... satisfies", "some $${1:var} in ${2:sequence} satisfies ${3:condition}"),
				c("every $x in ... satisfies","every $${1:var} in ${2:sequence} satisfies ${3:condition}"),
				c("if () then else",          "if (${1:condition}) then ${2:then-expr} else ${3:else-expr}"));
	}

	// ======================================================================
	// Completion documentation (same as hover)
	// ======================================================================

	@Test
	public void testOperatorCompletionHasDocumentation() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"));
		Optional<CompletionItem> item = list.getItems().stream()
				.filter(i -> "or".equals(i.getLabel()))
				.findFirst();
		assertTrue(item.isPresent(), "or operator must appear in completions");
		assertNotNull(item.get().getDocumentation(), "or operator must have documentation");
		String doc = item.get().getDocumentation().getRight().getValue();
		assertTrue(doc.contains("W3C Specification"), "or documentation must contain W3C Specification link");
		assertTrue(doc.contains("xpath-10"), "or documentation must link to XPath 1.0 spec");
	}

	@Test
	public void testFunctionCompletionHasDocumentation() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"));
		Optional<CompletionItem> item = list.getItems().stream()
				.filter(i -> "count()".equals(i.getLabel()))
				.findFirst();
		assertTrue(item.isPresent(), "count() must appear in completions");
		assertNotNull(item.get().getDocumentation(), "count() must have documentation");
		String doc = item.get().getDocumentation().getRight().getValue();
		assertTrue(doc.contains("W3C Specification"), "count() documentation must contain W3C Specification link");
		assertTrue(doc.contains("xpath-functions"), "count() documentation must link to XPath functions spec");
	}

	@Test
	public void testOperator20CompletionHasDocumentation() throws BadLocationException {
		CompletionList list = XMLAssert.testCompletionFor(xsd("<xs:assert test=\"|\"/>"));
		Optional<CompletionItem> item = list.getItems().stream()
				.filter(i -> "instance of".equals(i.getLabel()))
				.findFirst();
		assertTrue(item.isPresent(), "instance of must appear in XSD (XPath 2.0) completions");
		assertNotNull(item.get().getDocumentation(), "instance of must have documentation");
		String doc = item.get().getDocumentation().getRight().getValue();
		assertTrue(doc.contains("W3C Specification"), "instance of documentation must contain W3C Specification link");
		assertTrue(doc.contains("xpath20"), "instance of documentation must link to XPath 2.0 spec");
	}

	// ======================================================================
	// Helpers
	// ======================================================================

	private static String xml(String fragment) {
		return "<root>" + fragment + "</root>";
	}

	private static String xsd(String fragment) {
		return "<xs:schema xmlns:xs=\"" + XS_NS + "\">" + fragment + "</xs:schema>";
	}

	private static String xsl10(String body) {
		return "<xsl:stylesheet version=\"1.0\" xmlns:xsl=\"" + XSL_NS + "\">" + body + "</xsl:stylesheet>";
	}

	private static String xsl20(String body) {
		return "<xsl:stylesheet version=\"2.0\" xmlns:xsl=\"" + XSL_NS + "\">" + body + "</xsl:stylesheet>";
	}
}
