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
 * XPath language version.
 */
public enum XPathVersion {
	XPath_1_0, XPath_2_0, XPath_3_0, XPath_3_1;

	/**
	 * Returns {@code true} if this version is equal to or newer than {@code other}.
	 */
	public boolean isAtLeast(XPathVersion other) {
		return this.ordinal() >= other.ordinal();
	}
}
