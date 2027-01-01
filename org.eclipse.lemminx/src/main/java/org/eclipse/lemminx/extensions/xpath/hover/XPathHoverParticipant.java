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
package org.eclipse.lemminx.extensions.xpath.hover;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.xpath.services.XPathLanguageService;
import org.eclipse.lemminx.services.extensions.hover.HoverParticipantAdapter;
import org.eclipse.lemminx.services.extensions.hover.IHoverRequest;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Hover participant that provides XPath keyword and function documentation
 * for XPath expressions embedded in XML attribute values.
 */
public class XPathHoverParticipant extends HoverParticipantAdapter {

	private final XPathLanguageService service;

	public XPathHoverParticipant(XPathLanguageService service) {
		this.service = service;
	}

	@Override
	public Hover onAttributeValue(IHoverRequest request, CancelChecker cancelChecker) throws Exception {
		DOMAttr attr = request.getCurrentAttribute();
		if (attr == null) {
			return null;
		}
		return service.doHover(attr, request.getOffset(), request.getSharedSettings());
	}
}
