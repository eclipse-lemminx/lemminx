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

import java.util.List;

import org.eclipse.lemminx.commons.SnippetsBuilder;

/**
 * Represents an XPath keyword operator loaded from a JSON catalog.
 *
 * <p>Insert text is generated from {@code params} (simple right-side placeholder)
 * or {@code snippet} (complex structural template). Both fall back to the keyword
 * when absent.</p>
 */
public class XPathOperator extends XPathKeywordDocumentable {

	private final List<String> params;
	private final String snippet;

	public XPathOperator(String keyword, List<String> params, String snippet,
			String description, String specUrl, String minVersion) {
		super(keyword, description, specUrl, minVersion);
		this.params = params;
		this.snippet = snippet;
	}

	/** Returns the insert text appropriate for the given snippet support flag. */
	public String toInsertText(boolean snippets) {
		if (!snippets) {
			return getKeyword();
		}
		return toSnippet();
	}

	private String toSnippet() {
		if (params != null && !params.isEmpty()) {
			StringBuilder sb = new StringBuilder(getKeyword());
			sb.append(' ');
			for (int i = 0; i < params.size(); i++) {
				if (i > 0) {
					sb.append(' ');
				}
				SnippetsBuilder.placeholders(i + 1, params.get(i), sb);
			}
			return sb.toString();
		}
		return snippet != null ? snippet : getKeyword();
	}
}