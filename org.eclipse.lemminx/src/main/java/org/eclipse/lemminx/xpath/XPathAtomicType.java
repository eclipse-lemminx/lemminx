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
public class XPathAtomicType extends XPathKeywordDocumentable {

	public XPathAtomicType(String keyword, String description,
			String specUrl, String minVersion) {
		super(keyword, description, specUrl, minVersion);
	}
}