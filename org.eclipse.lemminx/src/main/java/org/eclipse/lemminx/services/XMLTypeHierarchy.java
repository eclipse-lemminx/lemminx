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
package org.eclipse.lemminx.services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.services.extensions.ITypeHierarchyParticipant;
import org.eclipse.lemminx.services.extensions.ITypeHierarchyRequest;
import org.eclipse.lemminx.services.extensions.XMLExtensionsRegistry;
import org.eclipse.lemminx.utils.DOMUtils;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.TypeHierarchyItem;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * XML type hierarchy support.
 *
 */
class XMLTypeHierarchy {

	private static final Logger LOGGER = Logger.getLogger(XMLTypeHierarchy.class.getName());

	private final XMLExtensionsRegistry extensionsRegistry;

	public XMLTypeHierarchy(XMLExtensionsRegistry extensionsRegistry) {
		this.extensionsRegistry = extensionsRegistry;
	}

	public List<TypeHierarchyItem> prepareTypeHierarchy(DOMDocument document, Position position,
			CancelChecker cancelChecker) {
		cancelChecker.checkCanceled();

		ITypeHierarchyRequest request = null;
		try {
			request = new TypeHierarchyRequest(document, position, extensionsRegistry);
		} catch (BadLocationException e) {
			LOGGER.log(Level.SEVERE, "Failed creating TypeHierarchyRequest", e);
			return Collections.emptyList();
		}
		List<TypeHierarchyItem> items = new ArrayList<>();
		for (ITypeHierarchyParticipant participant : extensionsRegistry.getTypeHierarchyParticipants()) {
			try {
				participant.prepareTypeHierarchy(request, items, cancelChecker);
			} catch (CancellationException e) {
				throw e;
			} catch (Exception e) {
				LOGGER.log(Level.SEVERE, "Error while processing type hierarchy for the participant '"
						+ participant.getClass().getName() + "'.", e);
			}
		}

		cancelChecker.checkCanceled();
		return items;
	}

	public List<TypeHierarchyItem> findSupertypes(TypeHierarchyItem item, CancelChecker cancelChecker) {
		cancelChecker.checkCanceled();

		DOMDocument document = getDocument(item.getUri());
		if (document == null) {
			return Collections.emptyList();
		}
		List<TypeHierarchyItem> supertypes = new ArrayList<>();
		for (ITypeHierarchyParticipant participant : extensionsRegistry.getTypeHierarchyParticipants()) {
			try {
				participant.findSupertypes(document, item, supertypes, cancelChecker);
			} catch (CancellationException e) {
				throw e;
			} catch (Exception e) {
				LOGGER.log(Level.SEVERE, "Error while processing supertypes for the participant '"
						+ participant.getClass().getName() + "'.", e);
			}
		}

		cancelChecker.checkCanceled();
		return supertypes;
	}

	public List<TypeHierarchyItem> findSubtypes(TypeHierarchyItem item, CancelChecker cancelChecker) {
		cancelChecker.checkCanceled();

		DOMDocument document = getDocument(item.getUri());
		if (document == null) {
			return Collections.emptyList();
		}
		List<TypeHierarchyItem> subtypes = new ArrayList<>();
		for (ITypeHierarchyParticipant participant : extensionsRegistry.getTypeHierarchyParticipants()) {
			try {
				participant.findSubtypes(document, item, subtypes, cancelChecker);
			} catch (CancellationException e) {
				throw e;
			} catch (Exception e) {
				LOGGER.log(Level.SEVERE, "Error while processing subtypes for the participant '"
						+ participant.getClass().getName() + "'.", e);
			}
		}

		cancelChecker.checkCanceled();
		return subtypes;
	}

	/**
	 * Returns the opened document of the given uri and loads it from the file
	 * otherwise (ex : a type declared in a xs:include which is not opened).
	 * 
	 * @param uri the document uri.
	 * @return the document of the given uri and null otherwise.
	 */
	private DOMDocument getDocument(String uri) {
		IXMLDocumentProvider documentProvider = extensionsRegistry.getDocumentProvider();
		DOMDocument document = documentProvider != null ? documentProvider.getDocument(uri) : null;
		if (document != null) {
			return document;
		}
		return DOMUtils.loadDocument(uri, extensionsRegistry.getResolverExtensionManager());
	}

}
