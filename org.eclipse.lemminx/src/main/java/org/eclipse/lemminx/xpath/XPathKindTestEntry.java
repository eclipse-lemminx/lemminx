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
public class XPathKindTestEntry {

	private final String keyword;
	private final String snippet;
	private final String description;
	private final String specUrl;
	private final String minVersion;

	public XPathKindTestEntry(String keyword, String snippet, String description,
			String specUrl, String minVersion) {
		this.keyword = keyword;
		this.snippet = snippet;
		this.description = description;
		this.specUrl = specUrl;
		this.minVersion = minVersion;
	}

	/** Full keyword including parentheses, e.g. {@code "element()"}. */
	public String getKeyword() {
		return keyword;
	}

	public String getMinVersion() {
		return minVersion;
	}

	/** Returns the insert text appropriate for the given snippet support flag. */
	public String toInsertText(boolean snippets) {
		if (snippets && snippet != null && !snippet.isEmpty()) {
			return snippet;
		}
		return keyword;
	}

	/**
	 * Returns markdown hover content with description and a clickable W3C spec link.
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
