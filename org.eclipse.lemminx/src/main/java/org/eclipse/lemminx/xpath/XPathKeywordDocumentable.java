/*******************************************************************************
* Copyright (c) 2023 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.xpath;

/**
 * Base class for XPath elements that have a simple keyword-based documentation format.
 * Handles the common pattern of: **`keyword`** followed by description and version/spec.
 */
public abstract class XPathKeywordDocumentable extends XPathDocumentable {

	private final String keyword;
	private final String description;
	private final String specUrl;
	private final String minVersion;

	protected XPathKeywordDocumentable(String keyword, String description, 
			String specUrl, String minVersion) {
		this.keyword = keyword;
		this.description = description;
		this.specUrl = specUrl;
		this.minVersion = minVersion;
	}

	public String getKeyword() {
		return keyword;
	}

	public String getMinVersion() {
		return minVersion;
	}

	@Override
	protected final String buildMarkdownDescription() {
		StringBuilder sb = new StringBuilder();
		sb.append("**`").append(keyword).append("`**");
		if (description != null && !description.isEmpty()) {
			sb.append("\n\n").append(description);
		}
		XPathFunction.appendVersionAndSpec(sb, minVersion, specUrl);
		return sb.toString();
	}
}
