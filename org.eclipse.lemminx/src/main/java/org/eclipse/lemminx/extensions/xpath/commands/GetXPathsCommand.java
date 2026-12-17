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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.extensions.xpath.XPathItem;
import org.eclipse.lemminx.extensions.xpath.XPathUtils;
import org.eclipse.lemminx.extensions.xpath.XPathUtils.XPathKind;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.services.extensions.commands.AbstractDOMDocumentCommandHandler;
import org.eclipse.lemminx.services.extensions.commands.ArgumentsUtils;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lsp4j.ExecuteCommandParams;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * XML Command "xml.xpath.getXPaths" to get the XPath of the node at a given
 * position.
 */
public class GetXPathsCommand extends AbstractDOMDocumentCommandHandler {

	public static final String COMMAND_ID = "xml.xpath.getXPaths";

	public GetXPathsCommand(IXMLDocumentProvider documentProvider) {
		super(documentProvider);
	}

	@Override
	protected Object executeCommand(DOMDocument document, ExecuteCommandParams params, SharedSettings sharedSettings,
			CancelChecker cancelChecker) throws Exception {
		// Get the offset of the cursor position
		Position position = ArgumentsUtils.getArgAt(params, 1, Position.class);
		int offset = document.offsetAt(position);

		// Find the attribute or the element at the cursor
		DOMNode node = findNode(document, offset);
		if (node == null) {
			// - <?xml vers|ion="1.0"?>
			return Collections.emptyList();
		}

		// Build the XPath for each kind
		List<XPathItem> items = new ArrayList<>();
		for (XPathKind kind : XPathKind.values()) {
			items.add(new XPathItem(kind.getKind(), kind.getLabel(), XPathUtils.getXPath(node, kind)));
		}
		return items;
	}

	private static DOMNode findNode(DOMDocument document, int offset) {
		DOMAttr attr = document.findAttrAt(offset);
		if (attr != null && !attr.isXmlns() && attr.getOwnerElement() != null) {
			// - <book i|d="matilda" />
			return attr;
		}
		DOMNode node = document.findNodeAt(offset);
		if (node.isElement()) {
			// - <bo|ok />
			return node;
		}
		// - <book>Mati|lda</book>
		return node.getParentElement();
	}
}