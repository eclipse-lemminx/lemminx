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
package org.eclipse.lemminx.services.extensions;

import java.util.List;

import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lsp4j.TypeHierarchyItem;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Abstract class for type hierarchy.
 *
 */
public abstract class AbstractTypeHierarchyParticipant implements ITypeHierarchyParticipant {

	@Override
	public final void prepareTypeHierarchy(ITypeHierarchyRequest request, List<TypeHierarchyItem> items,
			CancelChecker cancelChecker) {
		if (!match(request.getXMLDocument())) {
			return;
		}
		doPrepareTypeHierarchy(request, items, cancelChecker);
	}

	@Override
	public final void findSupertypes(DOMDocument document, TypeHierarchyItem item, List<TypeHierarchyItem> supertypes,
			CancelChecker cancelChecker) {
		if (!match(document)) {
			return;
		}
		doFindSupertypes(document, item, supertypes, cancelChecker);
	}

	@Override
	public final void findSubtypes(DOMDocument document, TypeHierarchyItem item, List<TypeHierarchyItem> subtypes,
			CancelChecker cancelChecker) {
		if (!match(document)) {
			return;
		}
		doFindSubtypes(document, item, subtypes, cancelChecker);
	}

	/**
	 * Returns true if the type hierarchy support is applicable for the given
	 * document and false otherwise.
	 * 
	 * @param document
	 * @return true if the type hierarchy support is applicable for the given
	 *         document and false otherwise.
	 */
	protected abstract boolean match(DOMDocument document);

	/**
	 * Prepare the type hierarchy
	 * 
	 * @param request
	 * @param items
	 * @param cancelChecker
	 */
	protected abstract void doPrepareTypeHierarchy(ITypeHierarchyRequest request, List<TypeHierarchyItem> items,
			CancelChecker cancelChecker);

	/**
	 * Find the supertypes
	 * 
	 * @param document
	 * @param item
	 * @param supertypes
	 * @param cancelChecker
	 */
	protected abstract void doFindSupertypes(DOMDocument document, TypeHierarchyItem item,
			List<TypeHierarchyItem> supertypes, CancelChecker cancelChecker);

	/**
	 * Find the subtypes
	 * 
	 * @param document
	 * @param item
	 * @param subtypes
	 * @param cancelChecker
	 */
	protected abstract void doFindSubtypes(DOMDocument document, TypeHierarchyItem item,
			List<TypeHierarchyItem> subtypes, CancelChecker cancelChecker);

}
