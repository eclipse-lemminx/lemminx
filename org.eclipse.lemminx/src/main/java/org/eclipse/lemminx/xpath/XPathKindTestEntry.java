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
package org.eclipse.lemminx.xpath;

/**
 * Catalog entry for an XPath kind test loaded from a JSON resource file.
 *
 * <p>When a {@code snippet} field is provided in the JSON, that text is used
 * for snippet insert (e.g. {@code "element(${1:name})"}). Otherwise the
 * keyword itself is used for both plain and snippet insert.</p>
 *
 * @see XPathFunctionCatalog
 */
public class XPathKindTestEntry extends XPathKeywordDocumentable {

	private final String snippet;

	public XPathKindTestEntry(String keyword, String snippet, String description,
			String specUrl, String minVersion) {
		super(keyword, description, specUrl, minVersion);
		this.snippet = snippet;
	}

	/** Returns the insert text appropriate for the given snippet support flag. */
	public String toInsertText(boolean snippets) {
		if (snippets && snippet != null && !snippet.isEmpty()) {
			return snippet;
		}
		return getKeyword();
	}
}