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
public class XPathAxis extends XPathKeywordDocumentable {

	private final String defaultTest;

	public XPathAxis(String keyword, String defaultTest, String description,
			String specUrl, String minVersion) {
		super(keyword, description, specUrl, minVersion);
		this.defaultTest = defaultTest;
	}

	/** Returns the insert text appropriate for the given snippet support flag. */
	public String toInsertText(boolean snippets) {
		if (!snippets || defaultTest == null || defaultTest.isEmpty()) {
			return getKeyword();
		}
		StringBuilder sb = new StringBuilder(getKeyword());
		SnippetsBuilder.placeholders(1, defaultTest, sb);
		return sb.toString();
	}
}