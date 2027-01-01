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
package org.eclipse.lemminx.xpath.services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.services.extensions.IDefinitionRequest;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * XPath Go-to-Definition feature.
 *
 * <p>When the cursor is on a step name, attribute name, or {@code $variable}
 * inside an XPath expression, jumps to the corresponding schema declaration
 * or XSLT variable/parameter.</p>
 */
public class XPathDefinition {

	private final XPathContextManager contextManager;

	public XPathDefinition(XPathContextManager contextManager) {
		this.contextManager = contextManager;
	}

	/** Called by {@code XPathDefinitionParticipant} via the LSP pipeline. */
	public void findDefinition(IDefinitionRequest request, List<LocationLink> locations,
			CancelChecker cancelChecker) {
		DOMNode node = request.getNode();
		if (node == null || !node.isAttribute()) {
			return;
		}
		locations.addAll(findDefinition((DOMAttr) node, request.getOffset(), request.getXMLDocument()));
	}

	/** Called directly by tests. */
	public List<LocationLink> findDefinition(DOMAttr attr, int offset, DOMDocument xmlDoc) {
		if (contextManager.getProvider(attr) == null) {
			return Collections.emptyList();
		}

		XPathSymbol symbol = XPathSymbol.findAt(attr, offset);
		if (symbol == null) {
			return Collections.emptyList();
		}

		List<LocationLink> locations = new ArrayList<>();
		Range originRange = XMLPositionUtility.createRange(symbol.getStart(), symbol.getEnd(), xmlDoc);

		switch (symbol.getKind()) {
			case VARIABLE:
				contextManager.findDefinition(attr, "", "$" + symbol.getLocalName(), false,
						target -> locations.add(XMLPositionUtility.createLocationLink(originRange, target)));
				break;

			case FUNCTION:
				String qualifiedName = symbol.getQualifiedName();
				contextManager.findDefinition(attr, "", qualifiedName, false,
						target -> locations.add(XMLPositionUtility.createLocationLink(originRange, target)));
				break;

			case ELEMENT:
			case ATTRIBUTE:
				String stepName = symbol.getLocalName();
				String xpathPrefix = symbol.getPathPrefix();
				boolean isAttribute = symbol.getKind() == XPathSymbol.Kind.ATTRIBUTE;
				contextManager.findDefinition(attr, xpathPrefix, stepName, isAttribute,
						target -> locations.add(XMLPositionUtility.createLocationLink(originRange, target)));
				break;

			default:
				break;
		}

		return locations;
	}
}
