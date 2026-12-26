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

import java.util.List;

import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.extensions.xsl.xpath.XSLTXPathContextProvider;
import org.eclipse.lemminx.services.extensions.codelens.ICodeLensParticipant;
import org.eclipse.lemminx.services.extensions.codelens.ICodeLensRequest;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lsp4j.CodeLens;
import org.eclipse.lsp4j.Command;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Shows a {@code "Select source XML document..."} code lens on the root element
 * of XSLT stylesheets when no source document association is configured.
 *
 * <p>When an association IS found (via {@code xml.xslt.sourceDocuments} settings
 * or workspace index auto-detection), the lens is suppressed to avoid noise.</p>
 *
 * <p>The lens triggers command {@code xml.xslt.selectSourceDocument}, which the
 * VS Code extension handles by opening a file picker and storing the result in
 * {@code xml.xslt.sourceDocuments}.</p>
 */
public class XSLTSourceDocumentCodeLensParticipant implements ICodeLensParticipant {

	private static final String XSL_NAMESPACE = "http://www.w3.org/1999/XSL/Transform";
	static final String COMMAND_OPEN   = "xml.xslt.openSourceDocument";
	static final String COMMAND_SELECT = "xml.xslt.selectSourceDocument";
	static final String COMMAND_REMOVE = "xml.xslt.removeSourceDocument";

	private final XSLTXPathContextProvider provider;

	public XSLTSourceDocumentCodeLensParticipant(XSLTXPathContextProvider provider) {
		this.provider = provider;
	}

	@Override
	public void doCodeLens(ICodeLensRequest request, List<CodeLens> lenses, CancelChecker cancelChecker) {
		DOMDocument document = request.getDocument();
		String uri = document.getDocumentURI();
		if (uri == null || uri.isEmpty()) {
			return;
		}

		// Only for XSLT stylesheets
		DOMElement root = document.getDocumentElement();
		if (root == null) {
			return;
		}
		String ns = root.getNamespaceURI();
		if (!XSL_NAMESPACE.equals(ns)) {
			return;
		}

		Range range = rootRange(document);
		XSLTXPathContextProvider.SourceDocumentKind kind = provider.getSourceDocumentKind(uri);
		String sourceUri = kind != null ? provider.resolveAbsoluteSourceXmlUri(uri) : null;

		if (kind == XSLTXPathContextProvider.SourceDocumentKind.SETTINGS) {
			// Explicit settings association: open + update + remove
			String sourceXml = provider.getSettingsSourceXmlForUri(uri);
			String label = fileNameOf(sourceXml);
			lenses.add(new CodeLens(range,
					new Command("$(file) Source: " + label, COMMAND_OPEN, List.of(uri, sourceUri != null ? sourceUri : "")), null));
			lenses.add(new CodeLens(range,
					new Command("$(pencil) Update source", COMMAND_SELECT, List.of(uri)), null));
			lenses.add(new CodeLens(range,
					new Command("$(x) Remove source", COMMAND_REMOVE, List.of(uri)), null));
		} else if (kind == XSLTXPathContextProvider.SourceDocumentKind.XML_STYLESHEET_PI) {
			// Auto-detected via <?xml-stylesheet?> PI: open only (no settings to update/remove)
			lenses.add(new CodeLens(range,
					new Command("$(file) Source: xml-stylesheet", COMMAND_OPEN, List.of(uri, sourceUri != null ? sourceUri : "")), null));
		} else {
			// No association: offer to select one
			lenses.add(new CodeLens(range,
					new Command("$(link) Select source XML document...", COMMAND_SELECT, List.of(uri)), null));
		}
	}

	private static String fileNameOf(String path) {
		if (path == null) {
			return "";
		}
		int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
		return slash >= 0 ? path.substring(slash + 1) : path;
	}

	private static Range rootRange(DOMDocument document) {
		DOMElement root = document.getDocumentElement();
		if (root != null) {
			int tagStart = root.getStart() + 1;
			String tagName = root.getTagName();
			int tagEnd = tagStart + (tagName != null ? tagName.length() : 0);
			Range range = XMLPositionUtility.createRange(tagStart, tagEnd, document);
			if (range != null) {
				return range;
			}
		}
		Position zero = new Position(0, 0);
		return new Range(zero, zero);
	}
}
