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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.services.extensions.XMLExtensionsRegistry;
import org.eclipse.lemminx.xpath.parser.XPathParser;

/**
 * Core component that manages {@link IXPathContextProvider} registrations and
 * acts as the single entry-point for XPath-related language features.
 *
 * <p>Registered as a component via
 * {@code registry.registerComponent(new XPathContextManager())} so any plugin
 * can retrieve it with {@code registry.getComponent(XPathContextManager.class)}.</p>
 *
 * <h3>Lazy parse + cache</h3>
 * <p>{@link #getXPathExpression(DOMAttr)} parses the XPath expression embedded in
 * {@code attr}'s value on the first call and caches the result as user data on
 * the {@code DOMAttr} node (W3C {@code getUserData}/{@code setUserData}).
 * Subsequent calls for the same {@code DOMAttr} instance return the cached
 * result without re-parsing.</p>
 */
public class XPathContextManager {

	private static final String XPATH_EXPR_KEY = "org.eclipse.lemminx.xpath.expression";

	private final List<IXPathContextProvider> providers = new ArrayList<>();

	/**
	 * Registers a provider. Called by vocabulary-specific plugins at startup.
	 */
	/**
	 * Returns the {@code XPathContextManager} already registered in {@code registry},
	 * or creates and registers a new one if none exists yet. Plugins call this
	 * regardless of their startup order.
	 */
	public static XPathContextManager getOrCreate(XMLExtensionsRegistry registry) {
		XPathContextManager mgr = registry.getComponent(XPathContextManager.class);
		if (mgr == null) {
			mgr = new XPathContextManager();
			registry.registerComponent(mgr);
		}
		return mgr;
	}

	public void registerProvider(IXPathContextProvider provider) {
		providers.add(provider);
	}

	/**
	 * Returns the first registered provider that {@linkplain IXPathContextProvider#canProvide
	 * can handle} {@code attr}, or {@code null} if none can.
	 */
	public IXPathContextProvider getProvider(DOMAttr attr) {
		if (attr == null) {
			return null;
		}
		for (IXPathContextProvider p : providers) {
			if (p.canProvide(attr)) {
				return p;
			}
		}
		return null;
	}

	/**
	 * Returns the parsed {@link XPathExpression} for the XPath expression in
	 * {@code attr}'s value. The result is cached on the {@code DOMAttr} node
	 * so subsequent calls are free.
	 *
	 * @return the parsed expression, or {@code null} if the value range is invalid.
	 */
	public XPathExpression getXPathExpression(DOMAttr attr) {
		if (attr == null) {
			return null;
		}
		XPathExpression cached = (XPathExpression) attr.getUserData(XPATH_EXPR_KEY);
		if (cached != null) {
			return cached;
		}
		DOMRange valueRange = attr.getNodeAttrValue();
		if (valueRange == null) {
			return null;
		}
		DOMDocument xmlDoc = attr.getOwnerElement() != null ? attr.getOwnerElement().getOwnerDocument() : null;
		if (xmlDoc == null) {
			return null;
		}
		int valueStart = valueRange.getStart() + 1;
		int rawEnd = valueRange.getEnd();
		CharSequence docText = xmlDoc.getTextSequence();
		char lastChar = rawEnd > 0 && rawEnd <= docText.length() ? docText.charAt(rawEnd - 1) : 0;
		int valueEnd = (lastChar == '"' || lastChar == '\'') ? rawEnd - 1 : rawEnd;
		if (valueStart > valueEnd) {
			return null;
		}
		CharSequence xpathText = docText.subSequence(valueStart, valueEnd);
		XPathExpression expr = XPathParser.getInstance().parse(xpathText, valueStart);
		attr.setUserData(XPATH_EXPR_KEY, expr, null);
		return expr;
	}

	/**
	 * Pushes element names valid at the given XPath step into {@code collector}.
	 *
	 * @param xpathPrefix XPath text before the trigger {@code /}, e.g.
	 *                    {@code "lignes/ligne"} for {@code lignes/ligne/|}.
	 *                    Empty means root of the expression.
	 */
	public void collectElementNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector) {
		IXPathContextProvider provider = getProvider(attr);
		if (provider != null) {
			provider.collectElementNames(attr, xpathPrefix, collector);
		}
	}

	/**
	 * Pushes attribute names valid after {@code @} at the given XPath step into
	 * {@code collector}.
	 *
	 * @param xpathPrefix XPath text before the {@code @} trigger.
	 */
	public void collectAttributeNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector) {
		IXPathContextProvider provider = getProvider(attr);
		if (provider != null) {
			provider.collectAttributeNames(attr, xpathPrefix, collector);
		}
	}

	/**
	 * Pushes function valid at the given XPath step into {@code collector}.
	 *
	 * @param xpathPrefix XPath text before the trigger {@code /}, e.g.
	 *                    {@code "lignes/ligne"} for {@code lignes/ligne/|}.
	 *                    Empty means root of the expression.
	 */
	public void collectFunctions(DOMAttr attr, IXPathFunctionCollector collector) {
		IXPathContextProvider provider = getProvider(attr);
		if (provider != null) {
			provider.collectFunctions(attr, collector);
		}
	}

	/**
	 * Pushes variables valid at the given XPath step into {@code collector}.
	 */
	public void collectVariables(DOMAttr attr, IXPathVariableCollector collector) {
		IXPathContextProvider provider = getProvider(attr);
		if (provider != null) {
			provider.collectVariables(attr, collector);
		}
	}

	/**
	 * Pushes the declaration target(s) for the XPath step name at the cursor into
	 * {@code collector}. Used by go-to-definition (Ctrl+Click).
	 *
	 * @param xpathPrefix XPath path before the step under the cursor
	 * @param stepName    the name token at the cursor; prefixed with {@code $} for
	 *                    variable references
	 * @param isAttribute {@code true} when the cursor is on an attribute name
	 * @param collector   receives the {@link DOMRange} of the declaration target
	 */
	public void findDefinition(DOMAttr attr, String xpathPrefix, String stepName,
			boolean isAttribute, Consumer<DOMRange> collector) {
		IXPathContextProvider provider = getProvider(attr);
		if (provider != null) {
			provider.findDefinition(attr, xpathPrefix, stepName, isAttribute, collector);
		}
	}

	/**
	 * Returns hover documentation for the XPath step name at the cursor, or
	 * {@code null} if the provider cannot supply documentation for it.
	 */
	public String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute) {
		return getStepHover(attr, xpathPrefix, stepName, isAttribute, false);
	}
	
	/**
	 * Returns hover documentation for the XPath step name at the cursor, or
	 * {@code null} if the provider cannot supply documentation for it.
	 * 
	 * @param attr the attribute containing the XPath expression
	 * @param xpathPrefix the XPath prefix before the step
	 * @param stepName the step name at the cursor
	 * @param isAttribute true if the step is an attribute
	 * @param markdown true if markdown formatting is supported
	 * @return hover documentation or null
	 */
	public String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute, boolean markdown) {
		IXPathContextProvider provider = getProvider(attr);
		return provider != null ? provider.getStepHover(attr, xpathPrefix, stepName, isAttribute, markdown) : null;
	}
}
