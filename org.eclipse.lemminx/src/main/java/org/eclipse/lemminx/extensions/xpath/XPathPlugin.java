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
package org.eclipse.lemminx.extensions.xpath;

import org.eclipse.lemminx.extensions.xpath.completion.XPathCompletionParticipant;
import org.eclipse.lemminx.extensions.xpath.definition.XPathDefinitionParticipant;
import org.eclipse.lemminx.extensions.xpath.highlight.XPathHighlightingParticipant;
import org.eclipse.lemminx.extensions.xpath.hover.XPathHoverParticipant;
import org.eclipse.lemminx.services.extensions.IXMLExtension;
import org.eclipse.lemminx.services.extensions.XMLExtensionsRegistry;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lemminx.xpath.services.XPathLanguageService;
import org.eclipse.lsp4j.InitializeParams;

/**
 * Plugin for XPath support.
 *
 * <p>Creates and registers a {@link XPathContextManager} as a shared component
 * so vocabulary-specific plugins (XSD, XSLT, …) can contribute their
 * {@link org.eclipse.lemminx.xpath.IXPathContextProvider} implementations via
 * {@code registry.getComponent(XPathContextManager.class).registerProvider(...)}.</p>
 *
 * <p>All XPath language features delegate to {@link XPathLanguageService}.</p>
 */
public class XPathPlugin implements IXMLExtension {

	private XPathCompletionParticipant completionParticipant;
	private XPathDefinitionParticipant definitionParticipant;
	private XPathHoverParticipant hoverParticipant;
	private XPathHighlightingParticipant highlightingParticipant;

	@Override
	public void start(InitializeParams params, XMLExtensionsRegistry registry) {
		XPathContextManager contextManager = XPathContextManager.getOrCreate(registry);
		XPathLanguageService service = new XPathLanguageService(contextManager);
		completionParticipant = new XPathCompletionParticipant(service);
		registry.registerCompletionParticipant(completionParticipant);
		definitionParticipant = new XPathDefinitionParticipant(service);
		registry.registerDefinitionParticipant(definitionParticipant);
		hoverParticipant = new XPathHoverParticipant(service);
		registry.registerHoverParticipant(hoverParticipant);
		highlightingParticipant = new XPathHighlightingParticipant(service);
		registry.registerHighlightingParticipant(highlightingParticipant);
	}

	@Override
	public void stop(XMLExtensionsRegistry registry) {
		registry.unregisterCompletionParticipant(completionParticipant);
		registry.unregisterDefinitionParticipant(definitionParticipant);
		registry.unregisterHoverParticipant(hoverParticipant);
		registry.unregisterHighlightingParticipant(highlightingParticipant);
	}
}
