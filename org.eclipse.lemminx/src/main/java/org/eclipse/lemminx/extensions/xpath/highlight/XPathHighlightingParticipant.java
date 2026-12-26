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
package org.eclipse.lemminx.extensions.xpath.highlight;

import java.util.List;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.xpath.services.XPathLanguageService;
import org.eclipse.lemminx.services.extensions.IHighlightingParticipant;
import org.eclipse.lsp4j.DocumentHighlight;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Bidirectional XPath/XSD highlighting participant.
 *
 * <ul>
 *   <li><b>XPath → XSD:</b> cursor on an element/attribute step name in an XPath
 *       expression highlights the corresponding {@code xs:element} or
 *       {@code xs:attribute} declaration in the same document.</li>
 *   <li><b>XSD → XPath:</b> cursor on the {@code name} attribute value of an
 *       {@code xs:element} or {@code xs:attribute} declaration highlights every
 *       NCName occurrence of that name inside XPath expressions in the same document.</li>
 * </ul>
 */
public class XPathHighlightingParticipant implements IHighlightingParticipant {

	private static final String XSD_NS = "http://www.w3.org/2001/XMLSchema";

	private final XPathLanguageService service;

	public XPathHighlightingParticipant(XPathLanguageService service) {
		this.service = service;
	}

	@Override
	public void findDocumentHighlights(DOMNode node, Position position, int offset,
			List<DocumentHighlight> highlights, CancelChecker cancelChecker) {
		if (node == null) {
			return;
		}
		DOMDocument doc = node.getOwnerDocument();
		if (doc == null) {
			return;
		}

		// Direction 2: XSD → XPath
		// Cursor on name="street" in xs:element/xs:attribute → highlight XPath usages
		String xsdDeclName = extractXSDDeclName(node, offset);
		if (xsdDeclName != null) {
			highlights.addAll(service.findXPathUsages(xsdDeclName, doc));
			return;
		}

		// Direction 1: XPath → XSD
		// Cursor on step name in XPath expression → highlight declaration
		DOMAttr attr = findAttrAt(node, offset);
		if (attr == null) {
			return;
		}
		highlights.addAll(service.doHighlight(attr, offset, doc));
	}

	/**
	 * If {@code node} is the value of a {@code name="..."} attribute on an
	 * {@code xs:element} or {@code xs:attribute} element, returns that value;
	 * otherwise returns {@code null}.
	 */
	private static String extractXSDDeclName(DOMNode node, int offset) {
		DOMAttr nameAttr = null;
		if (node.isAttribute() && "name".equals(((DOMAttr) node).getLocalName())) {
			nameAttr = (DOMAttr) node;
		} else if (node.isElement()) {
			DOMAttr candidate = ((DOMElement) node).getAttributeNode("name");
			if (candidate != null) {
				DOMRange r = candidate.getNodeAttrValue();
				if (r != null && offset >= r.getStart() && offset < r.getEnd()) {
					nameAttr = candidate;
				}
			}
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

	private static DOMAttr findAttrAt(DOMNode node, int offset) {
		if (node.isAttribute()) {
			return (DOMAttr) node;
		}
		if (node.isElement()) {
			DOMAttr a = node.findAttrAt(offset);
			if (a != null) {
				return a;
			}
		}
		DOMNode parent = node.getParentNode();
		if (parent != null && parent.isElement()) {
			return parent.findAttrAt(offset);
		}
		return null;
	}
}
