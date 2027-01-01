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

import org.eclipse.lemminx.XMLAssert;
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

	/**
	 * Shared XPath language service pre-wired with both XSD and XSLT providers.
	 * The appropriate provider is selected automatically based on the document URI.
	 */
	public static final XPathLanguageService SERVICE;

	static {
		XPathContextManager manager = new XPathContextManager();
		manager.registerProvider(new XSD11XPathContextProvider());
		manager.registerProvider(new XSLTXPathContextProvider());
		SERVICE = new XPathLanguageService(manager);
	}

	// -------------------------------------------------------------------------
	// Hover assertions
	// -------------------------------------------------------------------------

	public static void assertHover(String xml, String expectedContent)
			throws BadLocationException {
		assertHover(xml, SERVICE, XSD_URI, expectedContent, null);
	}

	public static void assertHover(String xml, String expectedContent, Range expectedRange)
			throws BadLocationException {
		assertHover(xml, SERVICE, XSD_URI, expectedContent, expectedRange);
	}

	public static void assertNoHover(String xml) throws BadLocationException {
		assertHover(xml, SERVICE, XSD_URI, null, null);
	}
	
	public static void assertHoverXSLT(String xml, java.util.function.Consumer<String> contentValidator) 
			throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);

		DOMDocument doc = DOMParser.getInstance().parse(xml, XSLT_URI, null);
		DOMAttr attr = findAttrAt(doc, offset);
		assertNotNull(attr, "No XPath attribute found at offset " + offset);

		SharedSettings settings = new SharedSettings();
		HoverCapabilities caps = new HoverCapabilities(Arrays.asList(MarkupKind.MARKDOWN), false);
		settings.getHoverSettings().setCapabilities(caps);

		Hover hover = SERVICE.doHover(attr, offset, settings);
		assertNotNull(hover, "Expected hover content but got null");
		assertNotNull(hover.getContents(), "Expected hover contents but got null");
		
		String content = hover.getContents().getRight().getValue();
		contentValidator.accept(content);
	}
	
	public static void assertNoHoverXSLT(String xml) throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);

		DOMDocument doc = DOMParser.getInstance().parse(xml, XSLT_URI, null);
		DOMAttr attr = findAttrAt(doc, offset);
		assertNotNull(attr, "No XPath attribute found at offset " + offset);

		SharedSettings settings = new SharedSettings();
		HoverCapabilities caps = new HoverCapabilities(Arrays.asList(MarkupKind.MARKDOWN), false);
		settings.getHoverSettings().setCapabilities(caps);

		Hover hover = SERVICE.doHover(attr, offset, settings);
		assertNull(hover, "Expected no hover but got: " + 
			(hover != null && hover.getContents() != null ? hover.getContents().getRight().getValue() : "null"));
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
		XMLAssert.assertHover(expectedContent, expectedRange, hover);		
	}

	// -------------------------------------------------------------------------
	// Document highlight assertions
	// -------------------------------------------------------------------------

	public static void assertHighlight(String xml, Range... expectedRanges)
			throws BadLocationException {
		assertHighlight(xml, SERVICE, XSD_URI, expectedRanges);
	}

	public static void assertHighlightXSLT(String xml, Range... expectedRanges)
			throws BadLocationException {
		assertHighlight(xml, SERVICE, XSLT_URI, expectedRanges);
	}

	public static void assertNoHighlight(String xml) throws BadLocationException {
		assertHighlight(xml, SERVICE, XSD_URI);
	}

	public static void assertHighlight(String xml, XPathLanguageService service, String fileUri,
			Range... expectedRanges) throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);

		DOMDocument doc = DOMParser.getInstance().parse(xml, fileUri, null);
		DOMNode node = doc.findNodeAt(offset);

		List<DocumentHighlight> highlights = service.findDocumentHighlights(node, offset);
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

	// -------------------------------------------------------------------------
	// Completion assertions
	// -------------------------------------------------------------------------

	/**
	 * Asserts that completion (without snippets) at {@code |} in an XSD document
	 * contains all expected items.
	 */
	public static List<CompletionItem> assertCompletion(String xml, CompletionItem... expectedItems)
			throws BadLocationException {
		return assertCompletion(xml, false, SERVICE, XSD_URI, expectedItems);
	}

	/**
	 * Asserts that completion (with snippets) at {@code |} in an XSD document
	 * contains all expected items.
	 */
	public static List<CompletionItem> assertCompletionWithSnippets(String xml, CompletionItem... expectedItems)
			throws BadLocationException {
		return assertCompletion(xml, true, SERVICE, XSD_URI, expectedItems);
	}

	/**
	 * Asserts that completion (without snippets) at {@code |} in an XSLT document
	 * contains all expected items. Returns the full list of completion items for
	 * additional verification (e.g., checking items that should NOT be present).
	 */
	public static List<CompletionItem> assertCompletionXSLT(String xml, CompletionItem... expectedItems)
			throws BadLocationException {
		int offset = xml.indexOf('|');
		xml = xml.substring(0, offset) + xml.substring(offset + 1);
		DOMDocument doc = DOMParser.getInstance().parse(xml, XSLT_URI, null);
		DOMAttr attr = findAttrAt(doc, offset);
		assertNotNull(attr, "No XPath attribute found at offset " + offset + " in: " + xml);

		List<CompletionItem> items = SERVICE.doCompletion(attr, offset, false);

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
		
		return items;
	}

	public static List<CompletionItem> assertCompletion(String xml, boolean snippets, XPathLanguageService service,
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
		
		return items;
		
	}

	// -------------------------------------------------------------------------
	// Definition assertions
	// -------------------------------------------------------------------------

	public static void assertDefinition(String xml, Range... expectedRanges)
			throws BadLocationException {
		assertDefinition(xml, SERVICE, XSD_URI, expectedRanges);
	}

	public static void assertNoDefinition(String xml) throws BadLocationException {
		assertDefinition(xml, SERVICE, XSD_URI);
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
	// Completion item verification helpers
	// -------------------------------------------------------------------------

	/**
	 * Verifies that a completion item with the given label exists in the list and has documentation
	 * containing the expected text. Similar to XMLAssert.assertCompletion but for documentation verification.
	 */
	public static void assertCompletionHasDocumentation(List<CompletionItem> items, String itemLabel, 
			String expectedDocContent) {
		items.stream()
			.filter(i -> itemLabel.equals(i.getLabel()))
			.findFirst()
			.ifPresentOrElse(
				item -> {
					assertNotNull(item.getDocumentation(), 
						itemLabel + " should have documentation");
					String docValue = item.getDocumentation().getRight().getValue();
					assertTrue(docValue.contains(expectedDocContent),
						itemLabel + " documentation should contain '" + expectedDocContent + "' but was: " + docValue);
				},
				() -> {
					String available = items.stream()
						.map(CompletionItem::getLabel)
						.collect(Collectors.joining(", "));
					throw new AssertionError("Item '" + itemLabel + "' not found. Available: " + available);
				}
			);
	}

	// -------------------------------------------------------------------------
	// Helpers
	// -------------------------------------------------------------------------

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
