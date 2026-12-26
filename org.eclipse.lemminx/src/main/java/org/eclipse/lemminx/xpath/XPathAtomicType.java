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
 * Represents an XPath/XSD atomic type loaded from a JSON catalog.
 *
 * <p>Atomic types are always inserted as plain text (no snippet markers).
 * They appear in completion after {@code instance of}, {@code cast as},
 * {@code castable as}, and {@code treat as} operators.</p>
 */
public class XPathAtomicType {

	private final String keyword;
	private final String description;
	private final String specUrl;
	private final String minVersion;

	public XPathAtomicType(String keyword, String description,
			String specUrl, String minVersion) {
		this.keyword = keyword;
		this.description = description;
		this.specUrl = specUrl;
		this.minVersion = minVersion;
	}

	/** The type keyword, e.g. {@code "xs:string"}. */
	public String getKeyword() {
		return keyword;
	}

	public String getMinVersion() {
		return minVersion;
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
