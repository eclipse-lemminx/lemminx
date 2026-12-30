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
package org.eclipse.lemminx.extensions.xpath.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.extensions.xpath.commands.XPathUtils.XPathKind;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link XPathUtils}.
 */
public class XPathUtilsTest {

	private static final String XML = "<library>\r\n" + //
			"	<book id=\"hp\">Harry Potter</book>\r\n" + //
			"	<book id=\"matilda\">Mati|lda</book>\r\n" + //
			"</library>";

	@Test
	public void generic() {
		assertXPath(XML, XPathKind.GENERIC, "/library/book");
	}

	@Test
	public void index() {
		assertXPath(XML, XPathKind.INDEX, "/library/book[2]");
	}

	@Test
	public void values() {
		assertXPath(XML, XPathKind.VALUES, "/library/book[@id='matilda']");
	}

	@Test
	public void valuesWithoutAttribute() {
		String xml = "<library>\r\n" + //
				"	<book>Harry Potter</book>\r\n" + //
				"	<book>Mati|lda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.VALUES, "/library/book[2]");
	}

	@Test
	public void valuesWithQuote() {
		String xml = "<library>\r\n" + //
				"	<book author=\"O'Brien\">Mati|lda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.VALUES, "/library/book[@author=\"O'Brien\"]");
	}

	@Test
	public void valuesWithEntity() {
		String xml = "<library>\r\n" + //
				"	<book title=\"Tom &amp; Jerry\">Mati|lda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.VALUES, "/library/book[@title='Tom & Jerry']");
	}

	@Test
	public void valuesWithBothQuotes() {
		String xml = "<library>\r\n" + //
				"	<book title=\"It's &quot;good&quot;\" id=\"matilda\">Mati|lda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.VALUES, "/library/book[@id='matilda']");
	}

	@Test
	public void valuesWithLineBreak() {
		String xml = "<library>\r\n" + //
				"	<book title=\"Harry\r\nPotter\" id=\"harry\">Har|ry</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.VALUES, "/library/book[@id='harry']");
	}

	@Test
	public void genericWithPrefix() {
		String xml = "<lib:library xmlns:lib=\"http://example.com/library\">\r\n" + //
				"	<lib:book>Mati|lda</lib:book>\r\n" + //
				"</lib:library>";
		assertXPath(xml, XPathKind.GENERIC, "/lib:library/lib:book");
	}

	@Test
	public void noNamespace() {
		String xml = "<lib:library xmlns:lib=\"http://example.com/library\">\r\n" + //
				"	<lib:book>Mati|lda</lib:book>\r\n" + //
				"</lib:library>";
		assertXPath(xml, XPathKind.NO_NAMESPACE, "/*[local-name()='library']/*[local-name()='book']");
	}

	@Test
	public void genericWithDefaultNamespace() {
		String xml = "<library xmlns=\"http://example.com/library\">\r\n" + //
				"	<book>Mati|lda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.GENERIC, "/*[local-name()='library']/*[local-name()='book']");
	}

	@Test
	public void indexWithDefaultNamespace() {
		String xml = "<library xmlns=\"http://example.com/library\">\r\n" + //
				"	<book>Harry Potter</book>\r\n" + //
				"	<book>Mati|lda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.INDEX, "/*[local-name()='library']/*[local-name()='book'][2]");
	}

	@Test
	public void indexWithDefaultNamespaceAndPrefix() {
		String xml = "<library xmlns=\"http://example.com/library\">\r\n" + //
				"	<book>Harry Potter</book>\r\n" + //
				"	<p:book xmlns:p=\"http://example.com/other\">Cooking</p:book>\r\n" + //
				"	<book>Mati|lda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.INDEX, "/*[local-name()='library']/*[local-name()='book'][3]");
	}

	@Test
	public void indexIgnoresSiblingInDefaultNamespace() {
		String xml = "<library>\r\n" + //
				"	<book xmlns=\"http://example.com/other\">Cooking</book>\r\n" + //
				"	<book>Mati|lda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.INDEX, "/library/book");
	}

	@Test
	public void attribute() {
		String xml = "<library>\r\n" + //
				"	<book id=\"mati|lda\">Matilda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.GENERIC, "/library/book/@id");
	}

	@Test
	public void attributeNoNamespace() {
		String xml = "<library>\r\n" + //
				"	<book id=\"mati|lda\">Matilda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.NO_NAMESPACE,
				"/*[local-name()='library']/*[local-name()='book']/@*[local-name()='id']");
	}

	@Test
	public void valuesWithXmlns() {
		String xml = "<library xmlns:lib=\"http://example.com/library\" name=\"city\">\r\n" + //
				"	<bo|ok />\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.VALUES, "/library[@name='city']/book");
	}

	@Test
	public void noNamespaceXPath2() {
		String xml = "<lib:library xmlns:lib=\"http://example.com/library\">\r\n" + //
				"	<lib:book>Mati|lda</lib:book>\r\n" + //
				"</lib:library>";
		assertXPath(xml, XPathKind.NO_NAMESPACE_XPATH2, "/*:library/*:book");
	}

	@Test
	public void genericXPath3() {
		String xml = "<lib:library xmlns:lib=\"http://example.com/library\">\r\n" + //
				"	<lib:book>Mati|lda</lib:book>\r\n" + //
				"</lib:library>";
		assertXPath(xml, XPathKind.GENERIC_XPATH3,
				"/Q{http://example.com/library}library/Q{http://example.com/library}book");
	}

	@Test
	public void genericXPath3WithDefaultNamespace() {
		String xml = "<library xmlns=\"http://example.com/library\">\r\n" + //
				"	<book id=\"mati|lda\">Matilda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.GENERIC_XPATH3,
				"/Q{http://example.com/library}library/Q{http://example.com/library}book/@id");
	}

	@Test
	public void genericXPath3WithoutNamespace() {
		assertXPath(XML, XPathKind.GENERIC_XPATH3, "/library/book");
	}

	@Test
	public void genericXPath3WithAttributePrefix() {
		String xml = "<library xmlns:lib=\"http://example.com/library\">\r\n" + //
				"	<book lib:id=\"mati|lda\">Matilda</book>\r\n" + //
				"</library>";
		assertXPath(xml, XPathKind.GENERIC_XPATH3, "/library/book/@Q{http://example.com/library}id");
	}

	@Test
	public void genericXPath3WithEntity() {
		String xml = "<lib:libr|ary xmlns:lib=\"http://example.com?a=1&amp;b=2\" />";
		assertXPath(xml, XPathKind.GENERIC_XPATH3, "/Q{http://example.com?a=1&b=2}library");
	}

	private static void assertXPath(String xml, XPathKind kind, String expected) {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);
		DOMDocument document = DOMParser.getInstance().parse(xml, "test.xml", null);
		DOMNode node = document.findAttrAt(offset);
		if (node == null) {
			node = document.findNodeAt(offset);
		}
		assertEquals(expected, XPathUtils.getXPath(node, kind));
	}
}