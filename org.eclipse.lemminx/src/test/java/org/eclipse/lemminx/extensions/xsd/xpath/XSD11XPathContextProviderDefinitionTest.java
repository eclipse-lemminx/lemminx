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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.dom.DOMRange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link XSD11XPathContextProvider#findDefinition}.
 *
 * <p>Schema used in all tests:
 * <pre>
 * Order  — element: items (type Items), total
 *        — attribute: status
 * Items  — element: item
 *        — attribute: count
 * </pre>
 */
public class XSD11XPathContextProviderDefinitionTest {

	private static final String XS_NS = "http://www.w3.org/2001/XMLSchema";

	private static final String SCHEMA =
		"<xs:schema xmlns:xs=\"" + XS_NS + "\">" +
		"  <xs:complexType name=\"Order\">" +
		"    <xs:sequence>" +
		"      <xs:element name=\"items\" type=\"Items\"/>" +
		"      <xs:element name=\"total\" type=\"xs:decimal\"/>" +
		"    </xs:sequence>" +
		"    <xs:attribute name=\"status\" type=\"xs:string\"/>" +
		"    <xs:assert test=\"|\"/>" +
		"  </xs:complexType>" +
		"  <xs:complexType name=\"Items\">" +
		"    <xs:sequence>" +
		"      <xs:element name=\"item\" type=\"xs:string\"/>" +
		"    </xs:sequence>" +
		"    <xs:attribute name=\"count\" type=\"xs:integer\"/>" +
		"  </xs:complexType>" +
		"</xs:schema>";

	private XSD11XPathContextProvider provider;
	private DOMDocument doc;
	private DOMAttr assertTestAttr;

	@BeforeEach
	public void setUp() {
		provider = new XSD11XPathContextProvider();
		doc = DOMParser.getInstance().parse(SCHEMA, "test.xsd", null);
		assertTestAttr = findAttr(doc, "assert", "test");
		assertNotNull(assertTestAttr, "Test setup: xs:assert/@test must be found");
	}

	// --- element names ---

	@Test
	public void testFindDefinitionForRootElement() {
		List<DOMRange> results = findDefinition("", "items", false);
		assertEquals(1, results.size(), "Expected one definition for 'items'");
		assertEquals("items", nameFrom(results.get(0)), "Target must be xs:element name=\"items\" in Order");
	}

	@Test
	public void testFindDefinitionForSecondRootElement() {
		List<DOMRange> results = findDefinition("", "total", false);
		assertEquals(1, results.size());
		assertEquals("total", nameFrom(results.get(0)));
	}

	@Test
	public void testFindDefinitionForNestedElement() {
		// items/item — after following 'items' into Items type, finds 'item'
		List<DOMRange> results = findDefinition("items", "item", false);
		assertEquals(1, results.size(), "Expected one definition for 'item' under Items type");
		assertEquals("item", nameFrom(results.get(0)));
	}

	@Test
	public void testFindDefinitionForUnknownElement() {
		List<DOMRange> results = findDefinition("", "unknown", false);
		assertTrue(results.isEmpty(), "Unknown element must yield no definitions");
	}

	@Test
	public void testFindDefinitionForUnknownNestedElement() {
		List<DOMRange> results = findDefinition("items", "ghost", false);
		assertTrue(results.isEmpty());
	}

	// --- attribute names ---

	@Test
	public void testFindDefinitionForRootAttribute() {
		// @status on Order type
		List<DOMRange> results = findDefinition("", "status", true);
		assertEquals(1, results.size(), "Expected one definition for attribute 'status' on Order");
		assertEquals("status", nameFrom(results.get(0)));
	}

	@Test
	public void testFindDefinitionForAttributeAfterPath() {
		// items/@count — attribute on Items type
		List<DOMRange> results = findDefinition("items", "count", true);
		assertEquals(1, results.size(), "Expected one definition for attribute 'count' under Items");
		assertEquals("count", nameFrom(results.get(0)));
	}

	@Test
	public void testFindDefinitionForUnknownAttribute() {
		List<DOMRange> results = findDefinition("", "unknown", true);
		assertTrue(results.isEmpty(), "Unknown attribute must yield no definitions");
	}

	@Test
	public void testFindDefinitionForAttributeOnWrongType() {
		// 'count' is on Items, not on Order's root context
		List<DOMRange> results = findDefinition("", "count", true);
		assertTrue(results.isEmpty(), "'count' is not a direct attribute of Order");
	}

	// --- Helpers ---

	private List<DOMRange> findDefinition(String xpathPrefix, String stepName, boolean isAttribute) {
		List<DOMRange> results = new ArrayList<>();
		provider.findDefinition(assertTestAttr, xpathPrefix, stepName, isAttribute, results::add);
		return results;
	}

	/** Strips the surrounding quotes from a {@code @name} attribute value range. */
	private String nameFrom(DOMRange range) {
		String text = doc.getText();
		// value range includes the surrounding quotes: "items" → strip them
		String raw = text.substring(range.getStart(), range.getEnd());
		if (raw.length() >= 2 && raw.charAt(0) == '"') {
			return raw.substring(1, raw.length() - 1);
		}
		return raw;
	}

	private static DOMAttr findAttr(DOMDocument document, String elementLocalName, String attrLocalName) {
		return findAttrInNode(document, elementLocalName, attrLocalName);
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
