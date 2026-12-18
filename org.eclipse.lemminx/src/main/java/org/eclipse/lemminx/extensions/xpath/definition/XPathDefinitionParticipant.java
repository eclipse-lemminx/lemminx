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
package org.eclipse.lemminx.extensions.xpath.definition;

import java.util.List;

import org.eclipse.lemminx.services.extensions.IDefinitionParticipant;
import org.eclipse.lemminx.services.extensions.IDefinitionRequest;
import org.eclipse.lemminx.xpath.services.XPathLanguageService;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Thin definition participant that delegates to {@link XPathLanguageService}.
 */
public class XPathDefinitionParticipant implements IDefinitionParticipant {

	private final XPathLanguageService service;

	public XPathDefinitionParticipant(XPathLanguageService service) {
		this.service = service;
	}

	@Override
	public void findDefinition(IDefinitionRequest request, List<LocationLink> locations,
			CancelChecker cancelChecker) {
		service.findDefinition(request, locations, cancelChecker);
	}
}
