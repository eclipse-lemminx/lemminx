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
package org.eclipse.lemminx.extensions.xsd.xpath;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.xpath.XPathVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link XSD11XPathContextProvider}.
 */
public class XSD11XPathContextProviderTest {

	private XSD11XPathContextProvider provider;

	@BeforeEach
	public void setUp() {
		provider = new XSD11XPathContextProvider();
	}

	// --- canProvide ---

	@Test
	public void testCanProvideNullAttr() {
		assertFalse(provider.canProvide(null));
	}

	@Test
	public void testCanProvideXsAssertTest() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"T\">" +
			"    <xs:assert test=\"true()\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		assertTrue(provider.canProvide(attr));
	}

	@Test
	public void testCanProvideXsAlternativeTest() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:element name=\"E\">" +
			"    <xs:alternative test=\"@type='a'\"/>" +
			"  </xs:element>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "alternative", "test");
		assertNotNull(attr);
		assertTrue(provider.canProvide(attr));
	}

	@Test
	public void testCanProvideXselectorXpath() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:unique name=\"U\">" +
			"    <xs:selector xpath=\"./item\"/>" +
			"  </xs:unique>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "selector", "xpath");
		assertNotNull(attr);
		assertTrue(provider.canProvide(attr));
	}

	@Test
	public void testCannotProvideNonXsNamespace() {
		DOMDocument doc = parse(
			"<foo:schema xmlns:foo=\"http://example.com\">" +
			"  <foo:complexType>" +
			"    <foo:assert test=\"true()\"/>" +
			"  </foo:complexType>" +
			"</foo:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		assertFalse(provider.canProvide(attr));
	}

	@Test
	public void testCannotProvideWrongLocalName() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:assert id=\"foo\"/>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "id");
		assertNotNull(attr);
		assertFalse(provider.canProvide(attr));
	}

	@Test
	public void testCannotProvideNoNamespace() {
		DOMDocument doc = parse("<assert test=\"true()\"/>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		assertFalse(provider.canProvide(attr));
	}

	// --- getXPathVersion ---

	@Test
	@Disabled("XPath 3.1 support deferred; currently XSD assertions use XPath 2.0")
	public void testGetXPathVersionIsXPath31() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"T\"><xs:assert test=\"1\"/></xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		assertEquals(XPathVersion.XPath_3_1, provider.getXPathVersion(attr));
	}

	// --- collectElementNames ---

	@Test
	public void testCollectElementNames() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"Address\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"street\" type=\"xs:string\"/>" +
			"      <xs:element name=\"city\" type=\"xs:string\"/>" +
			"      <xs:element name=\"zipCode\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr);
		assertTrue(names.contains("street"), "Expected 'street' in element names");
		assertTrue(names.contains("city"), "Expected 'city' in element names");
		assertTrue(names.contains("zipCode"), "Expected 'zipCode' in element names");
	}

	@Test
	public void testCollectElementNamesRecursesIntoSequence() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"T\">" +
			"    <xs:sequence>" +
			"      <xs:choice>" +
			"        <xs:element name=\"a\"/>" +
			"        <xs:element name=\"b\"/>" +
			"      </xs:choice>" +
			"      <xs:element name=\"c\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		List<String> names = collectElementNames(attr);
		assertTrue(names.contains("a"));
		assertTrue(names.contains("b"));
		assertTrue(names.contains("c"));
	}

	@Test
	public void testCollectElementNamesEmptyWhenNoElements() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"T\">" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		List<String> names = collectElementNames(attr);
		assertTrue(names.isEmpty());
	}

	// --- collectAttributeNames ---

	@Test
	public void testCollectAttributeNames() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"number\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:attribute name=\"status\" type=\"xs:string\"/>" +
			"    <xs:attribute name=\"version\" type=\"xs:string\"/>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectAttributeNames(attr);
		assertTrue(names.contains("status"), "Expected 'status' in attribute names");
		assertTrue(names.contains("version"), "Expected 'version' in attribute names");
	}

	@Test
	public void testCollectAttributeNamesEmptyWhenNoAttributes() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"T\">" +
			"    <xs:sequence><xs:element name=\"a\"/></xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		List<String> names = collectAttributeNames(attr);
		assertTrue(names.isEmpty());
	}

	// --- Path-aware traversal ---

	@Test
	public void testCollectElementNamesWithNamedTypeStep() {
		// items/ should propose children of ItemList type
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"ItemList\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"ItemList\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "items");
		assertTrue(names.contains("item"), "After 'items/' should propose children of ItemList");
		assertFalse(names.contains("items"), "Should not reproduce 'items' itself");
	}

	@Test
	public void testCollectElementNamesWithTwoSteps() {
		// items/item/ should propose children of Item type
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"Item\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"reference\" type=\"xs:string\"/>" +
			"      <xs:element name=\"quantity\" type=\"xs:integer\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		List<String> names = collectElementNames(attr, "items/item");
		assertTrue(names.contains("reference"), "After 'items/item/' should propose Item children");
		assertTrue(names.contains("quantity"));
		assertFalse(names.contains("item"), "Should not reproduce intermediate steps");
	}

	@Test
	public void testCollectElementNamesWithInlineType() {
		// Step navigates into an inline complexType (no type= attribute)
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"address\">" +
			"        <xs:complexType>" +
			"          <xs:sequence>" +
			"            <xs:element name=\"street\" type=\"xs:string\"/>" +
			"            <xs:element name=\"city\" type=\"xs:string\"/>" +
			"          </xs:sequence>" +
			"        </xs:complexType>" +
			"      </xs:element>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		List<String> names = collectElementNames(attr, "address");
		assertTrue(names.contains("street"));
		assertTrue(names.contains("city"));
	}

	@Test
	public void testCollectElementNamesEmptyPrefixReturnsRootContext() {
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"T\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"foo\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("foo"));
	}

	@Test
	public void testCollectAttributeNamesWithStep() {
		// items/@| should propose attributes of Items type
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence><xs:element name=\"item\" type=\"xs:string\"/></xs:sequence>" +
			"    <xs:attribute name=\"count\" type=\"xs:integer\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		List<String> names = collectAttributeNames(attr, "items");
		assertTrue(names.contains("count"), "After 'items/@' should propose Items attributes");
	}

	@Test
	public void testUnknownStepFallsBackToCurrentContext() {
		// If a step doesn't resolve, fall back gracefully (return current type's children)
		DOMDocument doc = parse(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType name=\"T\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"known\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		// "unknown" doesn't exist in schema — should not throw, just return something
		List<String> names = collectElementNames(attr, "unknown");
		assertNotNull(names); // No exception, graceful fallback
	}

	// --- Order schema integration tests ---

	private static final String NS = "xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"";

	/** Minimal shared type declarations reused across order tests. */
	private static String orderTypes() {
		return
			"  <xs:simpleType name=\"Price\">" +
			"    <xs:restriction base=\"xs:decimal\"/>" +
			"  </xs:simpleType>" +
			"  <xs:simpleType name=\"VatRate\">" +
			"    <xs:restriction base=\"xs:decimal\"/>" +
			"  </xs:simpleType>" +
			"  <xs:simpleType name=\"Quantity\">" +
			"    <xs:restriction base=\"xs:positiveInteger\"/>" +
			"  </xs:simpleType>" +
			"  <xs:simpleType name=\"ProductCode\">" +
			"    <xs:restriction base=\"xs:string\"/>" +
			"  </xs:simpleType>" +
			"  <xs:simpleType name=\"OrderStatus\">" +
			"    <xs:restriction base=\"xs:string\">" +
			"      <xs:enumeration value=\"draft\"/>" +
			"      <xs:enumeration value=\"confirmed\"/>" +
			"      <xs:enumeration value=\"shipped\"/>" +
			"      <xs:enumeration value=\"delivered\"/>" +
			"      <xs:enumeration value=\"cancelled\"/>" +
			"    </xs:restriction>" +
			"  </xs:simpleType>" +
			"  <xs:complexType name=\"Address\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"street\" type=\"xs:string\"/>" +
			"      <xs:element name=\"zipCode\" type=\"xs:string\"/>" +
			"      <xs:element name=\"city\" type=\"xs:string\"/>" +
			"      <xs:element name=\"country\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Customer\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"name\" type=\"xs:string\"/>" +
			"      <xs:element name=\"email\" type=\"xs:string\"/>" +
			"      <xs:element name=\"billingAddress\" type=\"Address\"/>" +
			"      <xs:element name=\"shippingAddress\" type=\"Address\" minOccurs=\"0\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"OrderLine\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"reference\" type=\"ProductCode\"/>" +
			"      <xs:element name=\"description\" type=\"xs:string\"/>" +
			"      <xs:element name=\"quantity\" type=\"Quantity\"/>" +
			"      <xs:element name=\"unitPrice\" type=\"Price\"/>" +
			"      <xs:element name=\"lineTotal\" type=\"Price\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"OrderLines\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"line\" type=\"OrderLine\" minOccurs=\"1\" maxOccurs=\"unbounded\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"OrderTotals\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"subtotal\" type=\"Price\"/>" +
			"      <xs:element name=\"vatRate\" type=\"VatRate\"/>" +
			"      <xs:element name=\"vatAmount\" type=\"Price\"/>" +
			"      <xs:element name=\"discount\" type=\"Price\"/>" +
			"      <xs:element name=\"total\" type=\"Price\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>";
	}

	@Test
	public void testOrderAddressChildren() {
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			orderTypes() +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("street"),   "Address should expose 'street'");
		assertTrue(names.contains("zipCode"),  "Address should expose 'zipCode'");
		assertTrue(names.contains("city"),     "Address should expose 'city'");
		assertTrue(names.contains("country"),  "Address should expose 'country'");
	}

	@Test
	public void testOrderCustomerChildren() {
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			orderTypes() +
			"</xs:schema>");
		// findAttr returns the first xs:assert/@test; that belongs to Address.
		// Build a schema with only Customer to target its assert.
		DOMDocument doc2 = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Address\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"street\" type=\"xs:string\"/>" +
			"      <xs:element name=\"zipCode\" type=\"xs:string\"/>" +
			"      <xs:element name=\"city\" type=\"xs:string\"/>" +
			"      <xs:element name=\"country\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Customer\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"name\" type=\"xs:string\"/>" +
			"      <xs:element name=\"email\" type=\"xs:string\"/>" +
			"      <xs:element name=\"billingAddress\" type=\"Address\"/>" +
			"      <xs:element name=\"shippingAddress\" type=\"Address\" minOccurs=\"0\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc2, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("name"),             "Customer should expose 'name'");
		assertTrue(names.contains("email"),            "Customer should expose 'email'");
		assertTrue(names.contains("billingAddress"),   "Customer should expose 'billingAddress'");
		assertTrue(names.contains("shippingAddress"),  "Customer should expose 'shippingAddress'");
	}

	@Test
	public void testOrderLineChildren() {
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:simpleType name=\"ProductCode\"><xs:restriction base=\"xs:string\"/></xs:simpleType>" +
			"  <xs:simpleType name=\"Price\"><xs:restriction base=\"xs:decimal\"/></xs:simpleType>" +
			"  <xs:simpleType name=\"Quantity\"><xs:restriction base=\"xs:positiveInteger\"/></xs:simpleType>" +
			"  <xs:complexType name=\"OrderLine\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"reference\" type=\"ProductCode\"/>" +
			"      <xs:element name=\"description\" type=\"xs:string\"/>" +
			"      <xs:element name=\"quantity\" type=\"Quantity\"/>" +
			"      <xs:element name=\"unitPrice\" type=\"Price\"/>" +
			"      <xs:element name=\"lineTotal\" type=\"Price\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("reference"),   "OrderLine should expose 'reference'");
		assertTrue(names.contains("description"), "OrderLine should expose 'description'");
		assertTrue(names.contains("quantity"),    "OrderLine should expose 'quantity'");
		assertTrue(names.contains("unitPrice"),   "OrderLine should expose 'unitPrice'");
		assertTrue(names.contains("lineTotal"),   "OrderLine should expose 'lineTotal'");
	}

	@Test
	public void testOrderLineTotalStep() {
		// lineTotal has type Price (simpleType) — navigating into it must return no completions
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:simpleType name=\"Price\"><xs:restriction base=\"xs:decimal\"/></xs:simpleType>" +
			"  <xs:simpleType name=\"Quantity\"><xs:restriction base=\"xs:positiveInteger\"/></xs:simpleType>" +
			"  <xs:complexType name=\"OrderLine\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"quantity\" type=\"Quantity\"/>" +
			"      <xs:element name=\"unitPrice\" type=\"Price\"/>" +
			"      <xs:element name=\"lineTotal\" type=\"Price\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// lineTotal is a simpleType leaf — no children exist, completions must be empty
		List<String> names = collectElementNames(attr, "lineTotal");
		assertTrue(names.isEmpty(),
				"After simpleType leaf 'lineTotal', completions must be empty (got: " + names + ")");
	}

	@Test
	public void testSimpleTypeLeafDoesNotLeakSiblings() {
		// Regression: before the fix, navigating into a simpleType leaf (e.g. sousTotal of type Prix)
		// returned the PARENT context (OrderLine siblings). It must return empty completions instead.
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:simpleType name=\"Prix\"><xs:restriction base=\"xs:decimal\"/></xs:simpleType>" +
			"  <xs:simpleType name=\"Quantite\"><xs:restriction base=\"xs:positiveInteger\"/></xs:simpleType>" +
			"  <xs:complexType name=\"LigneCommande\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"reference\" type=\"xs:string\"/>" +
			"      <xs:element name=\"designation\" type=\"xs:string\"/>" +
			"      <xs:element name=\"quantite\" type=\"Quantite\"/>" +
			"      <xs:element name=\"prixUnitaire\" type=\"Prix\"/>" +
			"      <xs:element name=\"sousTotal\" type=\"Prix\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// sousTotal/ must not propose LigneCommande's siblings
		List<String> names = collectElementNames(attr, "sousTotal");
		assertTrue(names.isEmpty(),
				"sousTotal has simpleType Prix — completions after 'sousTotal/' must be empty, got: " + names);
		assertFalse(names.contains("reference"),    "Must not leak sibling 'reference'");
		assertFalse(names.contains("designation"),  "Must not leak sibling 'designation'");
		assertFalse(names.contains("quantite"),     "Must not leak sibling 'quantite'");
		assertFalse(names.contains("prixUnitaire"), "Must not leak sibling 'prixUnitaire'");
		assertFalse(names.contains("sousTotal"),    "Must not leak sibling 'sousTotal'");
	}

	@Test
	public void testSimpleTypeLeafWithoutSlashStillShowsSiblings() {
		// Navigating to the parent context (no trailing step) must still work normally.
		// This verifies the fix doesn't break completion at the sousTotal level itself.
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:simpleType name=\"Prix\"><xs:restriction base=\"xs:decimal\"/></xs:simpleType>" +
			"  <xs:complexType name=\"LigneCommande\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"reference\" type=\"xs:string\"/>" +
			"      <xs:element name=\"sousTotal\" type=\"Prix\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// At the LigneCommande level (empty prefix) both elements should be proposed
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("reference"), "LigneCommande root context must offer 'reference'");
		assertTrue(names.contains("sousTotal"), "LigneCommande root context must offer 'sousTotal'");
	}

	@Test
	public void testOrderLinesLineStep() {
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:simpleType name=\"ProductCode\"><xs:restriction base=\"xs:string\"/></xs:simpleType>" +
			"  <xs:simpleType name=\"Price\"><xs:restriction base=\"xs:decimal\"/></xs:simpleType>" +
			"  <xs:simpleType name=\"Quantity\"><xs:restriction base=\"xs:positiveInteger\"/></xs:simpleType>" +
			"  <xs:complexType name=\"OrderLine\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"reference\" type=\"ProductCode\"/>" +
			"      <xs:element name=\"description\" type=\"xs:string\"/>" +
			"      <xs:element name=\"quantity\" type=\"Quantity\"/>" +
			"      <xs:element name=\"unitPrice\" type=\"Price\"/>" +
			"      <xs:element name=\"lineTotal\" type=\"Price\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"OrderLines\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"line\" type=\"OrderLine\" minOccurs=\"1\" maxOccurs=\"unbounded\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "line");
		assertTrue(names.contains("reference"),   "After 'line/' should propose OrderLine children");
		assertTrue(names.contains("description"), "After 'line/' should propose 'description'");
		assertTrue(names.contains("quantity"),    "After 'line/' should propose 'quantity'");
		assertTrue(names.contains("unitPrice"),   "After 'line/' should propose 'unitPrice'");
		assertTrue(names.contains("lineTotal"),   "After 'line/' should propose 'lineTotal'");
		assertFalse(names.contains("line"),       "Should not reproduce 'line' itself");
	}

	@Test
	public void testOrderTotalsChildren() {
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:simpleType name=\"Price\"><xs:restriction base=\"xs:decimal\"/></xs:simpleType>" +
			"  <xs:simpleType name=\"VatRate\"><xs:restriction base=\"xs:decimal\"/></xs:simpleType>" +
			"  <xs:complexType name=\"OrderTotals\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"subtotal\" type=\"Price\"/>" +
			"      <xs:element name=\"vatRate\" type=\"VatRate\"/>" +
			"      <xs:element name=\"vatAmount\" type=\"Price\"/>" +
			"      <xs:element name=\"discount\" type=\"Price\"/>" +
			"      <xs:element name=\"total\" type=\"Price\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("subtotal"),  "OrderTotals should expose 'subtotal'");
		assertTrue(names.contains("vatRate"),   "OrderTotals should expose 'vatRate'");
		assertTrue(names.contains("vatAmount"), "OrderTotals should expose 'vatAmount'");
		assertTrue(names.contains("discount"),  "OrderTotals should expose 'discount'");
		assertTrue(names.contains("total"),     "OrderTotals should expose 'total'");
	}

	@Test
	public void testOrderRootLinesStep() {
		// Root order has an inline complexType; prefix "lines" navigates into OrderLines → should offer "line"
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"OrderLines\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"line\" type=\"xs:string\" minOccurs=\"1\" maxOccurs=\"unbounded\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Customer\">" +
			"    <xs:sequence><xs:element name=\"name\" type=\"xs:string\"/></xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:element name=\"order\">" +
			"    <xs:complexType>" +
			"      <xs:sequence>" +
			"        <xs:element name=\"number\" type=\"xs:string\"/>" +
			"        <xs:element name=\"customer\" type=\"Customer\"/>" +
			"        <xs:element name=\"lines\" type=\"OrderLines\"/>" +
			"      </xs:sequence>" +
			"      <xs:assert test=\"1\"/>" +
			"    </xs:complexType>" +
			"  </xs:element>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "lines");
		assertTrue(names.contains("line"), "After 'lines/' should propose OrderLines children");
		assertFalse(names.contains("number"), "Should not expose root-level siblings");
	}

	@Test
	public void testOrderRootLinesLineStep() {
		// prefix "lines/line" navigates through OrderLines → line (OrderLine) → children of OrderLine
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:simpleType name=\"Price\"><xs:restriction base=\"xs:decimal\"/></xs:simpleType>" +
			"  <xs:simpleType name=\"Quantity\"><xs:restriction base=\"xs:positiveInteger\"/></xs:simpleType>" +
			"  <xs:complexType name=\"OrderLine\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"reference\" type=\"xs:string\"/>" +
			"      <xs:element name=\"description\" type=\"xs:string\"/>" +
			"      <xs:element name=\"quantity\" type=\"Quantity\"/>" +
			"      <xs:element name=\"unitPrice\" type=\"Price\"/>" +
			"      <xs:element name=\"lineTotal\" type=\"Price\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"OrderLines\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"line\" type=\"OrderLine\" maxOccurs=\"unbounded\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:element name=\"order\">" +
			"    <xs:complexType>" +
			"      <xs:sequence>" +
			"        <xs:element name=\"number\" type=\"xs:string\"/>" +
			"        <xs:element name=\"lines\" type=\"OrderLines\"/>" +
			"      </xs:sequence>" +
			"      <xs:assert test=\"1\"/>" +
			"    </xs:complexType>" +
			"  </xs:element>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "lines/line");
		assertTrue(names.contains("reference"),   "After 'lines/line/' should propose OrderLine children");
		assertTrue(names.contains("description"), "After 'lines/line/' should propose 'description'");
		assertTrue(names.contains("quantity"),    "After 'lines/line/' should propose 'quantity'");
		assertTrue(names.contains("unitPrice"),   "After 'lines/line/' should propose 'unitPrice'");
		assertTrue(names.contains("lineTotal"),   "After 'lines/line/' should propose 'lineTotal'");
	}

	@Test
	public void testOrderRootAttributes() {
		// Root order complexType has @status attribute — should appear in collectAttributeNames
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:simpleType name=\"OrderStatus\"><xs:restriction base=\"xs:string\"/></xs:simpleType>" +
			"  <xs:element name=\"order\">" +
			"    <xs:complexType>" +
			"      <xs:sequence>" +
			"        <xs:element name=\"number\" type=\"xs:string\"/>" +
			"      </xs:sequence>" +
			"      <xs:attribute name=\"status\" type=\"OrderStatus\" use=\"required\"/>" +
			"      <xs:assert test=\"1\"/>" +
			"    </xs:complexType>" +
			"  </xs:element>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> attrs = collectAttributeNames(attr, "");
		assertTrue(attrs.contains("status"), "Root order should expose @status attribute");
	}

	@Test
	public void testOrderAddressBillingStep() {
		// In Customer context, prefix "billingAddress" navigates into Address type → street/zipCode/city/country
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Address\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"street\" type=\"xs:string\"/>" +
			"      <xs:element name=\"zipCode\" type=\"xs:string\"/>" +
			"      <xs:element name=\"city\" type=\"xs:string\"/>" +
			"      <xs:element name=\"country\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Customer\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"name\" type=\"xs:string\"/>" +
			"      <xs:element name=\"email\" type=\"xs:string\"/>" +
			"      <xs:element name=\"billingAddress\" type=\"Address\"/>" +
			"      <xs:element name=\"shippingAddress\" type=\"Address\" minOccurs=\"0\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "billingAddress");
		assertTrue(names.contains("street"),  "After 'billingAddress/' should propose Address children");
		assertTrue(names.contains("zipCode"), "After 'billingAddress/' should propose 'zipCode'");
		assertTrue(names.contains("city"),    "After 'billingAddress/' should propose 'city'");
		assertTrue(names.contains("country"), "After 'billingAddress/' should propose 'country'");
		assertFalse(names.contains("name"),   "Should not expose Customer-level siblings");
	}

	@Test
	public void testSelfStepKeepsContext() {
		// A "." step means "self" — context should not change
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"customer\" type=\"xs:string\"/>" +
			"      <xs:element name=\"lines\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// "." step should keep the Order context, same as empty prefix
		List<String> names = collectElementNames(attr, ".");
		assertTrue(names.contains("customer"), "Self step '.' must keep context — should offer 'customer'");
		assertTrue(names.contains("lines"),    "Self step '.' must keep context — should offer 'lines'");
	}

	@Test
	public void testWildcardStepReturnsNoCompletions() {
		// A "*" step means any child — type is indeterminate, so no completions
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// "*" cannot be resolved to a specific type — must return empty
		List<String> names = collectElementNames(attr, "*");
		assertTrue(names.isEmpty(), "Wildcard step '*' should yield no completions (got: " + names + ")");
	}

	@Test
	public void testPredicateInPathIsIgnoredForNavigation() {
		// "items[1]/item" should navigate into Items type the same as "items/item"
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"Item\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"sku\" type=\"xs:string\"/>" +
			"      <xs:element name=\"qty\" type=\"xs:integer\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// Predicate [1] on "items" should be stripped; navigation should still reach Item
		List<String> names = collectElementNames(attr, "items[1]/item");
		assertTrue(names.contains("sku"), "After 'items[1]/item/' should propose Item children 'sku'");
		assertTrue(names.contains("qty"), "After 'items[1]/item/' should propose Item children 'qty'");
	}

	@Test
	public void testPredicateWithSlashInsideIsNotSplitEarly() {
		// A predicate containing "/" must not be split on that slash
		// "items[x/y]/item" should navigate into Item, not break on the predicate slash
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"1\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"Item\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"name\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "items[x/y]/item");
		assertTrue(names.contains("name"), "Predicate-internal '/' must not cause early split; 'name' should be proposed");
	}

	// -------------------------------------------------------------------------
	// Context resolution by attribute kind (xs:assert, xs:selector, xs:field)
	// -------------------------------------------------------------------------

	@Test
	public void testSelectorContextResolvesFromElementType() {
		// xs:selector/@xpath should resolve from the containing element's type
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Order\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"items\" type=\"Items\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"Item\"/>" +
			"    </xs:sequence>" +
			"    <xs:key name=\"itemKey\">" +
			"      <xs:selector xpath=\"|\"/>" +
			"      <xs:field xpath=\"@id\"/>" +
			"    </xs:key>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence><xs:element name=\"name\" type=\"xs:string\"/></xs:sequence>" +
			"    <xs:attribute name=\"id\" type=\"xs:string\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "selector", "xpath");
		assertNotNull(attr, "selector/@xpath should be found");
		// Selector should resolve from Items type, so "item" should be proposed
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("item"), "Selector in Items should offer 'item' element");
	}

	@Test
	public void testFieldContextResolvesFromSelectorResult() {
		// xs:field/@xpath should resolve from the selector's result type
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Items\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"Item\"/>" +
			"    </xs:sequence>" +
			"    <xs:key name=\"itemKey\">" +
			"      <xs:selector xpath=\"item\"/>" +
			"      <xs:field xpath=\"|\"/>" +
			"    </xs:key>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence><xs:element name=\"name\" type=\"xs:string\"/></xs:sequence>" +
			"    <xs:attribute name=\"id\" type=\"xs:string\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "field", "xpath");
		assertNotNull(attr, "field/@xpath should be found");
		// Field xpath should resolve from Item type (result of selector xpath=\"item\"),
		// so both 'name' element and @id attribute should be proposed
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("name"), "Field in Item should offer 'name' element");
		List<String> attrs = collectAttributeNames(attr, "");
		assertTrue(attrs.contains("id"), "Field in Item should offer @id attribute");
	}

	// -------------------------------------------------------------------------
	// Element and attribute reference resolution (xs:element ref=, xs:attribute ref=)
	// -------------------------------------------------------------------------

	@Test
	public void testElementRefResolution() {
		// xs:element ref="item" should resolve to the global item declaration
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:element name=\"item\" type=\"Item\"/>" +
			"  <xs:complexType name=\"Container\">" +
			"    <xs:sequence>" +
			"      <xs:element ref=\"item\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence><xs:element name=\"name\" type=\"xs:string\"/></xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// Completion after "item/" should offer Item's children (name), not Container's
		List<String> names = collectElementNames(attr, "item");
		assertTrue(names.contains("name"), "Element ref resolution should navigate to Item type");
	}

	@Test
	public void testAttributeRefResolution() {
		// xs:attribute ref="id" should resolve to the global id attribute declaration
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:attribute name=\"id\" type=\"xs:string\"/>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence><xs:element name=\"name\" type=\"xs:string\"/></xs:sequence>" +
			"    <xs:attribute ref=\"id\"/>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// Attribute completion should include the resolved @id attribute
		List<String> attrs = collectAttributeNames(attr, "");
		assertTrue(attrs.contains("id"), "Attribute ref resolution should offer resolved @id");
	}

	@Test
	public void testGroupRefResolution() {
		// xs:group ref="itemGroup" should resolve to the global itemGroup declaration
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:group name=\"itemGroup\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"name\" type=\"xs:string\"/>" +
			"      <xs:element name=\"qty\" type=\"xs:integer\"/>" +
			"    </xs:sequence>" +
			"  </xs:group>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence>" +
			"      <xs:group ref=\"itemGroup\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// Element completion should include both name and qty from the referenced group
		List<String> names = collectElementNames(attr, "");
		assertTrue(names.contains("name"), "Group ref resolution should offer group's name element");
		assertTrue(names.contains("qty"), "Group ref resolution should offer group's qty element");
	}

	@Test
	public void testAttributeGroupRefResolution() {
		// xs:attributeGroup ref="idGroup" should resolve to the global idGroup declaration
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:attributeGroup name=\"idGroup\">" +
			"    <xs:attribute name=\"id\" type=\"xs:string\"/>" +
			"    <xs:attribute name=\"version\" type=\"xs:string\"/>" +
			"  </xs:attributeGroup>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence><xs:element name=\"name\" type=\"xs:string\"/></xs:sequence>" +
			"    <xs:attributeGroup ref=\"idGroup\"/>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		// Attribute completion should include both id and version from the referenced attributeGroup
		List<String> attrs = collectAttributeNames(attr, "");
		assertTrue(attrs.contains("id"), "AttributeGroup ref resolution should offer group's id attribute");
		assertTrue(attrs.contains("version"), "AttributeGroup ref resolution should offer group's version attribute");
	}

	// -------------------------------------------------------------------------
	// Descendant axis (//) completion tests
	// -------------------------------------------------------------------------

	@Test
	public void testDoubleSlashAtStartCollectsAllElements() {
		// "//|" at the start should collect all elements from the entire schema
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:element name=\"root\" type=\"Root\"/>" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"section\" type=\"Section\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Section\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"title\" type=\"xs:string\"/>" +
			"      <xs:element name=\"paragraph\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "//");
		assertTrue(names.contains("section"), "// should collect 'section' from Root");
		assertTrue(names.contains("title"), "// should collect 'title' from Section");
		assertTrue(names.contains("paragraph"), "// should collect 'paragraph' from Section");
	}

	@Test
	public void testDoubleSlashAfterStepCollectsDescendants() {
		// "section//|" should collect all descendants of section
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"section\" type=\"Section\"/>" +
			"      <xs:element name=\"other\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Section\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"title\" type=\"xs:string\"/>" +
			"      <xs:element name=\"content\" type=\"Content\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Content\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"paragraph\" type=\"xs:string\"/>" +
			"      <xs:element name=\"image\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "section//");
		assertTrue(names.contains("title"), "section// should collect 'title' from Section");
		assertTrue(names.contains("content"), "section// should collect 'content' from Section");
		assertTrue(names.contains("paragraph"), "section// should collect 'paragraph' from nested Content");
		assertTrue(names.contains("image"), "section// should collect 'image' from nested Content");
		assertFalse(names.contains("other"), "section// should NOT collect siblings like 'other'");
	}

	@Test
	public void testDescendantAxisExplicit() {
		// "descendant::|" should work like "//"
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"item\" type=\"Item\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Item\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"name\" type=\"xs:string\"/>" +
			"      <xs:element name=\"value\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "descendant::");
		assertTrue(names.contains("item"), "descendant:: should collect 'item'");
		assertTrue(names.contains("name"), "descendant:: should collect 'name' from Item");
		assertTrue(names.contains("value"), "descendant:: should collect 'value' from Item");
	}

	@Test
	public void testDescendantOrSelfAxisExplicit() {
		// "descendant-or-self::|" should work like "//"
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"data\" type=\"Data\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Data\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"field\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "descendant-or-self::");
		assertTrue(names.contains("data"), "descendant-or-self:: should collect 'data'");
		assertTrue(names.contains("field"), "descendant-or-self:: should collect 'field' from Data");
	}

	@Test
	public void testDoubleSlashWithDeepNesting() {
		// Test // with deeply nested structure
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"level1\" type=\"Level1\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Level1\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"level2\" type=\"Level2\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Level2\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"level3\" type=\"Level3\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Level3\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"deepField\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "//");
		assertTrue(names.contains("level1"), "// should collect 'level1'");
		assertTrue(names.contains("level2"), "// should collect 'level2'");
		assertTrue(names.contains("level3"), "// should collect 'level3'");
		assertTrue(names.contains("deepField"), "// should collect deeply nested 'deepField'");
	}

	@Test
	public void testDoubleSlashAfterMultipleSteps() {
		// "section/content//|" should collect all descendants of content
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"section\" type=\"Section\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Section\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"content\" type=\"Content\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Content\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"text\" type=\"Text\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Text\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"span\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "section/content//");
		assertTrue(names.contains("text"), "section/content// should collect 'text'");
		assertTrue(names.contains("span"), "section/content// should collect nested 'span'");
	}

	@Test
	public void testDoubleSlashWithRecursiveTypes() {
		// Test // with recursive type definitions
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Node\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"value\" type=\"xs:string\"/>" +
			"      <xs:element name=\"child\" type=\"Node\" minOccurs=\"0\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "//");
		assertTrue(names.contains("value"), "// should collect 'value'");
		assertTrue(names.contains("child"), "// should collect recursive 'child'");
	}

	@Test
	public void testDoubleSlashWithChoice() {
		// Test // with xs:choice compositor
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:choice>" +
			"      <xs:element name=\"optionA\" type=\"OptionA\"/>" +
			"      <xs:element name=\"optionB\" type=\"OptionB\"/>" +
			"    </xs:choice>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"OptionA\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"fieldA\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"OptionB\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"fieldB\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "//");
		assertTrue(names.contains("optionA"), "// should collect 'optionA' from choice");
		assertTrue(names.contains("optionB"), "// should collect 'optionB' from choice");
		assertTrue(names.contains("fieldA"), "// should collect 'fieldA' from OptionA");
		assertTrue(names.contains("fieldB"), "// should collect 'fieldB' from OptionB");
	}

	@Test
	public void testDoubleSlashWithElementRefs() {
		// Test // with element references
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:element name=\"sharedElement\" type=\"Shared\"/>" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element ref=\"sharedElement\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Shared\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"data\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "//");
		assertTrue(names.contains("sharedElement"), "// should collect referenced 'sharedElement'");
		assertTrue(names.contains("data"), "// should collect 'data' from referenced element's type");
	}

	@Test
	public void testDoubleSlashWithGroups() {
		// Test // with xs:group references
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:group name=\"commonFields\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"id\" type=\"xs:string\"/>" +
			"      <xs:element name=\"name\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:group>" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:group ref=\"commonFields\"/>" +
			"      <xs:element name=\"extra\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "//");
		assertTrue(names.contains("id"), "// should collect 'id' from group");
		assertTrue(names.contains("name"), "// should collect 'name' from group");
		assertTrue(names.contains("extra"), "// should collect 'extra'");
	}

	@Test
	public void testDescendantAxisAfterStep() {
		// "section/descendant::|" should collect all descendants of section
		DOMDocument doc = parse(
			"<xs:schema " + NS + ">" +
			"  <xs:complexType name=\"Root\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"section\" type=\"Section\"/>" +
			"    </xs:sequence>" +
			"    <xs:assert test=\"|\"/>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Section\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"title\" type=\"xs:string\"/>" +
			"      <xs:element name=\"body\" type=\"Body\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"  <xs:complexType name=\"Body\">" +
			"    <xs:sequence>" +
			"      <xs:element name=\"paragraph\" type=\"xs:string\"/>" +
			"    </xs:sequence>" +
			"  </xs:complexType>" +
			"</xs:schema>");
		DOMAttr attr = findAttr(doc, "assert", "test");
		assertNotNull(attr);
		List<String> names = collectElementNames(attr, "section/descendant::");
		assertTrue(names.contains("title"), "section/descendant:: should collect 'title'");
		assertTrue(names.contains("body"), "section/descendant:: should collect 'body'");
		assertTrue(names.contains("paragraph"), "section/descendant:: should collect nested 'paragraph'");
	}

	// --- Helpers ---

	private List<String> collectElementNames(DOMAttr attr) {
		return collectElementNames(attr, "");
	}

	private List<String> collectElementNames(DOMAttr attr, String xpathPrefix) {
		List<String> result = new ArrayList<>();
		provider.collectElementNames(attr, xpathPrefix, result::add);
		return result;
	}

	private List<String> collectAttributeNames(DOMAttr attr) {
		return collectAttributeNames(attr, "");
	}

	private List<String> collectAttributeNames(DOMAttr attr, String xpathPrefix) {
		List<String> result = new ArrayList<>();
		provider.collectAttributeNames(attr, xpathPrefix, result::add);
		return result;
	}

	private static DOMDocument parse(String xml) {
		return DOMParser.getInstance().parse(xml, "test.xsd", null);
	}

	private static DOMAttr findAttr(DOMDocument doc, String elementLocalName, String attrLocalName) {
		return findAttrInNode(doc, elementLocalName, attrLocalName);
	}

	private static DOMAttr findAttrInNode(org.eclipse.lemminx.dom.DOMNode node, String elementLocalName, String attrLocalName) {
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
			for (org.eclipse.lemminx.dom.DOMNode child : node.getChildren()) {
				DOMAttr found = findAttrInNode(child, elementLocalName, attrLocalName);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}
}
