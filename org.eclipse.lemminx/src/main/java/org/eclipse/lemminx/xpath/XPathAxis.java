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

import org.eclipse.lemminx.commons.SnippetsBuilder;

/**
 * Represents an XPath axis specifier loaded from a JSON catalog.
 *
 * <p>Insert text without snippets is the bare keyword (e.g. {@code "child::"}).
 * With snippets it includes a default node-test placeholder
 * (e.g. {@code "child::${1:node()}"}).</p>
 */
public class XPathAxis {

	private final String keyword;
	private final String defaultTest;
	private final String description;
	private final String specUrl;
	private final String minVersion;

	public XPathAxis(String keyword, String defaultTest, String description,
			String specUrl, String minVersion) {
		this.keyword = keyword;
		this.defaultTest = defaultTest;
		this.description = description;
		this.specUrl = specUrl;
		this.minVersion = minVersion;
	}

	/** Full keyword including {@code "::"}, e.g. {@code "child::"}. */
	public String getKeyword() {
		return keyword;
	}

	public String getMinVersion() {
		return minVersion;
	}

	/** Returns the insert text appropriate for the given snippet support flag. */
	public String toInsertText(boolean snippets) {
		if (!snippets || defaultTest == null || defaultTest.isEmpty()) {
			return keyword;
		}
		StringBuilder sb = new StringBuilder(keyword);
		SnippetsBuilder.placeholders(1, defaultTest, sb);
		return sb.toString();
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
