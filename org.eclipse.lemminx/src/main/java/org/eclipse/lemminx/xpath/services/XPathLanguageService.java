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

import java.util.List;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.services.extensions.IDefinitionRequest;
import org.eclipse.lemminx.services.extensions.completion.ICompletionRequest;
import org.eclipse.lemminx.services.extensions.completion.ICompletionResponse;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.DocumentHighlight;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Central service for all XPath language features.
 *
 * <p>
 * Extension participants delegate to this service; tests can call it directly
 * via {@code XPathAssert}.
 * </p>
 */
public class XPathLanguageService {

	private static final CancelChecker NULL_CHECKER = new CancelChecker() {

		@Override
		public void checkCanceled() {
			// Do nothing
		}
	};

	private final XPathContextManager contextManager;
	private final XPathHover hover;
	private final XPathHighlighting highlighting;
	private final XPathCompletion completion;
	private final XPathDefinition definition;

	public XPathLanguageService(XPathContextManager contextManager) {
		this.contextManager = contextManager;
		this.hover = new XPathHover(contextManager);
		this.highlighting = new XPathHighlighting(contextManager);
		this.completion = new XPathCompletion(contextManager);
		this.definition = new XPathDefinition(contextManager);
	}

	public XPathContextManager getContextManager() {
		return contextManager;
	}

	/** Hover on an XPath token at the given offset. */
	public Hover doHover(DOMAttr attr, int offset, SharedSettings settings) {
		return hover.doHover(attr, offset, settings);
	}

	/** Called by {@code XPathCompletionParticipant} via the LSP pipeline. */
	public void doCompletion(ICompletionRequest request, ICompletionResponse response, CancelChecker cancelChecker) {
		completion.doCompletion(request, response, cancelChecker);
	}

	/**
	 * Called directly by tests to collect completion items for a given attribute
	 * and offset.
	 */
	public List<CompletionItem> doCompletion(DOMAttr attr, int offset, boolean snippets) {
		return completion.collectCompletions(attr, offset, snippets);
	}

	public List<DocumentHighlight> findDocumentHighlights(DOMNode node, int offset) {
		return findDocumentHighlights(node, offset, NULL_CHECKER);
	}

	public List<DocumentHighlight> findDocumentHighlights(DOMNode node, int offset, CancelChecker cancelChecker) {
		return highlighting.findDocumentHighlights(node, offset, cancelChecker);
	}

	/** Called by {@code XPathDefinitionParticipant} via the LSP pipeline. */
	public void findDefinition(IDefinitionRequest request, List<LocationLink> locations, CancelChecker cancelChecker) {
		definition.findDefinition(request, locations, cancelChecker);
	}

	/** Called directly by tests. */
	public List<LocationLink> findDefinition(DOMAttr attr, int offset, DOMDocument doc) {
		return definition.findDefinition(attr, offset, doc);
	}

}
