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

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.lemminx.MockXMLLanguageServer;
import org.eclipse.lemminx.commons.TextDocument;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.TextDocumentIdentifier;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link GetXPathsCommand}.
 */
public class GetXPathsCommandTest {

	@Test
	public void rootElement() throws Exception {
		String xml = "<libr|ary>\r\n" + //
				"	<book>Matilda</book>\r\n" + //
				"</library>";
		assertXPaths(xml, //
				"/library", //
				"/library", //
				"/library", //
				"/*[local-name()='library']", //
				"/*:library", //
				"/library");
	}

	@Test
	public void childElement() throws Exception {
		String xml = "<library>\r\n" + //
				"	<book>Harry Potter</book>\r\n" + //
				"	<book id=\"matilda\">Mati|lda</book>\r\n" + //
				"</library>";
		assertXPaths(xml, //
				"/library/book", //
				"/library/book[2]", //
				"/library/book[@id='matilda']", //
				"/*[local-name()='library']/*[local-name()='book']", //
				"/*:library/*:book", //
				"/library/book");
	}

	@Test
	public void childElementWithoutIndex() throws Exception {
		String xml = "<library>\r\n" + //
				"	<na|me>City Library</name>\r\n" + //
				"	<book>Harry Potter</book>\r\n" + //
				"	<book>Matilda</book>\r\n" + //
				"</library>";
		assertXPaths(xml, //
				"/library/name", //
				"/library/name", //
				"/library/name", //
				"/*[local-name()='library']/*[local-name()='name']", //
				"/*:library/*:name", //
				"/library/name");
	}

	@Test
	public void attribute() throws Exception {
		String xml = "<library>\r\n" + //
				"	<book id=\"mati|lda\">Matilda</book>\r\n" + //
				"</library>";
		assertXPaths(xml, //
				"/library/book/@id", //
				"/library/book/@id", //
				"/library/book[@id='matilda']/@id", //
				"/*[local-name()='library']/*[local-name()='book']/@*[local-name()='id']", //
				"/*:library/*:book/@*:id", //
				"/library/book/@id");
	}

	@Test
	public void xmlnsAttribute() throws Exception {
		String xml = "<library xmlns:li|b=\"http://example.com/library\" />";
		assertXPaths(xml, //
				"/library", //
				"/library", //
				"/library", //
				"/*[local-name()='library']", //
				"/*:library", //
				"/library");
	}

	@Test
	public void attributeStartingWithXmlns() throws Exception {
		String xml = "<library xmlns|Hint=\"city\" />";
		assertXPaths(xml, //
				"/library/@xmlnsHint", //
				"/library/@xmlnsHint", //
				"/library[@xmlnsHint='city']/@xmlnsHint", //
				"/*[local-name()='library']/@*[local-name()='xmlnsHint']", //
				"/*:library/@*:xmlnsHint", //
				"/library/@xmlnsHint");
	}

	@Test
	public void prolog() throws Exception {
		String xml = "<?xml vers|ion=\"1.0\"?>\r\n" + //
				"<library />";
		assertXPaths(xml);
	}

	@Test
	public void kindsAndLabels() throws Exception {
		String xml = "<libr|ary />";
		List<XPathItem> items = executeCommand(xml);
		assertEquals(Arrays.asList("generic", "index", "values", "noNamespace", "noNamespaceXPath2", "genericXPath3"), //
				items.stream().map(XPathItem::getKind).collect(Collectors.toList()));
		assertEquals(Arrays.asList("incl. XMLNS", "by index", "by values", "excl. XMLNS", "excl. XMLNS (XPath 2.0+)",
				"incl. XMLNS (XPath 3.0+)"), //
				items.stream().map(XPathItem::getLabel).collect(Collectors.toList()));
	}

	private static void assertXPaths(String xml, String... expected) throws Exception {
		List<XPathItem> items = executeCommand(xml);
		assertEquals(Arrays.asList(expected), //
				items.stream().map(XPathItem::getXpath).collect(Collectors.toList()));
	}

	@SuppressWarnings("unchecked")
	private static List<XPathItem> executeCommand(String xml) throws Exception {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);
		Position position = new TextDocument(xml, "").positionAt(offset);

		MockXMLLanguageServer languageServer = new MockXMLLanguageServer();
		TextDocumentIdentifier xmlIdentifier = languageServer.didOpen("src/test/resources/test.xml", xml);
		return (List<XPathItem>) languageServer.executeCommand(GetXPathsCommand.COMMAND_ID, xmlIdentifier, position)
				.get();
	}
}