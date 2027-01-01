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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link XPathContextManager}.
 */
public class XPathContextManagerTest {

	private XPathContextManager manager;

	@BeforeEach
	public void setUp() {
		manager = new XPathContextManager();
	}

	// --- getProvider ---

	@Test
	public void testGetProviderNullAttr() {
		assertNull(manager.getProvider(null));
	}

	@Test
	public void testGetProviderReturnsNullWhenNoProviders() {
		DOMAttr attr = parseAttr("<xs:assert xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" test=\"true()\"/>", "test");
		assertNull(manager.getProvider(attr));
	}

	@Test
	public void testGetProviderReturnsFirstMatch() {
		IXPathContextProvider stub = stubProvider(true);
		manager.registerProvider(stub);
		DOMAttr attr = parseAttr("<xs:assert xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" test=\"true()\"/>", "test");
		assertSame(stub, manager.getProvider(attr));
	}

	@Test
	public void testGetProviderSkipsNonMatchingProvider() {
		IXPathContextProvider noMatch = stubProvider(false);
		IXPathContextProvider match = stubProvider(true);
		manager.registerProvider(noMatch);
		manager.registerProvider(match);
		DOMAttr attr = parseAttr("<xs:assert xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" test=\"true()\"/>", "test");
		assertSame(match, manager.getProvider(attr));
	}

	// --- getXPathExpression ---

	@Test
	public void testGetXPathExpressionNullAttr() {
		assertNull(manager.getXPathExpression(null));
	}

	@Test
	public void testGetXPathExpressionParsesExpression() {
		DOMAttr attr = parseAttr(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType><xs:assert test=\"count(ligne)\"/></xs:complexType>" +
			"</xs:schema>", "test");
		assertNotNull(attr);
		XPathExpression doc = manager.getXPathExpression(attr);
		assertNotNull(doc);
	}

	@Test
	public void testGetXPathExpressionCachedOnAttr() {
		DOMAttr attr = parseAttr(
			"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">" +
			"  <xs:complexType><xs:assert test=\"count(ligne)\"/></xs:complexType>" +
			"</xs:schema>", "test");
		assertNotNull(attr);
		XPathExpression first = manager.getXPathExpression(attr);
		XPathExpression second = manager.getXPathExpression(attr);
		assertSame(first, second, "getXPathExpression must return cached instance on second call");
	}

	// --- collectElementNames ---

	@Test
	public void testCollectElementNamesNoOpWithNoProvider() {
		DOMAttr attr = parseAttr("<xs:assert xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" test=\"true()\"/>", "test");
		List<String> names = new ArrayList<>();
		manager.collectElementNames(attr, "", names::add);
		assertTrue(names.isEmpty());
	}

	@Test
	public void testCollectElementNamesCallsProvider() {
		manager.registerProvider(new IXPathContextProvider() {
			@Override public boolean canProvide(DOMAttr a) { return true; }
			@Override public XPathVersion getXPathVersion(DOMAttr a) { return XPathVersion.XPath_2_0; }
			@Override public void collectElementNames(DOMAttr a, String p, Consumer<String> c) { c.accept("rue"); c.accept("ville"); }
			@Override public void collectAttributeNames(DOMAttr a, String p, Consumer<String> c) {}
		});
		DOMAttr attr = parseAttr("<xs:assert xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" test=\"true()\"/>", "test");
		List<String> names = new ArrayList<>();
		manager.collectElementNames(attr, "", names::add);
		assertEquals(List.of("rue", "ville"), names);
	}

	// --- collectAttributeNames ---

	@Test
	public void testCollectAttributeNamesNoOpWithNoProvider() {
		DOMAttr attr = parseAttr("<xs:assert xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" test=\"true()\"/>", "test");
		List<String> names = new ArrayList<>();
		manager.collectAttributeNames(attr, "", names::add);
		assertTrue(names.isEmpty());
	}

	@Test
	public void testCollectAttributeNamesCallsProvider() {
		manager.registerProvider(new IXPathContextProvider() {
			@Override public boolean canProvide(DOMAttr a) { return true; }
			@Override public XPathVersion getXPathVersion(DOMAttr a) { return XPathVersion.XPath_2_0; }
			@Override public void collectElementNames(DOMAttr a, String p, Consumer<String> c) {}
			@Override public void collectAttributeNames(DOMAttr a, String p, Consumer<String> c) { c.accept("statut"); }
		});
		DOMAttr attr = parseAttr("<xs:assert xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" test=\"true()\"/>", "test");
		List<String> names = new ArrayList<>();
		manager.collectAttributeNames(attr, "", names::add);
		assertEquals(List.of("statut"), names);
	}

	// --- Helpers ---

	private static IXPathContextProvider stubProvider(boolean canProvide) {
		return new IXPathContextProvider() {
			@Override public boolean canProvide(DOMAttr a) { return canProvide; }
			@Override public XPathVersion getXPathVersion(DOMAttr a) { return XPathVersion.XPath_3_0; }
			@Override public void collectElementNames(DOMAttr a, String p, Consumer<String> c) {}
			@Override public void collectAttributeNames(DOMAttr a, String p, Consumer<String> c) {}
		};
	}

	private static DOMAttr parseAttr(String xml, String attrName) {
		DOMDocument doc = DOMParser.getInstance().parse(xml, "test.xml", null);
		return findAttrInNode(doc, attrName);
	}

	private static DOMAttr findAttrInNode(org.eclipse.lemminx.dom.DOMNode node, String attrName) {
		if (node.isElement()) {
			DOMAttr attr = node.getAttributeNode(attrName);
			if (attr != null) {
				return attr;
			}
		}
		if (node.getChildren() != null) {
			for (org.eclipse.lemminx.dom.DOMNode child : node.getChildren()) {
				DOMAttr found = findAttrInNode(child, attrName);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}
}
