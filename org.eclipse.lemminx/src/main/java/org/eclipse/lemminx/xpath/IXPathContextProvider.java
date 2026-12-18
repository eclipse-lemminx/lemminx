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

import java.util.function.Consumer;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMRange;

/**
 * Provides XPath context information for a given XML attribute.
 *
 * <p>Implementations are contributed by XML vocabulary extensions (XSD, XSLT,
 * Schematron, …) and registered with {@link XPathContextManager} at plugin
 * startup. The manager selects the first provider whose {@link #canProvide}
 * returns {@code true} for a given attribute.</p>
 *
 * <p>Collection methods use a {@link Consumer} to push names directly into
 * the caller — no intermediate collection is created.</p>
 */
public interface IXPathContextProvider {

	/**
	 * Returns {@code true} if this provider can supply XPath context for
	 * {@code attr}. Implementations should be cheap (local-name + namespace
	 * check only — no DOM traversal).
	 */
	boolean canProvide(DOMAttr attr);

	/**
	 * Returns the XPath version in force for {@code attr}.
	 * Called only when {@link #canProvide} returned {@code true}.
	 */
	XPathVersion getXPathVersion(DOMAttr attr);

	/**
	 * Pushes the element names that are valid step targets in the XPath context
	 * of {@code attr} into {@code collector}.
	 *
	 * @param attr        the XPath-valued attribute
	 * @param xpathPrefix the XPath text from the start of the value up to (but not
	 *                    including) the trigger {@code /}, e.g. {@code "lignes/ligne"}
	 *                    for the expression {@code lignes/ligne/|}. Empty string
	 *                    means the cursor is at the root of the expression.
	 * @param collector   receives each candidate element name
	 */
	void collectElementNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector);

	/**
	 * Pushes the attribute names that are valid after {@code @} in the XPath
	 * context of {@code attr} into {@code collector}.
	 *
	 * @param attr        the XPath-valued attribute
	 * @param xpathPrefix the XPath text before the {@code @} trigger (same semantics
	 *                    as in {@link #collectElementNames})
	 * @param collector   receives each candidate attribute name
	 */
	void collectAttributeNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector);

	/**
	 * Pushes the declaration target(s) for the XPath step under the cursor into
	 * {@code collector}. Called by {@link XPathContextManager#findDefinition} on
	 * Ctrl+Click.
	 *
	 * <p>Default implementation is a no-op; override in providers that can resolve
	 * names to DOM declaration nodes.</p>
	 *
	 * @param attr        the XPath-valued attribute
	 * @param xpathPrefix XPath path before the step under the cursor (same semantics
	 *                    as in {@link #collectElementNames})
	 * @param stepName    the name token at the cursor; prefixed with {@code $} for
	 *                    variable references
	 * @param isAttribute {@code true} when the cursor is on an attribute name (after
	 *                    {@code @})
	 * @param collector   receives the {@link DOMRange} of the declaration target
	 *                    (typically the {@code @name} attribute value)
	 */
	default void findDefinition(DOMAttr attr, String xpathPrefix, String stepName,
			boolean isAttribute, Consumer<DOMRange> collector) {
		// no-op by default
	}

	/**
	 * Pushes XPathFunction objects representing custom functions available in this
	 * context into {@code collector}. Used for completion with full signature support.
	 *
	 * <p>The collector returns {@code true} to continue collecting, or {@code false} to stop.
	 * Implementations should respect this and exit early when {@code false} is returned.</p>
	 *
	 * <p>Default implementation is a no-op. Providers with custom functions (e.g.,
	 * XSLT user-defined functions) should override to return XPathFunction objects
	 * with full parameter and return type information.</p>
	 *
	 * @param attr the XPath-valued attribute
	 * @param collector receives each available XPathFunction and returns true to continue, false to stop
	 */
	default void collectFunctions(DOMAttr attr, IXPathFunctionCollector collector) {
		// no-op by default
	}

	/**
	 * Pushes XPathVariable objects representing variables available in this context
	 * into {@code collector}. Used for completion and hover on variable references.
	 *
	 * <p>The collector returns {@code true} to continue collecting, or {@code false} to stop.
	 * Implementations should respect this and exit early when {@code false} is returned.</p>
	 *
	 * <p>Default implementation is a no-op. Providers with variables (e.g.,
	 * XSLT xsl:variable and xsl:param) should override to return XPathVariable objects
	 * with type and description information.</p>
	 *
	 * @param attr the XPath-valued attribute
	 * @param collector receives each available XPathVariable and returns true to continue, false to stop
	 */
	default void collectVariables(DOMAttr attr, IXPathVariableCollector collector) {
		// no-op by default
	}

	/**
	 * Returns hover documentation for the XPath step named {@code stepName} at
	 * position {@code xpathPrefix/stepName} in the XPath expression.
	 *
	 * <p>Default implementation returns {@code null}. Override in providers that
	 * can resolve element/attribute names to schema documentation.</p>
	 *
	 * @param attr        the XPath-valued attribute
	 * @param xpathPrefix XPath path before {@code stepName} (same semantics as in
	 *                    {@link #collectElementNames})
	 * @param stepName    the name token at the cursor
	 * @param isAttribute {@code true} when the cursor is after {@code @}
	 * @return Markdown hover content, or {@code null} if not available
	 */
	default String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute) {
		return getStepHover(attr, xpathPrefix, stepName, isAttribute, false);
	}

	/**
	 * Returns hover documentation for the XPath step name at the cursor.
	 *
	 * @param attr the attribute containing the XPath expression
	 * @param xpathPrefix the XPath prefix before the step
	 * @param stepName the step name at the cursor
	 * @param isAttribute true if the step is an attribute
	 * @param markdown true if markdown formatting is supported
	 * @return hover documentation or null
	 */
	default String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute, boolean markdown) {
		return null;
	}
}
