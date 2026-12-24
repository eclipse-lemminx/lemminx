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
package org.eclipse.lemminx.extensions.xpath.commands;

/**
 * XPath item returned by the "xml.xpath.getXPaths" command.
 */
public class XPathItem {

	private final String kind;
	private final String label;
	private final String xpath;

	public XPathItem(String kind, String label, String xpath) {
		this.kind = kind;
		this.label = label;
		this.xpath = xpath;
	}

	public String getKind() {
		return kind;
	}

	public String getLabel() {
		return label;
	}

	public String getXpath() {
		return xpath;
	}
}