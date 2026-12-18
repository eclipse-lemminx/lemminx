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

import org.eclipse.lemminx.dom.DOMElement;

/**
 * Represents an XPath variable (from XSLT xsl:variable or xsl:param).
 *
 * <p>Provides type information and documentation for IDE features like
 * completion, hover, and go-to-definition.</p>
 */
public class XPathVariable {

	private final String name;
	private final String type;
	private final String description;
	private final DOMElement declElement;

	public XPathVariable(String name, String type, String description) {
		this(name, type, description, null);
	}

	public XPathVariable(String name, String type, String description, DOMElement declElement) {
		this.name = name;
		this.type = type;
		this.description = description;
		this.declElement = declElement;
	}

	public String getName() {
		return name;
	}

	public String getType() {
		return type;
	}

	public String getDescription() {
		return description;
	}

	public DOMElement getDeclElement() {
		return declElement;
	}

	/**
	 * Returns hover documentation for this variable in Markdown format.
	 */
	public String toHoverMarkdown() {
		StringBuilder sb = new StringBuilder();
		sb.append("**$").append(name).append("**");
		if (type != null && !type.isEmpty()) {
			sb.append(" : `").append(type).append("`");
		}
		if (description != null && !description.isEmpty()) {
			sb.append("\n\n").append(description);
		}
		if (declElement != null) {
			String sourceSnippet = getSourceSnippet();
			if (sourceSnippet != null && !sourceSnippet.isEmpty()) {
				sb.append("\n\n```xml\n").append(sourceSnippet).append("\n```");
			}
		}
		return sb.toString();
	}

	private String getSourceSnippet() {
		if (declElement == null) {
			return null;
		}
		String localName = declElement.getLocalName();
		String tagName = localName != null ? localName : "?";
		StringBuilder snippet = new StringBuilder("<").append(tagName);
		String nameAttr = declElement.getAttribute("name");
		if (nameAttr != null) {
			snippet.append(" name=\"").append(nameAttr).append("\"");
		}
		String asAttr = declElement.getAttribute("as");
		if (asAttr != null) {
			snippet.append(" as=\"").append(asAttr).append("\"");
		}
		String selectAttr = declElement.getAttribute("select");
		if (selectAttr != null) {
			snippet.append(" select=\"...\"");
			snippet.append(" />");
		} else {
			snippet.append(">");
			snippet.append("...</");
			snippet.append(tagName).append(">");
		}
		return snippet.toString();
	}
}
