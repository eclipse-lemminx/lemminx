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
package org.eclipse.lemminx.extensions.xsl.xpath;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.extensions.index.WorkspaceIndex;
import org.eclipse.lemminx.extensions.xsl.settings.XSLTSettings;
import org.eclipse.lemminx.extensions.xsl.settings.XSLTSourceDocumentAssociation;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.xpath.XPathVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link XSLTXPathContextProvider}.
 */
public class XSLTXPathContextProviderTest {

	private XSLTXPathContextProvider provider;

	private static final String XSL_NS = "http://www.w3.org/1999/XSL/Transform";

	@BeforeEach
	public void setUp() {
		provider = new XSLTXPathContextProvider();
	}

	// --- canProvide ---

	@Test
	public void testCanProvideXslValueOfSelect() {
		DOMDocument doc = parse(xsl10("<xsl:value-of select=\"name\"/>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		assertTrue(provider.canProvide(attr));
	}

	@Test
	public void testCanProvideXslTemplateMatch() {
		DOMDocument doc = parse(xsl10("<xsl:template match=\"/\"/>"));
		DOMAttr attr = findAttr(doc, "template", "match");
		assertNotNull(attr);
		assertTrue(provider.canProvide(attr));
	}

	@Test
	public void testCanProvideXslIfTest() {
		DOMDocument doc = parse(xsl10("<xsl:template match=\"/\"><xsl:if test=\"true()\"/></xsl:template>"));
		DOMAttr attr = findAttr(doc, "if", "test");
		assertNotNull(attr);
		assertTrue(provider.canProvide(attr));
	}

	@Test
	public void testCanProvideXslForEachGroupGroupBy() {
		DOMDocument doc = parse(xsl20("<xsl:template match=\"/\"><xsl:for-each-group select=\"item\" group-by=\"@type\"/></xsl:template>"));
		DOMAttr attr = findAttr(doc, "for-each-group", "group-by");
		assertNotNull(attr);
		assertTrue(provider.canProvide(attr));
	}

	@Test
	public void testCannotProvideNonXslNamespace() {
		DOMDocument doc = parse("<foo:stylesheet version=\"1.0\" xmlns:foo=\"http://example.com\">" +
			"<foo:value-of select=\"name\"/></foo:stylesheet>");
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		assertFalse(provider.canProvide(attr));
	}

	@Test
	public void testCannotProvideUnknownAttr() {
		DOMDocument doc = parse(xsl10("<xsl:value-of mode=\"default\"/>"));
		DOMAttr attr = findAttr(doc, "value-of", "mode");
		assertNotNull(attr);
		assertFalse(provider.canProvide(attr));
	}

	@Test
	public void testCannotProvideNull() {
		assertFalse(provider.canProvide(null));
	}

	// --- getXPathVersion ---

	@Test
	public void testGetXPathVersion10() {
		DOMDocument doc = parse(xsl10("<xsl:value-of select=\"name\"/>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		assertEquals(XPathVersion.XPath_1_0, provider.getXPathVersion(attr));
	}

	@Test
	public void testGetXPathVersion20() {
		DOMDocument doc = parse(xsl20("<xsl:value-of select=\"name\"/>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		assertEquals(XPathVersion.XPath_2_0, provider.getXPathVersion(attr));
	}

	@Test
	public void testGetXPathVersion30() {
		DOMDocument doc = parse(
			"<xsl:stylesheet version=\"3.0\" xmlns:xsl=\"" + XSL_NS + "\">" +
			"<xsl:value-of select=\"name\"/></xsl:stylesheet>");
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		assertEquals(XPathVersion.XPath_3_1, provider.getXPathVersion(attr));
	}

	@Test
	public void testGetXPathVersionDefaultWhenNoVersion() {
		DOMDocument doc = parse(
			"<xsl:stylesheet xmlns:xsl=\"" + XSL_NS + "\">" +
			"<xsl:value-of select=\"name\"/></xsl:stylesheet>");
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		assertEquals(XPathVersion.XPath_2_0, provider.getXPathVersion(attr));
	}

	// --- collectElementNames / collectVariableNames ---

	@Test
	public void testCollectVariableNames() {
		DOMDocument doc = parse(xsl20(
			"<xsl:variable name=\"total\" select=\"0\"/>" +
			"<xsl:template match=\"/\">" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr);
		assertTrue(names.contains("$total"), "Expected '$total' from global xsl:variable");
	}

	@Test
	public void testCollectParamNames() {
		DOMDocument doc = parse(xsl20(
			"<xsl:template match=\"/\">" +
			"  <xsl:param name=\"inputDoc\"/>" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr);
		assertTrue(names.contains("$inputDoc"), "Expected '$inputDoc' from xsl:param");
	}

	@Test
	public void testCollectBothVariableAndParam() {
		DOMDocument doc = parse(xsl20(
			"<xsl:template match=\"/\">" +
			"  <xsl:variable name=\"foo\" select=\"1\"/>" +
			"  <xsl:param name=\"bar\"/>" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr);
		assertTrue(names.contains("$foo"));
		assertTrue(names.contains("$bar"));
	}

	@Test
	public void testNoDuplicateVariableNames() {
		DOMDocument doc = parse(xsl20(
			"<xsl:variable name=\"x\" select=\"1\"/>" +
			"<xsl:template match=\"/\">" +
			"  <xsl:variable name=\"x\" select=\"2\"/>" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr);
		assertEquals(1, names.stream().filter("$x"::equals).count(), "Should have $x exactly once");
	}

	// --- findDefinition ---

	@Test
	public void testFindDefinitionForVariableRef() {
		DOMDocument doc = parse(xsl20(
			"<xsl:variable name=\"total\" select=\"0\"/>" +
			"<xsl:template match=\"/\">" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		List<DOMRange> results = findDefinition(attr, "$total");
		assertEquals(1, results.size(), "Expected definition for $total");
		assertEquals("total", nameFrom(doc, results.get(0)),
				"Target must be xsl:variable @name value 'total'");
	}

	@Test
	public void testFindDefinitionForParamRef() {
		DOMDocument doc = parse(xsl20(
			"<xsl:template match=\"/\">" +
			"  <xsl:param name=\"inputDoc\"/>" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		List<DOMRange> results = findDefinition(attr, "$inputDoc");
		assertEquals(1, results.size(), "Expected definition for $inputDoc");
		assertEquals("inputDoc", nameFrom(doc, results.get(0)));
	}

	@Test
	public void testFindDefinitionForUnknownVariable() {
		DOMDocument doc = parse(xsl20(
			"<xsl:template match=\"/\">" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		List<DOMRange> results = findDefinition(attr, "$unknown");
		assertTrue(results.isEmpty(), "Unknown $variable must yield no definitions");
	}

	@Test
	public void testFindDefinitionForElementNameWithoutSource_returnsEmpty() {
		// Without a source document configured, element name lookup yields nothing
		DOMDocument doc = parse(xsl20(
			"<xsl:variable name=\"items\" select=\"0\"/>" +
			"<xsl:template match=\"/\">" +
			"  <xsl:value-of select=\"|\"/>" +
			"</xsl:template>"));
		DOMAttr attr = findAttr(doc, "value-of", "select");
		assertNotNull(attr);
		List<DOMRange> results = findDefinition(attr, "items"); // no $, no source configured
		assertTrue(results.isEmpty(),
				"Element name without source document must yield no definitions");
	}

	// --- Helpers ---

	private List<DOMRange> findDefinition(DOMAttr attr, String stepName) {
		List<DOMRange> results = new ArrayList<>();
		provider.findDefinition(attr, "", stepName, false, results::add);
		return results;
	}

	/** Strips surrounding quotes from a {@code @name} attribute value range. */
	private static String nameFrom(DOMDocument doc, DOMRange range) {
		return nameFromRange(range, doc.getText());
	}

	/** Strips surrounding quotes using the range's own owner document. */
	private static String nameFromRange(DOMRange range) {
		return nameFromRange(range, range.getOwnerDocument().getText());
	}

	private static String nameFromRange(DOMRange range, String docText) {
		String raw = docText.substring(range.getStart(), range.getEnd());
		if (raw.length() >= 2 && (raw.charAt(0) == '"' || raw.charAt(0) == '\'')) {
			return raw.substring(1, raw.length() - 1);
		}
		return raw;
	}

	private List<String> collectElementNames(DOMAttr attr) {
		List<String> result = new ArrayList<>();
		provider.collectElementNames(attr, "", result::add);
		return result;
	}

	// =========================================================================
	// Source document association — element/attribute completions from XSD
	// =========================================================================
	//
	// Setup: order.xsl is associated with order.xml via settings.
	//        order.xml declares order.xsd via xsi:noNamespaceSchemaLocation.
	//        The XSD defines: order → { customer, lines, billing, shipping, totals }
	//                         lines → { line }
	//                         line  → { product, quantity, price, lineTotal } + @lineNumber
	//                         customer → { firstName, lastName, email }
	//

	private static final String ORDER_XSL_URI = "file:///workspace/order.xsl";
	private static final String ORDER_XML_URI = "file:///workspace/order.xml";
	private static final String ORDER_XSD_URI = "file:///workspace/order.xsd";

	/** Minimal XML source document linking to order.xsd. */
	private static final String ORDER_XML =
		"<?xml-stylesheet type=\"text/xsl\" href=\"order.xsl\"?>" +
		"<order xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"" +
		"       xsi:noNamespaceSchemaLocation=\"order.xsd\"/>";

	/** XSD for the order document (English translation of the commande schema). */
	private static final String ORDER_XSD =
		"<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
		"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
		"  <xs:element name=\"order\">" +
		"    <xs:complexType>" +
		"      <xs:sequence>" +
		"        <xs:element name=\"customer\" type=\"CustomerType\"/>" +
		"        <xs:element name=\"lines\"    type=\"LinesType\"/>" +
		"        <xs:element name=\"billing\"  type=\"AddressType\"/>" +
		"        <xs:element name=\"shipping\" type=\"AddressType\"/>" +
		"        <xs:element name=\"totals\"   type=\"TotalsType\"/>" +
		"      </xs:sequence>" +
		"      <xs:attribute name=\"id\" type=\"xs:string\"/>" +
		"    </xs:complexType>" +
		"  </xs:element>" +
		"  <xs:complexType name=\"CustomerType\">" +
		"    <xs:sequence>" +
		"      <xs:element name=\"firstName\" type=\"xs:string\"/>" +
		"      <xs:element name=\"lastName\"  type=\"xs:string\"/>" +
		"      <xs:element name=\"email\"     type=\"xs:string\"/>" +
		"    </xs:sequence>" +
		"  </xs:complexType>" +
		"  <xs:complexType name=\"LinesType\">" +
		"    <xs:sequence>" +
		"      <xs:element name=\"line\" type=\"LineType\" maxOccurs=\"unbounded\"/>" +
		"    </xs:sequence>" +
		"  </xs:complexType>" +
		"  <xs:complexType name=\"LineType\">" +
		"    <xs:sequence>" +
		"      <xs:element name=\"product\"   type=\"xs:string\"/>" +
		"      <xs:element name=\"quantity\"  type=\"xs:integer\"/>" +
		"      <xs:element name=\"price\"     type=\"xs:decimal\"/>" +
		"      <xs:element name=\"lineTotal\" type=\"xs:decimal\"/>" +
		"    </xs:sequence>" +
		"    <xs:attribute name=\"lineNumber\" type=\"xs:integer\"/>" +
		"  </xs:complexType>" +
		"  <xs:complexType name=\"AddressType\">" +
		"    <xs:sequence>" +
		"      <xs:element name=\"street\"  type=\"xs:string\"/>" +
		"      <xs:element name=\"city\"    type=\"xs:string\"/>" +
		"      <xs:element name=\"country\" type=\"xs:string\"/>" +
		"    </xs:sequence>" +
		"  </xs:complexType>" +
		"  <xs:complexType name=\"TotalsType\">" +
		"    <xs:sequence>" +
		"      <xs:element name=\"subtotal\" type=\"xs:decimal\"/>" +
		"      <xs:element name=\"tax\"      type=\"xs:decimal\"/>" +
		"      <xs:element name=\"total\"    type=\"xs:decimal\"/>" +
		"    </xs:sequence>" +
		"  </xs:complexType>" +
		"</xs:schema>";

	/**
	 * Returns a provider wired with the order XSD association.
	 * The document provider resolves order.xml → order.xsd automatically.
	 */
	private XSLTXPathContextProvider providerWithOrderAssociation() {
		Map<String, DOMDocument> docs = new HashMap<>();
		docs.put(ORDER_XML_URI, parseDoc(ORDER_XML, ORDER_XML_URI));
		docs.put(ORDER_XSD_URI, parseDoc(ORDER_XSD, ORDER_XSD_URI));

		IXMLDocumentProvider mockProvider = uri -> docs.get(uri);

		XSLTSourceDocumentAssociation assoc = new XSLTSourceDocumentAssociation();
		assoc.setPattern("**/order.xsl");
		assoc.setXml("order.xml");
		XSLTSettings settings = new XSLTSettings();
		settings.setSourceDocuments(List.of(assoc));

		XSLTXPathContextProvider p = new XSLTXPathContextProvider(mockProvider, null);
		p.setXsltSettings(settings);
		return p;
	}

	// --- Completion: order root children ---

	@Test
	public void testCompletionInTemplateMatchingOrder_returnsOrderChildren() {
		// In <xsl:template match="/order">, select="" should propose direct children of order.
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(names.contains("customer"), "Expected 'customer'");
		assertTrue(names.contains("lines"),    "Expected 'lines'");
		assertTrue(names.contains("billing"),  "Expected 'billing'");
		assertTrue(names.contains("shipping"), "Expected 'shipping'");
		assertTrue(names.contains("totals"),   "Expected 'totals'");
	}

	@Test
	public void testCompletionInTemplateMatchingOrder_doesNotProposeUnrelatedElements() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertFalse(names.contains("line"),      "Should not expose nested 'line' at order level");
		assertFalse(names.contains("firstName"), "Should not expose 'firstName' at order level");
	}

	// --- Completion: for-each context tracking ---

	@Test
	public void testCompletionInForEachOnLines_returnsLineChildren() {
		// <xsl:for-each select="lines/line"> → context is LineType
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:for-each select=\"lines/line\">" +
				"    <xsl:value-of select=\"\"/>" +
				"  </xsl:for-each>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(names.contains("product"),   "Expected 'product' inside line");
		assertTrue(names.contains("quantity"),  "Expected 'quantity' inside line");
		assertTrue(names.contains("price"),     "Expected 'price' inside line");
		assertTrue(names.contains("lineTotal"), "Expected 'lineTotal' inside line");
	}

	@Test
	public void testCompletionInForEachOnLines_doesNotProposeOrderChildren() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:for-each select=\"lines/line\">" +
				"    <xsl:value-of select=\"\"/>" +
				"  </xsl:for-each>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertFalse(names.contains("customer"), "Should not propose order-level 'customer' inside line context");
	}

	@Test
	public void testCompletionInNestedForEach_contextChaining() {
		// template match="/order" + for-each select="lines" → context is LinesType → "line"
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:for-each select=\"lines\">" +
				"    <xsl:value-of select=\"\"/>" +
				"  </xsl:for-each>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(names.contains("line"), "Expected 'line' inside 'lines' context");
		assertFalse(names.contains("customer"), "Should not propose order-level siblings inside 'lines' context");
	}

	// --- Completion: attributes ---

	@Test
	public void testAttributeCompletionInLineContext_returnsLineNumber() {
		// Inside <xsl:for-each select="lines/line">, @lineNumber should be proposed
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:for-each select=\"lines/line\">" +
				"    <xsl:value-of select=\"\"/>" +
				"  </xsl:for-each>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> attrNames = collectAttributeNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(attrNames.contains("lineNumber"), "Expected '@lineNumber' attribute for LineType");
	}

	@Test
	public void testAttributeCompletionInOrderContext_returnsId() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> attrNames = collectAttributeNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(attrNames.contains("id"), "Expected '@id' attribute for order root");
	}

	// --- Hover ---

	@Test
	public void testHoverOnDirectChildOfOrder_returnsMarkdown() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"customer\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "customer", false, true);

		assertNotNull(hover, "Hover should return content for 'customer'");
		assertTrue(hover.contains("Element _of_ **order** *customer*"), "Hover should show 'Element of order customer'");
		assertTrue(hover.contains("**Type:** `CustomerType`"), "Hover should show Type: CustomerType");
	}

	@Test
	public void testHoverOnAttributeInLineContext_returnsMarkdown() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:for-each select=\"lines/line\">" +
				"    <xsl:value-of select=\"@lineNumber\"/>" +
				"  </xsl:for-each>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "lineNumber", true, true);

		assertNotNull(hover, "Hover should return content for '@lineNumber'");
		assertTrue(hover.contains("Attribute _of_ **line** *@lineNumber*"), "Hover should show 'Attribute of line @lineNumber'");
	}

	@Test
	public void testHoverOnUnknownElement_returnsNull() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"unknown\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "unknown", false, true);

		assertNull(hover, "Hover should return null for unknown element");
	}

	// --- Enhanced hover content tests ---

	@Test
	public void testHoverShowsXsdDeclarationKind_element() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"customer\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "customer", false, true);

		assertNotNull(hover, "Hover should return content for 'customer'");
		assertTrue(hover.contains("Element"), "Hover should start with 'Element'");
		assertTrue(hover.contains("*customer*"), "Hover should show element name in italic");
		assertTrue(hover.contains("_(xs:element)_"), "Hover should indicate xs:element declaration kind");
	}

	@Test
	public void testHoverShowsXsdDeclarationKind_attribute() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"@id\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "id", true, true);

		assertNotNull(hover, "Hover should return content for '@id'");
		assertTrue(hover.contains("Attribute"), "Hover should start with 'Attribute'");
		assertTrue(hover.contains("*@id*"), "Hover should show attribute name in italic");
		assertTrue(hover.contains("_(xs:attribute)_"), "Hover should indicate xs:attribute declaration kind");
	}

	@Test
	public void testHoverShowsParentElementForAttribute() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"@id\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "id", true, true);

		assertNotNull(hover, "Hover should return content for '@id'");
		assertTrue(hover.contains("Attribute _of_ **order**"), "Hover should show 'Attribute of order' for attribute");
	}

	@Test
	public void testHoverShowsInlineComplexType() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/\">" +
				"  <xsl:value-of select=\"order\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "order", false, true);

		assertNotNull(hover, "Hover should return content for 'order'");
		assertTrue(hover.contains("**Type:** _(inline complexType)_"), 
			"Hover should show Type: inline complexType");
	}

	@Test
	public void testHoverShowsNamedType() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"customer\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "customer", false, true);

		assertNotNull(hover, "Hover should return content for 'customer'");
		assertTrue(hover.contains("**Type:** `CustomerType`"), 
			"Hover should show Type: CustomerType");
	}

	@Test
	public void testHoverShowsOccurrenceConstraints() {
		// The 'line' element has maxOccurs="unbounded" in the XSD
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:for-each select=\"lines\">" +
				"    <xsl:value-of select=\"line\"/>" +
				"  </xsl:for-each>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "line", false, true);

		assertNotNull(hover, "Hover should return content for 'line'");
		assertTrue(hover.contains("Element _of_ **lines** *line*"), "Hover should show 'Element of lines line'");
		assertTrue(hover.contains("**Type:** `LineType`"), "Hover should show Type: LineType");
		assertTrue(hover.contains("**Occurrence:**"), 
			"Hover should show occurrence constraints section");
		assertTrue(hover.contains("unbounded"), 
			"Hover should show maxOccurs='unbounded' for 'line' element");
	}

	@Test
	public void testHoverShowsSchemaLocation() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"customer\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "customer", false, false);

		assertNotNull(hover, "Hover should return content for 'customer'");
		assertTrue(hover.contains("---"), "Hover should have separator before schema");
		assertTrue(hover.contains("Schema:"), "Hover should show schema location");
		assertTrue(hover.contains("order.xsd"), "Hover should show schema filename");
		assertFalse(hover.contains("[order.xsd]"), "Plain text hover should not contain markdown link");
	}

	@Test
	public void testHoverShowsSchemaLocationAsMarkdownLink() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"customer\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		String hover = providerWithOrderAssociation().getStepHover(attr, "", "customer", false, true);

		assertNotNull(hover, "Hover should return content for 'customer'");
		assertTrue(hover.contains("---"), "Hover should have separator before schema");
		assertTrue(hover.contains("_Schema:_"), "Hover should show schema location with markdown");
		assertTrue(hover.contains("[order.xsd](" + ORDER_XSD_URI + ")"), 
			"Markdown hover should contain clickable link to schema");
	}

	// --- No source configured — only variables proposed ---

	@Test
	public void testNoSourceDocument_onlyVariablesProposed() {
		// Provider without source document association → no XSD elements
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:variable name=\"myVar\" select=\"1\"/>" +
				"<xsl:template match=\"/order\">" +
				"  <xsl:value-of select=\"\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(new XSLTXPathContextProvider(), attr);

		assertTrue(names.contains("$myVar"), "Variable should still be proposed without source");
		assertFalse(names.contains("customer"), "XSD element must not appear without source document");
	}

	// --- Predicates stripped ---

	@Test
	public void testPredicatesInMatchAreStripped() {
		// match="/order[@id='X']" → predicates stripped → context is order
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order[@id='X']\">" +
				"  <xsl:value-of select=\"\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(names.contains("customer"), "Predicates in match must be stripped");
	}

	@Test
	public void testPredicatesInForEachAreStripped() {
		// for-each select="lines/line[1]" → predicates stripped → context is LineType
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"/order\">" +
				"  <xsl:for-each select=\"lines/line[1]\">" +
				"    <xsl:value-of select=\"\"/>" +
				"  </xsl:for-each>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(names.contains("product"), "Predicates in for-each must be stripped");
	}

	// --- getSourceDocumentKind / getSettingsSourceXmlForUri / resolveAbsoluteSourceXmlUri ---

	@Test
	public void testGetSourceDocumentKind_returnsSettings_whenSettingsMatch() {
		XSLTSourceDocumentAssociation assoc = new XSLTSourceDocumentAssociation();
		assoc.setPattern("**/order.xsl");
		assoc.setXml("order.xml");
		XSLTSettings settings = new XSLTSettings();
		settings.setSourceDocuments(List.of(assoc));

		XSLTXPathContextProvider p = new XSLTXPathContextProvider(null, null);
		p.setXsltSettings(settings);

		assertEquals(XSLTXPathContextProvider.SourceDocumentKind.SETTINGS,
				p.getSourceDocumentKind(ORDER_XSL_URI),
				"Kind must be SETTINGS when xml.xslt.sourceDocuments match");
	}

	@Test
	public void testGetSourceDocumentKind_returnsNull_whenNoSettings() {
		XSLTXPathContextProvider p = new XSLTXPathContextProvider(null, null);

		assertNull(p.getSourceDocumentKind(ORDER_XSL_URI),
				"Kind must be null when no source is configured");
	}

	@Test
	public void testGetSourceDocumentKind_returnsNull_whenPatternDoesNotMatch() {
		XSLTSourceDocumentAssociation assoc = new XSLTSourceDocumentAssociation();
		assoc.setPattern("**/invoice.xsl");
		assoc.setXml("invoice.xml");
		XSLTSettings settings = new XSLTSettings();
		settings.setSourceDocuments(List.of(assoc));

		XSLTXPathContextProvider p = new XSLTXPathContextProvider(null, null);
		p.setXsltSettings(settings);

		assertNull(p.getSourceDocumentKind(ORDER_XSL_URI),
				"Kind must be null when pattern does not match");
	}

	@Test
	public void testGetSourceDocumentKind_returnsXmlStylesheetPi_whenIndexMatches() {
		WorkspaceIndex mockIndex = new WorkspaceIndex() {
			@Override
			public java.util.List<String> findReferencingFiles(String name) {
				return "order.xsl".equals(name)
						? java.util.List.of(ORDER_XML_URI)
						: java.util.Collections.emptyList();
			}
		};
		// getIndexSourceXmlForUri loads the candidate document to validate the PI href,
		// so a document provider is required that can serve ORDER_XML.
		Map<String, DOMDocument> docs = new HashMap<>();
		docs.put(ORDER_XML_URI, parseDoc(ORDER_XML, ORDER_XML_URI));
		IXMLDocumentProvider mockProvider = uri -> docs.get(uri);
		XSLTXPathContextProvider p = new XSLTXPathContextProvider(mockProvider, () -> mockIndex);

		assertEquals(XSLTXPathContextProvider.SourceDocumentKind.XML_STYLESHEET_PI,
				p.getSourceDocumentKind(ORDER_XSL_URI),
				"Kind must be XML_STYLESHEET_PI when detected via workspace index");
	}

	@Test
	public void testGetIndexSourceXmlForUri_acceptsMatchingStylesheetPi() {
		// ORDER_XML contains <?xml-stylesheet … href="order.xsl"?> which resolves to ORDER_XSL_URI.
		Map<String, DOMDocument> docs = new HashMap<>();
		docs.put(ORDER_XML_URI, parseDoc(ORDER_XML, ORDER_XML_URI));
		IXMLDocumentProvider mockProvider = uri -> docs.get(uri);
		WorkspaceIndex mockIndex = new WorkspaceIndex() {
			@Override
			public java.util.List<String> findReferencingFiles(String name) {
				return "order.xsl".equals(name)
						? java.util.List.of(ORDER_XML_URI)
						: java.util.Collections.emptyList();
			}
		};
		XSLTXPathContextProvider p = new XSLTXPathContextProvider(mockProvider, () -> mockIndex);

		assertEquals(ORDER_XML_URI, p.getIndexSourceXmlForUri(ORDER_XSL_URI),
				"Must return the candidate whose PI href resolves to ORDER_XSL_URI");
	}

	@Test
	public void testGetIndexSourceXmlForUri_rejectsUnmatchedStylesheetPi() {
		// other.xml links to invoice.xsl, not order.xsl — must be rejected.
		String otherXmlUri = "file:///workspace/other.xml";
		String otherXml = "<?xml-stylesheet type=\"text/xsl\" href=\"invoice.xsl\"?><root/>";
		Map<String, DOMDocument> docs = new HashMap<>();
		docs.put(otherXmlUri, parseDoc(otherXml, otherXmlUri));
		IXMLDocumentProvider mockProvider = uri -> docs.get(uri);
		WorkspaceIndex mockIndex = new WorkspaceIndex() {
			@Override
			public java.util.List<String> findReferencingFiles(String name) {
				return "order.xsl".equals(name)
						? java.util.List.of(otherXmlUri)
						: java.util.Collections.emptyList();
			}
		};
		XSLTXPathContextProvider p = new XSLTXPathContextProvider(mockProvider, () -> mockIndex);

		assertNull(p.getIndexSourceXmlForUri(ORDER_XSL_URI),
				"Candidate whose PI href does not resolve to ORDER_XSL_URI must be rejected");
	}

	@Test
	public void testGetSettingsSourceXmlForUri_returnsXmlPath() {
		XSLTSourceDocumentAssociation assoc = new XSLTSourceDocumentAssociation();
		assoc.setPattern("**/order.xsl");
		assoc.setXml("order.xml");
		XSLTSettings settings = new XSLTSettings();
		settings.setSourceDocuments(List.of(assoc));

		XSLTXPathContextProvider p = new XSLTXPathContextProvider(null, null);
		p.setXsltSettings(settings);

		assertEquals("order.xml", p.getSettingsSourceXmlForUri(ORDER_XSL_URI));
	}

	@Test
	public void testResolveAbsoluteSourceXmlUri_resolvesRelativePath() {
		XSLTSourceDocumentAssociation assoc = new XSLTSourceDocumentAssociation();
		assoc.setPattern("**/order.xsl");
		assoc.setXml("order.xml");
		XSLTSettings settings = new XSLTSettings();
		settings.setSourceDocuments(List.of(assoc));

		XSLTXPathContextProvider p = new XSLTXPathContextProvider(null, null);
		p.setXsltSettings(settings);

		String resolved = p.resolveAbsoluteSourceXmlUri(ORDER_XSL_URI);
		assertNotNull(resolved, "Resolved URI must not be null");
		assertTrue(resolved.endsWith("order.xml"), "Resolved URI must end with 'order.xml'");
		assertTrue(resolved.startsWith("file:"), "Resolved URI must be a file: URI");
	}

	// --- match attribute completion: all element names ---

	@Test
	public void testMatchAttributeCompletionProposesAllElementNames() {
		// In <xsl:template match="...">, completion should propose ALL element names
		// from the XSD (not just root-level), since XPath patterns match any depth.
		DOMDocument xsl = parseDoc(
			xsl20Body("<xsl:template match=\"\"/>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "template", "match");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		// Global element
		assertTrue(names.contains("order"),     "Expected global 'order' element");
		// Children of order
		assertTrue(names.contains("customer"),  "Expected 'customer' child of order");
		assertTrue(names.contains("lines"),     "Expected 'lines' child of order");
		assertTrue(names.contains("billing"),   "Expected 'billing' child of order");
		// Deeply nested
		assertTrue(names.contains("line"),      "Expected nested 'line' element");
		assertTrue(names.contains("product"),   "Expected deeply nested 'product' element");
		assertTrue(names.contains("firstName"), "Expected deeply nested 'firstName' element");
	}

	@Test
	public void testMatchAttributeCompletionDoesNotDuplicateNames() {
		// AddressType is used for both billing and shipping; its children should appear only once.
		DOMDocument xsl = parseDoc(
			xsl20Body("<xsl:template match=\"\"/>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "template", "match");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertEquals(1, names.stream().filter("street"::equals).count(),
				"'street' (shared by billing+shipping AddressType) must appear exactly once");
	}

	// --- Completion: non-root template matches (fix: search XSD anywhere, not just globals) ---

	@Test
	public void testCompletionInTemplateMatchingNonRootElement_customer() {
		// <xsl:template match="customer"> — 'customer' is not a global xs:element,
		// but its children (firstName, lastName, email) must still be proposed.
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"customer\">" +
				"  <xsl:value-of select=\"\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(names.contains("firstName"), "Expected 'firstName' inside customer context");
		assertTrue(names.contains("lastName"),  "Expected 'lastName' inside customer context");
		assertTrue(names.contains("email"),     "Expected 'email' inside customer context");
		assertFalse(names.contains("customer"), "Should not expose 'customer' itself as a child");
	}

	@Test
	public void testCompletionInTemplateMatchingNonRootElement_line() {
		// <xsl:template match="line"> — deeply nested element, not a global xs:element
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"line\">" +
				"  <xsl:value-of select=\"\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr);

		assertTrue(names.contains("product"),   "Expected 'product' inside line context");
		assertTrue(names.contains("quantity"),  "Expected 'quantity' inside line context");
		assertTrue(names.contains("price"),     "Expected 'price' inside line context");
		assertTrue(names.contains("lineTotal"), "Expected 'lineTotal' inside line context");
	}

	// --- findDefinition: non-root template matches (fix: findDeclAnywhere fallback) ---

	@Test
	public void testFindDefinitionForSelectInNonRootTemplate_navigatesToXsd() {
		// <xsl:template match="billing"> + select="city"
		// 'billing' is resolved via the anywhere-fallback → AddressType → 'city' found.
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"billing\">" +
				"  <xsl:value-of select=\"city\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		XSLTXPathContextProvider p = providerWithOrderAssociation();
		List<DOMRange> results = new ArrayList<>();
		p.findDefinition(attr, "", "city", false, results::add);

		assertEquals(1, results.size(), "Expected one definition for 'city'");
		assertEquals("city", nameFromRange(results.get(0)),
				"Definition target must be xs:element name=\"city\" in the XSD");
	}

	@Test
	public void testFindDefinitionOnMatchAttributeItself_navigatesToXsd() {
		// Ctrl+Click on "billing" in match="billing" must navigate to
		// xs:element name="billing" in the XSD (found via anywhere-fallback).
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"billing\">" +
				"  <xsl:value-of select=\"city\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "template", "match");

		XSLTXPathContextProvider p = providerWithOrderAssociation();
		List<DOMRange> results = new ArrayList<>();
		p.findDefinition(attr, "", "billing", false, results::add);

		assertEquals(1, results.size(), "Expected one definition for 'billing' in match attribute");
		assertEquals("billing", nameFromRange(results.get(0)),
				"Definition target must be xs:element name=\"billing\" in the XSD");
	}

	@Test
	public void testMatchAttributeWithPathPrefixUsesNormalContextResolution() {
		// When the trigger '/' is at "order/", the extracted prefix is "order" (trigger not included).
		// Context resolves to order children — not all document elements.
		DOMDocument xsl = parseDoc(
			xsl20Body("<xsl:template match=\"order\"/>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "template", "match");

		List<String> names = collectElementNamesFrom(providerWithOrderAssociation(), attr, "order");

		assertTrue(names.contains("customer"), "Expected 'customer' after 'order' prefix");
		assertTrue(names.contains("lines"),    "Expected 'lines' after 'order' prefix");
		assertFalse(names.contains("product"), "Should not propose deeply nested 'product' at order level");
	}

	// =========================================================================
	// findDefinition: XML source without XSD
	// =========================================================================
	//
	// When no XSD is associated with the source XML, Ctrl+Click must navigate
	// to the first occurrence of the element in the XML document itself,
	// respecting the XPath context (template match).
	//

	/** Minimal XML source with no grammar association. */
	private static final String ORDER_XML_NO_XSD =
		"<order>" +
		"  <customer>" +
		"    <firstName>Alice</firstName>" +
		"    <lastName>Smith</lastName>" +
		"  </customer>" +
		"  <billing>" +
		"    <street>123 Main St</street>" +
		"    <city>Springfield</city>" +
		"    <country>US</country>" +
		"  </billing>" +
		"</order>";

	/** Provider wired with order.xml (no XSD) via settings. */
	private XSLTXPathContextProvider providerWithXmlOnlyAssociation() {
		Map<String, DOMDocument> docs = new HashMap<>();
		docs.put(ORDER_XML_URI, parseDoc(ORDER_XML_NO_XSD, ORDER_XML_URI));

		IXMLDocumentProvider mockProvider = uri -> docs.get(uri);

		XSLTSourceDocumentAssociation assoc = new XSLTSourceDocumentAssociation();
		assoc.setPattern("**/order.xsl");
		assoc.setXml("order.xml");
		XSLTSettings settings = new XSLTSettings();
		settings.setSourceDocuments(List.of(assoc));

		XSLTXPathContextProvider p = new XSLTXPathContextProvider(mockProvider, null);
		p.setXsltSettings(settings);
		return p;
	}

	@Test
	public void testFindDefinitionXmlFallback_rootContextNavigatesToXmlElement() {
		// <xsl:template match="order"> + select="customer" (XML only, no XSD)
		// Must navigate to the first <customer> element in the XML source.
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"order\">" +
				"  <xsl:value-of select=\"customer\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		XSLTXPathContextProvider p = providerWithXmlOnlyAssociation();
		List<DOMRange> results = new ArrayList<>();
		p.findDefinition(attr, "", "customer", false, results::add);

		assertEquals(1, results.size(), "Expected one definition via XML fallback");
		assertTrue(results.get(0) instanceof DOMElement,
				"XML fallback must yield a DOMElement (not an XSD range)");
		assertEquals("customer", ((DOMElement) results.get(0)).getLocalName(),
				"Must navigate to the <customer> element");
	}

	@Test
	public void testFindDefinitionXmlFallback_nonRootMatchContext_findsChildElement() {
		// <xsl:template match="billing"> + select="city" (XML only, no XSD)
		// 'billing' is not the root element; the fallback must still find <city>
		// inside <billing>, not just any <city> at any depth.
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"billing\">" +
				"  <xsl:value-of select=\"city\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		XSLTXPathContextProvider p = providerWithXmlOnlyAssociation();
		List<DOMRange> results = new ArrayList<>();
		p.findDefinition(attr, "", "city", false, results::add);

		assertEquals(1, results.size(), "Expected one definition via XML fallback");
		assertTrue(results.get(0) instanceof DOMElement);
		assertEquals("city", ((DOMElement) results.get(0)).getLocalName());
	}

	@Test
	public void testFindDefinitionXmlFallback_nonRootMatchContext_customer() {
		// <xsl:template match="customer"> + select="firstName"
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"customer\">" +
				"  <xsl:value-of select=\"firstName\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		XSLTXPathContextProvider p = providerWithXmlOnlyAssociation();
		List<DOMRange> results = new ArrayList<>();
		p.findDefinition(attr, "", "firstName", false, results::add);

		assertEquals(1, results.size(), "Expected one definition via XML fallback");
		assertTrue(results.get(0) instanceof DOMElement);
		assertEquals("firstName", ((DOMElement) results.get(0)).getLocalName());
	}

	@Test
	public void testFindDefinitionXmlFallback_nonExistentElement_returnsEmpty() {
		DOMDocument xsl = parseDoc(
			xsl20Body(
				"<xsl:template match=\"order\">" +
				"  <xsl:value-of select=\"nonExistent\"/>" +
				"</xsl:template>"),
			ORDER_XSL_URI);
		DOMAttr attr = findAttr(xsl, "value-of", "select");

		XSLTXPathContextProvider p = providerWithXmlOnlyAssociation();
		List<DOMRange> results = new ArrayList<>();
		p.findDefinition(attr, "", "nonExistent", false, results::add);

		assertTrue(results.isEmpty(), "Unknown element must yield no definitions");
	}

	// --- Helpers ---

	private List<String> collectElementNamesFrom(XSLTXPathContextProvider p, DOMAttr attr) {
		return collectElementNamesFrom(p, attr, "");
	}

	private List<String> collectElementNamesFrom(XSLTXPathContextProvider p, DOMAttr attr, String prefix) {
		List<String> result = new ArrayList<>();
		p.collectElementNames(attr, prefix, result::add);
		return result;
	}

	private List<String> collectAttributeNamesFrom(XSLTXPathContextProvider p, DOMAttr attr) {
		List<String> result = new ArrayList<>();
		p.collectAttributeNames(attr, "", result::add);
		return result;
	}

	private static String xsl10(String body) {
		return "<xsl:stylesheet version=\"1.0\" xmlns:xsl=\"" + XSL_NS + "\">" + body + "</xsl:stylesheet>";
	}

	private static String xsl20(String body) {
		return "<xsl:stylesheet version=\"2.0\" xmlns:xsl=\"" + XSL_NS + "\">" + body + "</xsl:stylesheet>";
	}

	/** Wraps body in xsl:stylesheet 2.0 with the given URI for use with providerWithOrderAssociation. */
	private static String xsl20Body(String body) {
		return "<xsl:stylesheet version=\"2.0\" xmlns:xsl=\"" + XSL_NS + "\">" + body + "</xsl:stylesheet>";
	}

	private static DOMDocument parse(String xml) {
		return DOMParser.getInstance().parse(xml, "test.xsl", null);
	}

	private static DOMDocument parseDoc(String xml, String uri) {
		return DOMParser.getInstance().parse(xml, uri, null);
	}

	private static DOMAttr findAttr(DOMDocument doc, String elementLocalName, String attrLocalName) {
		return findAttrInNode(doc, elementLocalName, attrLocalName);
	}

	private static DOMAttr findAttrInNode(DOMNode node, String elementLocalName, String attrLocalName) {
		if (node.isElement()) {
			DOMElement elem = (DOMElement) node;
			if (elementLocalName.equals(elem.getLocalName())) {
				DOMAttr attr = elem.getAttributeNode(attrLocalName);
				if (attr != null) {
					return attr;
				}
			}
		}
		if (node.getChildren() != null) {
			for (DOMNode child : node.getChildren()) {
				DOMAttr found = findAttrInNode(child, elementLocalName, attrLocalName);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}
}
