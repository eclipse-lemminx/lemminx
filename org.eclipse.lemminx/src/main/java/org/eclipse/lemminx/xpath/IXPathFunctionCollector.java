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
 * Collector for XPath functions that allows early termination.
 *
 * <p>The {@link #accept(XPathFunction)} method returns {@code true} to continue
 * collecting or {@code false} to stop immediately.</p>
 */
@FunctionalInterface
public interface IXPathFunctionCollector {
	/**
	 * Called with an XPathFunction.
	 *
	 * @param fn the function
	 * @return {@code true} to continue collecting, {@code false} to stop
	 */
	boolean accept(XPathFunction fn);
}
