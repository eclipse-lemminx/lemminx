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
 * Type hierarchy participant API.
 *
 */
public interface ITypeHierarchyParticipant {

	/**
	 * Prepare the type hierarchy.
	 * 
	 * @param request
	 * @param items
	 * @param cancelChecker
	 */
	void prepareTypeHierarchy(ITypeHierarchyRequest request, List<TypeHierarchyItem> items,
			CancelChecker cancelChecker);

	/**
	 * Find the supertypes of the given item.
	 * 
	 * @param document
	 * @param item
	 * @param supertypes
	 * @param cancelChecker
	 */
	void findSupertypes(DOMDocument document, TypeHierarchyItem item, List<TypeHierarchyItem> supertypes,
			CancelChecker cancelChecker);

	/**
	 * Find the subtypes of the given item.
	 * 
	 * @param document
	 * @param item
	 * @param subtypes
	 * @param cancelChecker
	 */
	void findSubtypes(DOMDocument document, TypeHierarchyItem item, List<TypeHierarchyItem> subtypes,
			CancelChecker cancelChecker);

}
