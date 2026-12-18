/**
 *  Copyright (c) 2018 Angelo ZERR
 *  All rights reserved. This program and the accompanying materials
 *  are made available under the terms of the Eclipse Public License v2.0
 *  which accompanies this distribution, and is available at
 *  http://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 *  Contributors:
 *  Angelo Zerr <angelo.zerr@gmail.com> - initial API and implementation
 */
package org.eclipse.lemminx.services;

import java.util.Collection;
import java.util.Collections;

import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.uriresolver.URIResolverExtensionManager;

/**
 * {@link DOMDocument} provider.
 * 
 * @author Angelo ZERR
 *
 */
public interface IXMLDocumentProvider {

	/**
	 * Returns the {@link DOMDocument} instance from the given <code>uri</code> and
	 * null otherwise.
	 * 
	 * <p>
	 * This method only checks for open documents and cached closed documents.
	 * It does NOT load documents from disk.
	 * </p>
	 * 
	 * @param uri the document URI.
	 * @return the {@link DOMDocument} instance from the given <code>uri</code> and
	 *         null otherwise.
	 */
	DOMDocument getDocument(String uri);
	
	/**
	 * Returns the {@link DOMDocument} instance from the given <code>uri</code>,
	 * loading it from disk if necessary.
	 * 
	 * <p>
	 * This method:
	 * <ol>
	 * <li>Checks if document is open</li>
	 * <li>Checks the cache for closed documents</li>
	 * <li>If not found, loads from disk using {@link org.eclipse.lemminx.utils.DOMUtils#loadDocument}</li>
	 * <li>Caches the loaded document for future use</li>
	 * </ol>
	 * </p>
	 * 
	 * @param uri             the document URI
	 * @param resolverManager the URI resolver extension manager for loading, may be null
	 * @return the {@link DOMDocument} instance, or null if loading fails
	 */
	default DOMDocument getOrLoadDocument(String uri, URIResolverExtensionManager resolverManager) {
		// Default implementation just returns getDocument() for backward compatibility
		return getDocument(uri);
	}
	
	/**
	 * All known documents XML server is working with at the moment
	 * @return XML documents
	 */
	default Collection<DOMDocument> getAllDocuments() {
		return Collections.emptyList();
	}
}
