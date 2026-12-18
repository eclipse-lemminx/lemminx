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

import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.services.extensions.IHighlightingParticipant;
import org.eclipse.lemminx.xpath.services.XPathLanguageService;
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

	private final XPathLanguageService service;

	public XPathHighlightingParticipant(XPathLanguageService service) {
		this.service = service;
	}

	@Override
	public void findDocumentHighlights(DOMNode node, Position position, int offset,
			List<DocumentHighlight> highlights, CancelChecker cancelChecker) {
		highlights.addAll(service.findDocumentHighlights(node, offset, cancelChecker));
	}
}
