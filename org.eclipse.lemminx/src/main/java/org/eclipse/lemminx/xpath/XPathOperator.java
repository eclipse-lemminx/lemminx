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
public class XPathOperator {

	private final String keyword;
	private final List<String> params;
	private final String snippet;
	private final String description;
	private final String specUrl;
	private final String minVersion;

	public XPathOperator(String keyword, List<String> params, String snippet,
			String description, String specUrl, String minVersion) {
		this.keyword = keyword;
		this.params = params;
		this.snippet = snippet;
		this.description = description;
		this.specUrl = specUrl;
		this.minVersion = minVersion;
	}

	/** Display label, e.g. {@code "instance of"}, {@code "or"}. */
	public String getKeyword() {
		return keyword;
	}

	/** Minimum XPath version string: {@code "1.0"}, {@code "2.0"}, or {@code "3.0"}. */
	public String getMinVersion() {
		return minVersion;
	}

	/** Returns the insert text appropriate for the given snippet support flag. */
	public String toInsertText(boolean snippets) {
		if (!snippets) {
			return keyword;
		}
		return toSnippet();
	}

	private String toSnippet() {
		if (params != null && !params.isEmpty()) {
			StringBuilder sb = new StringBuilder(keyword);
			sb.append(' ');
			for (int i = 0; i < params.size(); i++) {
				if (i > 0) {
					sb.append(' ');
				}
				SnippetsBuilder.placeholders(i + 1, params.get(i), sb);
			}
			return sb.toString();
		}
		return snippet != null ? snippet : keyword;
	}

	/**
	 * Returns the markdown hover content with signature, description, and a
	 * clickable W3C specification link when available.
	 */
	public String toHoverMarkdown() {
		StringBuilder sb = new StringBuilder();
		sb.append("**`").append(keyword).append("`**");
		if (description != null && !description.isEmpty()) {
			sb.append("  \n\n").append(description);
		}
		XPathFunction.appendVersionAndSpec(sb, minVersion, specUrl);
		return sb.toString();
	}
}
