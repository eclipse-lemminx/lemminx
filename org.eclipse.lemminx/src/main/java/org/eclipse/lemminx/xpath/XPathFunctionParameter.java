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
 * A parameter of an {@link XPathFunction}.
 *
 * <p>Holds the parameter name, its base type (e.g. {@code xs:string}, {@code node()}),
 * and an occurrence indicator ({@code ""}, {@code "?"}, {@code "*"}, {@code "+"}).</p>
 */
public class XPathFunctionParameter {

	private final String name;
	private final String baseType;
	private final String occurrence;

	public XPathFunctionParameter(String name, String baseType, String occurrence) {
		this.name = name;
		this.baseType = baseType;
		this.occurrence = occurrence;
	}

	/** Parameter name as declared in the signature, e.g. {@code "arg"}, {@code "strings"}. */
	public String getName() {
		return name;
	}

	/** Base type without occurrence indicator, e.g. {@code "xs:string"}, {@code "node()"}. */
	public String getBaseType() {
		return baseType;
	}

	/** Occurrence indicator: {@code ""}, {@code "?"}, {@code "*"}, or {@code "+"}. */
	public String getOccurrence() {
		return occurrence;
	}

	/** Full type including occurrence, e.g. {@code "xs:string?"}, {@code "node()*"}. */
	public String getType() {
		return baseType + occurrence;
	}
}
