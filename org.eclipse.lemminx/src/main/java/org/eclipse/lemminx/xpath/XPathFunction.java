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
 * Represents an XPath built-in function loaded from a JSON catalog.
 *
 * <p>Provides text generators for completion (snippet / plain) and hover (markdown).</p>
 */
public class XPathFunction {

	private final String name;
	private final List<XPathFunctionParameter> params;
	private final String returnType;
	private final String description;
	private final String specUrl;
	private final String minVersion;

	public XPathFunction(String name, List<XPathFunctionParameter> params,
			String returnType, String description, String specUrl, String minVersion) {
		this.name = name;
		this.params = params;
		this.returnType = returnType;
		this.description = description;
		this.specUrl = specUrl;
		this.minVersion = minVersion;
	}

	public String getName() {
		return name;
	}

	public List<XPathFunctionParameter> getParams() {
		return params;
	}

	public String getReturnType() {
		return returnType;
	}

	public String getDescription() {
		return description;
	}

	public String getMinVersion() {
		return minVersion;
	}

	// -------------------------------------------------------------------------
	// Text generators
	// -------------------------------------------------------------------------

	/**
	 * Returns the LSP snippet insert text, e.g. {@code "count(${1:arg})"}.
	 * Functions with no parameters return {@code "true()"} without placeholders.
	 */
	public String toSnippet() {
		if (params.isEmpty()) {
			return name + "()";
		}
		StringBuilder sb = new StringBuilder(name);
		sb.append('(');
		for (int i = 0; i < params.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			SnippetsBuilder.placeholders(i + 1, params.get(i).getName(), sb);
		}
		sb.append(')');
		return sb.toString();
	}

	/**
	 * Returns plain-text insert text without snippet markers, e.g. {@code "count()"}.
	 * Always uses empty parentheses so the cursor lands inside them without
	 * inserting placeholder parameter names.
	 */
	public String toPlainText() {
		return name + "()";
	}

	/**
	 * Returns the markdown hover content with signature, description, and a
	 * clickable W3C specification link when available.
	 */
	public String toHoverMarkdown() {
		StringBuilder sb = new StringBuilder();
		sb.append("**").append(name).append("**");
		if (params.isEmpty()) {
			sb.append("()");
		} else {
			sb.append('(');
			for (int i = 0; i < params.size(); i++) {
				if (i > 0) {
					sb.append(", ");
				}
				XPathFunctionParameter p = params.get(i);
				sb.append("`$").append(p.getName()).append(" as ").append(p.getType()).append('`');
			}
			sb.append(')');
		}
		if (returnType != null && !returnType.isEmpty()) {
			sb.append(" as `").append(returnType).append('`');
		}
		if (description != null && !description.isEmpty()) {
			sb.append("  \n\n").append(description);
		}
		appendVersionAndSpec(sb, minVersion, specUrl);
		return sb.toString();
	}

	/**
	 * Returns a compact signature for the completion item detail panel, e.g.
	 * {@code "(arg: item()*) → xs:integer"}.
	 */
	static void appendVersionAndSpec(StringBuilder sb, String minVersion, String specUrl) {
		boolean hasVersion = minVersion != null && !minVersion.isEmpty();
		boolean hasSpec    = specUrl    != null && !specUrl.isEmpty();
		if (hasVersion) {
			sb.append("  \n\n*XPath ").append(minVersion).append('*');
			if (hasSpec) {
				sb.append(" · [W3C Specification](").append(specUrl).append(')');
			}
		} else if (hasSpec) {
			sb.append("  \n\n[W3C Specification](").append(specUrl).append(')');
		}
	}

	public String toSignatureDetail() {
		StringBuilder sb = new StringBuilder("(");
		for (int i = 0; i < params.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			XPathFunctionParameter p = params.get(i);
			sb.append(p.getName()).append(": ").append(p.getType());
		}
		sb.append(')');
		if (returnType != null && !returnType.isEmpty()) {
			sb.append(" → ").append(returnType);
		}
		return sb.toString();
	}
}
