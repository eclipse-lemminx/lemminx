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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.extensions.xsd.xpath.XSD11XPathContextProvider;
import org.eclipse.lemminx.extensions.xsl.xpath.XSLTXPathContextProvider;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lemminx.xpath.services.XPathLanguageService;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.DocumentHighlight;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.HoverCapabilities;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.MarkupKind;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.TextEdit;
import org.eclipse.lsp4j.jsonrpc.messages.Either;
import org.w3c.dom.Node;

/**
 * Test utility for XPath language features, modeled after {@code RNCAssert}.
 *
 * <p>Uses {@link XPathLanguageService} directly with pre-registered providers,
 * bypassing the full LeMminX extension registry for fast, focused unit tests.</p>
 *
 * <p>XML strings passed to assertion methods use {@code |} as a cursor marker,
 * which is stripped before parsing.</p>
 */
public class XPathAssert {

	public static final String XSD_URI  = "test.xsd";
	public static final String XSLT_URI = "test.xsl";

	/** Service pre-wired with the XSD provider. */
	public static final XPathLanguageService XSD_SERVICE;

	/** Service pre-wired with the XSLT provider. */
	public static final XPathLanguageService XSLT_SERVICE;

	static {
		XPathContextManager xsdMgr = new XPathContextManager();
		xsdMgr.registerProvider(new XSD11XPathContextProvider());
		XSD_SERVICE = new XPathLanguageService(xsdMgr);

		XPathContextManager xsltMgr = new XPathContextManager();
		xsltMgr.registerProvider(new XSLTXPathContextProvider());
		XSLT_SERVICE = new XPathLanguageService(xsltMgr);
	}

	// -------------------------------------------------------------------------
	// Hover assertions
	// -------------------------------------------------------------------------

	public static void assertHover(String xml, String expectedContent)
			throws BadLocationException {
		assertHover(xml, XSD_SERVICE, XSD_URI, expectedContent, null);
	}

	public static void assertHover(String xml, String expectedContent, Range expectedRange)
			throws BadLocationException {
		assertHover(xml, XSD_SERVICE, XSD_URI, expectedContent, expectedRange);
	}

	public static void assertNoHover(String xml) throws BadLocationException {
		assertHover(xml, XSD_SERVICE, XSD_URI, null, null);
	}

	public static void assertHoverXSLT(String xml, String expectedContent)
			throws BadLocationException {
		assertHover(xml, XSLT_SERVICE, XSLT_URI, expectedContent, null);
	}

	public static void assertHover(String xml, XPathLanguageService service, String fileUri,
			String expectedContent, Range expectedRange) throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);

		DOMDocument doc = DOMParser.getInstance().parse(xml, fileUri, null);
		DOMAttr attr = findAttrAt(doc, offset);
		assertNotNull(attr, "No XPath attribute found at offset " + offset);

		SharedSettings settings = new SharedSettings();
		HoverCapabilities caps = new HoverCapabilities(Arrays.asList(MarkupKind.MARKDOWN), false);
		settings.getHoverSettings().setCapabilities(caps);

		Hover hover = service.doHover(attr, offset, settings);

		if (expectedContent == null) {
			assertNull(hover, () -> "Expected no hover but got: "
					+ (hover != null ? hover.getContents().getRight().getValue() : "null"));
		} else {
			assertNotNull(hover, "Expected hover content but got null");
			String actual = hover.getContents().getRight().getValue();
			assertTrue(actual.contains(expectedContent),
					() -> "Expected hover to contain:\n  " + expectedContent + "\nBut was:\n  " + actual);
			if (expectedRange != null) {
				assertEquals(expectedRange, hover.getRange(), "Hover range mismatch");
			}
		}
	}

	// -------------------------------------------------------------------------
	// Document highlight assertions
	// -------------------------------------------------------------------------

	public static void assertHighlight(String xml, Range... expectedRanges)
			throws BadLocationException {
		assertHighlight(xml, XSD_SERVICE, XSD_URI, expectedRanges);
	}

	public static void assertHighlightXSLT(String xml, Range... expectedRanges)
			throws BadLocationException {
		assertHighlight(xml, XSLT_SERVICE, XSLT_URI, expectedRanges);
	}

	public static void assertNoHighlight(String xml) throws BadLocationException {
		assertHighlight(xml, XSD_SERVICE, XSD_URI);
	}

	public static void assertHighlight(String xml, XPathLanguageService service, String fileUri,
			Range... expectedRanges) throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);

		DOMDocument doc = DOMParser.getInstance().parse(xml, fileUri, null);
		DOMNode node = doc.findNodeAt(offset);

		List<DocumentHighlight> highlights = computeHighlights(node, offset, doc, service);

		if (expectedRanges == null || expectedRanges.length == 0) {
			assertTrue(highlights.isEmpty(),
					() -> "Expected no highlights but got: " + highlights);
			return;
		}

		List<Range> actualRanges = highlights.stream()
				.map(DocumentHighlight::getRange)
				.collect(Collectors.toList());

		assertEquals(expectedRanges.length, actualRanges.size(),
				() -> "Expected " + expectedRanges.length + " highlight(s) but got "
						+ actualRanges.size() + ": " + actualRanges);

		for (Range expected : expectedRanges) {
			assertTrue(actualRanges.contains(expected),
					() -> "Expected highlight range " + expected + " not found in " + actualRanges);
		}
	}

	private static List<DocumentHighlight> computeHighlights(DOMNode node, int offset,
			DOMDocument doc, XPathLanguageService service) {
		if (node == null || doc == null) {
			return Collections.emptyList();
		}
		String xsdDeclName = extractXSDDeclName(node);
		if (xsdDeclName != null) {
			return service.findXPathUsages(xsdDeclName, doc);
		}
		DOMAttr attr = findAttrAt(doc, offset);
		if (attr == null) {
			return Collections.emptyList();
		}
		return service.doHighlight(attr, offset, doc);
	}

	// -------------------------------------------------------------------------
	// Completion assertions
	// -------------------------------------------------------------------------

	/**
	 * Asserts that completion (without snippets) at {@code |} in an XSD document
	 * contains all expected items.
	 */
	public static void assertCompletion(String xml, CompletionItem... expectedItems)
			throws BadLocationException {
		assertCompletion(xml, false, XSD_SERVICE, XSD_URI, expectedItems);
	}

	/**
	 * Asserts that completion (with snippets) at {@code |} in an XSD document
	 * contains all expected items.
	 */
	public static void assertCompletionWithSnippets(String xml, CompletionItem... expectedItems)
			throws BadLocationException {
		assertCompletion(xml, true, XSD_SERVICE, XSD_URI, expectedItems);
	}

	public static void assertCompletionXSLT(String xml, CompletionItem... expectedItems)
			throws BadLocationException {
		assertCompletion(xml, false, XSLT_SERVICE, XSLT_URI, expectedItems);
	}

	public static void assertCompletion(String xml, boolean snippets, XPathLanguageService service,
			String fileUri, CompletionItem... expectedItems) throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);
		DOMDocument doc = DOMParser.getInstance().parse(xml, fileUri, null);
		DOMAttr attr = findAttrAt(doc, offset);
		assertNotNull(attr, "No XPath attribute found at offset " + offset + " in: " + xml);

		List<CompletionItem> items = service.doCompletion(attr, offset, snippets);

		for (CompletionItem expected : expectedItems) {
			String expectedLabel = expected.getLabel();
			String expectedInsert = expected.getTextEdit() != null
					? expected.getTextEdit().getLeft().getNewText() : null;
			java.util.Optional<CompletionItem> found = items.stream()
					.filter(i -> expectedLabel.equals(i.getLabel()))
					.findFirst();
			assertTrue(found.isPresent(),
					() -> "Expected completion item '" + expectedLabel + "' not found. Got: "
							+ items.stream().map(CompletionItem::getLabel)
									.collect(Collectors.joining(", ")));
			if (expectedInsert != null) {
				String actualInsert = found.get().getTextEdit() != null
						? found.get().getTextEdit().getLeft().getNewText() : null;
				assertEquals(expectedInsert, actualInsert,
						"Insert text mismatch for '" + expectedLabel + "'");
			}
		}
	}

	/** Returns the full completion list (no snippets) for the given XSD xml with cursor at |. */
	public static List<CompletionItem> getCompletions(String xml) throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);
		DOMDocument doc = DOMParser.getInstance().parse(xml, XSD_URI, null);
		DOMAttr attr = findAttrAt(doc, offset);
		if (attr == null) {
			return Collections.emptyList();
		}
		return XSD_SERVICE.doCompletion(attr, offset, false);
	}

	// -------------------------------------------------------------------------
	// Definition assertions
	// -------------------------------------------------------------------------

	public static void assertDefinition(String xml, Range... expectedRanges)
			throws BadLocationException {
		assertDefinition(xml, XSD_SERVICE, XSD_URI, expectedRanges);
	}

	public static void assertNoDefinition(String xml) throws BadLocationException {
		assertDefinition(xml, XSD_SERVICE, XSD_URI);
	}

	public static void assertDefinition(String xml, XPathLanguageService service, String fileUri,
			Range... expectedRanges) throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);
		DOMDocument doc = DOMParser.getInstance().parse(xml, fileUri, null);
		DOMAttr attr = findAttrAt(doc, offset);
		assertNotNull(attr, "No XPath attribute found at offset " + offset);

		List<LocationLink> links = service.findDefinition(attr, offset, doc);

		if (expectedRanges == null || expectedRanges.length == 0) {
			assertTrue(links.isEmpty(),
					() -> "Expected no definition but got: " + links);
			return;
		}
		assertEquals(expectedRanges.length, links.size(),
				() -> "Expected " + expectedRanges.length + " definition(s) but got "
						+ links.size() + ": " + links);
		for (int i = 0; i < expectedRanges.length; i++) {
			assertEquals(expectedRanges[i], links.get(i).getTargetSelectionRange(),
					"Definition range mismatch at index " + i);
		}
	}

	// -------------------------------------------------------------------------
	// Factories
	// -------------------------------------------------------------------------

	/** Creates a {@link CompletionItem} with the given label and insert text for assertions. */
	public static CompletionItem c(String label, String insertText) {
		CompletionItem item = new CompletionItem(label);
		TextEdit edit = new TextEdit(new Range(new Position(0, 0), new Position(0, 0)), insertText);
		item.setTextEdit(Either.forLeft(edit));
		return item;
	}

	/** Convenience factory for {@link Range}. */
	public static Range r(int startLine, int startChar, int endLine, int endChar) {
		return new Range(new Position(startLine, startChar), new Position(endLine, endChar));
	}

	// -------------------------------------------------------------------------
	// Helpers
	// -------------------------------------------------------------------------

	private static final String XSD_NS = "http://www.w3.org/2001/XMLSchema";

	private static String extractXSDDeclName(DOMNode node) {
		DOMAttr nameAttr = null;
		if (node.isAttribute() && "name".equals(((DOMAttr) node).getLocalName())) {
			nameAttr = (DOMAttr) node;
		} else if (node.isElement()) {
			nameAttr = ((DOMElement) node).getAttributeNode("name");
		}
		if (nameAttr == null) {
			return null;
		}
		DOMNode parent = nameAttr.getOwnerElement();
		if (parent == null || !parent.isElement()) {
			return null;
		}
		DOMElement elem = (DOMElement) parent;
		String localName = elem.getLocalName();
		if (!"element".equals(localName) && !"attribute".equals(localName)) {
			return null;
		}
		if (!XSD_NS.equals(elem.getNamespaceURI())) {
			return null;
		}
		return nameAttr.getValue();
	}

	public static DOMAttr findAttrAt(DOMDocument doc, int offset) {
		DOMNode node = doc.findNodeAt(offset);
		if (node == null) {
			return null;
		}
		switch (node.getNodeType()) {
			case Node.ATTRIBUTE_NODE:
				return (DOMAttr) node;
			case Node.ELEMENT_NODE:
				return node.findAttrAt(offset);
			default:
				return null;
		}
	}
}
