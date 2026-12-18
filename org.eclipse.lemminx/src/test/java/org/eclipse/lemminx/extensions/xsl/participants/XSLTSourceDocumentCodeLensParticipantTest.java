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
package org.eclipse.lemminx.extensions.xsl.participants;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.extensions.index.WorkspaceIndex;
import org.eclipse.lemminx.extensions.xsl.settings.XSLTSettings;
import org.eclipse.lemminx.extensions.xsl.settings.XSLTSourceDocumentAssociation;
import org.eclipse.lemminx.extensions.xsl.xpath.XSLTXPathContextProvider;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.services.extensions.codelens.ICodeLensRequest;
import org.eclipse.lsp4j.CodeLens;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link XSLTSourceDocumentCodeLensParticipant}.
 */
public class XSLTSourceDocumentCodeLensParticipantTest {

	private static final String XSL_NS = "http://www.w3.org/1999/XSL/Transform";
	private static final String XSL_URI = "file:///workspace/order.xsl";
	private static final String XML_URI = "file:///workspace/order.xml";
	private static final CancelChecker NO_CANCEL = () -> {};

	// --- helpers ---

	private static DOMDocument parse(String content, String uri) {
		return DOMParser.getInstance().parse(content, uri, null);
	}

	private static String xsl20(String body) {
		return "<xsl:stylesheet version=\"2.0\" xmlns:xsl=\"" + XSL_NS + "\">" + body + "</xsl:stylesheet>";
	}

	private static ICodeLensRequest mockRequest(DOMDocument doc) {
		return new ICodeLensRequest() {
			@Override
			public DOMDocument getDocument() { return doc; }
			@Override
			public boolean isSupportedByClient(String kind) { return true; }
		};
	}

	private static List<CodeLens> doCodeLens(XSLTXPathContextProvider provider, DOMDocument doc) {
		XSLTSourceDocumentCodeLensParticipant participant = new XSLTSourceDocumentCodeLensParticipant(provider);
		List<CodeLens> lenses = new ArrayList<>();
		participant.doCodeLens(mockRequest(doc), lenses, NO_CANCEL);
		return lenses;
	}

	/** Provider with no source document configured. */
	private static XSLTXPathContextProvider providerWithNoSource() {
		return new XSLTXPathContextProvider(uri -> null, null);
	}

	/** Provider wired with order.xml association via settings. */
	private static XSLTXPathContextProvider providerWithOrderAssociation() {
		Map<String, DOMDocument> docs = new HashMap<>();
		docs.put(XML_URI, parse(
			"<order xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"" +
			"       xsi:noNamespaceSchemaLocation=\"order.xsd\"/>",
			XML_URI));
		IXMLDocumentProvider mockProvider = uri -> docs.get(uri);

		XSLTSourceDocumentAssociation assoc = new XSLTSourceDocumentAssociation();
		assoc.setPattern("**/order.xsl");
		assoc.setXml("order.xml");
		XSLTSettings settings = new XSLTSettings();
		settings.setSourceDocuments(new XSLTSourceDocumentAssociation[]{ assoc });

		XSLTXPathContextProvider p = new XSLTXPathContextProvider(mockProvider, null);
		p.setXsltSettings(settings);
		return p;
	}

	/**
	 * Provider where the source XML is auto-detected via workspace index
	 * (simulating a {@code <?xml-stylesheet href="order.xsl">} PI in order.xml).
	 */
	private static XSLTXPathContextProvider providerWithPiDetectedSource() {
		WorkspaceIndex mockIndex = new WorkspaceIndex() {
			@Override
			public List<String> findReferencingFiles(String name) {
				if ("order.xsl".equals(name)) {
					return List.of(XML_URI);
				}
				return Collections.emptyList();
			}
		};
		// The XML document must contain the <?xml-stylesheet?> PI so that
		// hasStylesheetReference() can validate the candidate.
		DOMDocument xmlWithPi = parse(
				"<?xml-stylesheet type=\"text/xsl\" href=\"order.xsl\"?><order/>",
				XML_URI);
		IXMLDocumentProvider docProvider = uri -> XML_URI.equals(uri) ? xmlWithPi : null;
		return new XSLTXPathContextProvider(docProvider, () -> mockIndex);
	}

	// --- tests ---

	@Test
	public void testShowsLensWhenNoSourceConfigured() {
		// XSLT file with no association → "Select source XML document..." lens appears
		DOMDocument xsl = parse(xsl20("<xsl:template match=\"/\"/>"), XSL_URI);
		List<CodeLens> lenses = doCodeLens(providerWithNoSource(), xsl);

		assertEquals(1, lenses.size(), "Expected one code lens when no source is configured");
		assertEquals(XSLTSourceDocumentCodeLensParticipant.COMMAND_SELECT,
				lenses.get(0).getCommand().getCommand(),
				"Command must be " + XSLTSourceDocumentCodeLensParticipant.COMMAND_SELECT);
		assertTrue(lenses.get(0).getCommand().getTitle().contains("Select"),
				"Lens title should mention 'Select'");
	}

	@Test
	public void testLensIncludesXslUriAsArgument() {
		DOMDocument xsl = parse(xsl20("<xsl:template match=\"/\"/>"), XSL_URI);
		List<CodeLens> lenses = doCodeLens(providerWithNoSource(), xsl);

		assertEquals(1, lenses.size());
		List<?> args = lenses.get(0).getCommand().getArguments();
		assertTrue(args != null && !args.isEmpty(), "Command must carry the XSL URI as argument");
		assertEquals(XSL_URI, args.get(0).toString());
	}

	@Test
	public void testShowsThreeLensesWhenSourceDocumentAssociationConfigured() {
		// Settings association → Open (file) + Update + Remove
		DOMDocument xsl = parse(xsl20("<xsl:template match=\"/\"/>"), XSL_URI);
		List<CodeLens> lenses = doCodeLens(providerWithOrderAssociation(), xsl);

		assertEquals(3, lenses.size(), "Expected three lenses when source is configured via settings");

		// First lens: open source file
		assertEquals(XSLTSourceDocumentCodeLensParticipant.COMMAND_OPEN,
				lenses.get(0).getCommand().getCommand(), "First lens must be COMMAND_OPEN");
		assertTrue(lenses.get(0).getCommand().getTitle().contains("Source:"),
				"First lens title should mention 'Source:'");
		assertTrue(lenses.get(0).getCommand().getTitle().contains("order.xml"),
				"First lens title should include the file name 'order.xml'");

		// Second lens: update (re-select) association
		assertEquals(XSLTSourceDocumentCodeLensParticipant.COMMAND_SELECT,
				lenses.get(1).getCommand().getCommand(), "Second lens must be COMMAND_SELECT");
		assertTrue(lenses.get(1).getCommand().getTitle().contains("Update"),
				"Second lens title should mention 'Update'");

		// Third lens: remove association
		assertEquals(XSLTSourceDocumentCodeLensParticipant.COMMAND_REMOVE,
				lenses.get(2).getCommand().getCommand(), "Third lens must be COMMAND_REMOVE");
		assertTrue(lenses.get(2).getCommand().getTitle().contains("Remove"),
				"Third lens title should mention 'Remove'");
	}

	@Test
	public void testOpenLensCarriesSourceUriAsSecondArgument() {
		// The OPEN lens must pass the resolved source XML URI so VS Code can open it
		DOMDocument xsl = parse(xsl20("<xsl:template match=\"/\"/>"), XSL_URI);
		List<CodeLens> lenses = doCodeLens(providerWithOrderAssociation(), xsl);

		List<?> args = lenses.get(0).getCommand().getArguments();
		assertTrue(args != null && args.size() >= 2, "OPEN lens must carry at least 2 arguments");
		String sourceUri = args.get(1).toString();
		assertTrue(sourceUri.contains("order.xml"), "Second argument must be the source XML URI");
	}

	@Test
	public void testShowsOneLensWhenSourceDetectedViaPi() {
		// Auto-detected source (via <?xml-stylesheet?> PI) → only Source lens (no Update/Remove)
		DOMDocument xsl = parse(xsl20("<xsl:template match=\"/\"/>"), XSL_URI);
		List<CodeLens> lenses = doCodeLens(providerWithPiDetectedSource(), xsl);

		assertEquals(1, lenses.size(), "Expected one lens when source is detected via PI");
		assertEquals(XSLTSourceDocumentCodeLensParticipant.COMMAND_OPEN,
				lenses.get(0).getCommand().getCommand(), "PI-detected lens must be COMMAND_OPEN");
		assertTrue(lenses.get(0).getCommand().getTitle().contains("xml-stylesheet"),
				"PI-detected lens title should mention 'xml-stylesheet'");
	}

	@Test
	public void testNoLensForPlainXmlDocument() {
		// Not an XSLT file (no xsl: namespace on root) → no lens
		DOMDocument xml = parse("<root><child/></root>", "file:///workspace/data.xml");
		List<CodeLens> lenses = doCodeLens(providerWithNoSource(), xml);

		assertTrue(lenses.isEmpty(), "No lens expected for a plain XML document");
	}

	@Test
	public void testNoLensForDocumentWithoutUri() {
		// Document URI is empty → provider returns nothing (defensive guard)
		DOMDocument xsl = parse(xsl20("<xsl:template match=\"/\"/>"), "");
		List<CodeLens> lenses = doCodeLens(providerWithNoSource(), xsl);

		assertTrue(lenses.isEmpty(), "No lens expected when document has no URI");
	}

	@Test
	public void testLensRangeAnchorsToRootTagName() {
		// The lens range must be non-null (not (0,0)–(0,0)) when a root element is present
		DOMDocument xsl = parse(xsl20("<xsl:template match=\"/\"/>"), XSL_URI);
		List<CodeLens> lenses = doCodeLens(providerWithNoSource(), xsl);

		assertEquals(1, lenses.size());
		org.eclipse.lsp4j.Range range = lenses.get(0).getRange();
		// Range start must be on line 0 (the stylesheet open tag)
		assertEquals(0, range.getStart().getLine(), "Lens range must start on line 0");
	}
}
