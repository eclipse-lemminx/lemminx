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
package org.eclipse.lemminx.xpath.parser;

/**
 * Enumerates the states of the {@link XPathScanner} state machine.
 *
 * <p>XPath scanning is essentially stateless — the same character sequences
 * have the same meaning regardless of context — so a single state covers
 * the entire expression grammar.</p>
 *
 * @see XPathScanner
 */
public enum XPathScannerState {

	/** The scanner is within an XPath expression (the only state). */
	WithinExpression
}
