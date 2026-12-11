/*******************************************************************************
* Copyright (c) 2026 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.extensions.xsd.contentmodel;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.Vector;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.xerces.impl.xs.XMLSchemaValidator;
import org.apache.xerces.impl.xs.XSElementDecl;
import org.apache.xerces.util.NamespaceSupport;
import org.apache.xerces.util.XMLAttributesImpl;
import org.apache.xerces.xni.NamespaceContext;
import org.apache.xerces.xni.QName;
import org.apache.xerces.xni.XMLAttributes;
import org.apache.xerces.xs.XSElementDeclaration;
import org.apache.xerces.xs.XSTypeDefinition;
import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.utils.StringUtils;

/**
 * Finds the type that the xs:alternative of an element declaration select for
 * an element (XML Schema 1.1).
 */
class XSDTypeAlternativeResolver {

	private static final Logger LOGGER = Logger.getLogger(XSDTypeAlternativeResolver.class.getName());

	// The type alternatives are only in the XML Schema processors that support
	// XML Schema 1.1, like xmlschema11-parser: Xerces-J 2.12.2 doesn't have them

	private static final Method GET_TYPE_ALTERNATIVES = findMethod(XSElementDecl.class.getName(),
			"getTypeAlternatives");

	private static final Method GET_TYPE_ALTERNATIVE = findMethod(
			"org.apache.xerces.impl.xs.XSDTypeAlternativeValidator", "getTypeAlternative", XSElementDecl.class,
			QName.class, XMLAttributes.class, Vector.class, NamespaceContext.class, String.class);

	private static final Method GET_TYPE_DEFINITION = findMethod("org.apache.xerces.xs.XSTypeAlternative",
			"getTypeDefinition");

	private static final Object EVALUATOR = createEvaluator();

	private XSDTypeAlternativeResolver() {
	}

	/**
	 * Returns the type that the type alternatives of the given declaration select
	 * for the given element, like the validator does.
	 *
	 * @param declaration the declaration of the element.
	 * @param element     the element.
	 * @return the selected type, or null if the declaration has no type
	 *         alternatives.
	 */
	static XSTypeDefinition findType(XSElementDeclaration declaration, DOMElement element) {
		if (EVALUATOR == null || !(declaration instanceof XSElementDecl)) {
			return null;
		}
		try {
			if (GET_TYPE_ALTERNATIVES.invoke(declaration) == null) {
				return null;
			}
			Object alternative;
			// The tests evaluated by the full XPath 2.0 engine keep the state of
			// their evaluation
			synchronized (XSDTypeAlternativeResolver.class) {
				alternative = GET_TYPE_ALTERNATIVE.invoke(EVALUATOR, declaration, createQName(element),
						createAttributes(element), new Vector<>(), createNamespaceContext(element),
						element.getOwnerDocument().getDocumentURI());
			}
			return alternative != null ? (XSTypeDefinition) GET_TYPE_DEFINITION.invoke(alternative) : null;
		} catch (ReflectiveOperationException | RuntimeException e) {
			LOGGER.log(Level.WARNING, "Error while evaluating the type alternatives of '" + declaration.getName() + "'",
					e);
			return null;
		}
	}

	private static QName createQName(DOMElement element) {
		return new QName(intern(element.getPrefix()), intern(element.getLocalName()), intern(element.getTagName()),
				intern(element.getNamespaceURI()));
	}

	private static XMLAttributes createAttributes(DOMElement element) {
		XMLAttributesImpl attributes = new XMLAttributesImpl();
		if (element.hasAttributes()) {
			for (DOMAttr attr : element.getAttributeNodes()) {
				String name = attr.getName();
				// The namespace declarations are not attributes for XPath
				if (name == null || isNamespaceDeclaration(attr)) {
					continue;
				}
				String prefix = attr.getPrefix();
				// DOMAttr gives the default namespace to the attributes without prefix
				String namespace = prefix != null ? element.getNamespaceURI(prefix) : null;
				String value = attr.getValue();
				// An attribute that is being typed has no value yet
				attributes.addAttribute(new QName(intern(prefix), intern(attr.getLocalName()), intern(name),
						intern(namespace)), "CDATA", value != null ? value : "");
			}
		}
		return attributes;
	}

	private static NamespaceContext createNamespaceContext(DOMElement element) {
		NamespaceSupport namespaces = new NamespaceSupport();
		Set<String> prefixes = new HashSet<>();
		for (DOMNode node = element; node != null; node = node.getParentNode()) {
			if (!node.isElement() || !node.hasAttributes()) {
				continue;
			}
			for (DOMAttr attr : node.getAttributeNodes()) {
				if (attr.getName() == null || !isNamespaceDeclaration(attr)) {
					continue;
				}
				String prefix = attr.isDefaultXmlns() ? "" : attr.extractPrefixFromXmlns();
				// The innermost declaration of a prefix wins
				if (prefixes.add(prefix)) {
					namespaces.declarePrefix(prefix.intern(), intern(attr.getValue()));
				}
			}
		}
		return namespaces;
	}

	private static boolean isNamespaceDeclaration(DOMAttr attr) {
		return attr.isDefaultXmlns() || attr.isNoDefaultXmlns();
	}

	// Xerces compares the names by identity
	private static String intern(String value) {
		return StringUtils.isEmpty(value) ? null : value.intern();
	}

	private static Object createEvaluator() {
		if (GET_TYPE_ALTERNATIVES == null || GET_TYPE_ALTERNATIVE == null || GET_TYPE_DEFINITION == null) {
			return null;
		}
		try {
			// The validator is used only for the inherited attributes, which are not
			// supported here
			return GET_TYPE_ALTERNATIVE.getDeclaringClass().getConstructor(XMLSchemaValidator.class)
					.newInstance((Object) null);
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	private static Method findMethod(String className, String name, Class<?>... parameterTypes) {
		try {
			return Class.forName(className).getMethod(name, parameterTypes);
		} catch (ClassNotFoundException | NoSuchMethodException e) {
			return null;
		}
	}
}
