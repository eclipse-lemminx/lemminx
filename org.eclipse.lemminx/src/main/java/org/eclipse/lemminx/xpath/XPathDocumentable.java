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
 * Base class for XPath elements that provide hover documentation.
 * Manages caching of markdown content to avoid repeated string building.
 */
public abstract class XPathDocumentable {

	private String cachedMarkdown;

	/**
	 * Returns the documentation content for this XPath element.
	 * 
	 * @param markdown if true, returns markdown-formatted content; if false, returns plain text
	 * @return the documentation content
	 */
	public final String getDescription(boolean markdown) {
		if (markdown) {
			if (cachedMarkdown == null) {
				cachedMarkdown = buildMarkdownDescription();
			}
			return cachedMarkdown;
		}
		return buildPlainTextDescription();
	}

	/**
	 * Builds the markdown-formatted description. Called once and cached.
	 * 
	 * @return the markdown description
	 */
	protected abstract String buildMarkdownDescription();

	/**
	 * Builds the plain text description. Not cached as it's rarely used.
	 * Default implementation returns the markdown description.
	 * 
	 * @return the plain text description
	 */
	protected String buildPlainTextDescription() {
		return buildMarkdownDescription();
	}

	/**
	 * Legacy method for backward compatibility.
	 * @deprecated Use {@link #getDescription(boolean)} instead
	 */
	@Deprecated
	public final String toHoverMarkdown() {
		return getDescription(true);
	}
}
