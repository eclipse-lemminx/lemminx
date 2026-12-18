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
package org.eclipse.lemminx.extensions.xpath.completion;

import org.eclipse.lemminx.services.extensions.completion.CompletionParticipantAdapter;
import org.eclipse.lemminx.services.extensions.completion.ICompletionRequest;
import org.eclipse.lemminx.services.extensions.completion.ICompletionResponse;
import org.eclipse.lemminx.xpath.services.XPathLanguageService;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Thin completion participant that delegates to {@link XPathLanguageService}.
 */
public class XPathCompletionParticipant extends CompletionParticipantAdapter {

	private final XPathLanguageService service;

	public XPathCompletionParticipant(XPathLanguageService service) {
		this.service = service;
	}

	@Override
	public void onAttributeValue(String valuePrefix, ICompletionRequest request,
			ICompletionResponse response, CancelChecker cancelChecker) throws Exception {
		service.doCompletion(request, response, cancelChecker);
	}
}
