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
 * Collector for XPath variables that allows early termination.
 *
 * <p>The {@link #accept(XPathVariable)} method returns {@code true} to continue
 * collecting or {@code false} to stop immediately.</p>
 */
@FunctionalInterface
public interface IXPathVariableCollector {
	/**
	 * Called with an XPathVariable.
	 *
	 * @param var the variable
	 * @return {@code true} to continue collecting, {@code false} to stop
	 */
	boolean accept(XPathVariable var);
}
