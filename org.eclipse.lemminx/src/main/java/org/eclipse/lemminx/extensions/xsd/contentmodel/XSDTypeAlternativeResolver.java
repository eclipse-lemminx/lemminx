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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.Vector;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.xerces.impl.xs.XMLSchemaValidator;
import org.apache.xerces.impl.xs.XSElementDecl;
import org.apache.xerces.util.NamespaceSupport;
import org.apache.xerces.util.XMLAttributesImpl;
import org.apache.xerces.xni.NamespaceContext;
import org.apache.xerces.xni.QName;
import org.apache.xerces.xni.XMLAttributes;
import org.apache.xerces.xs.XSAttributeDeclaration;
import org.apache.xerces.xs.XSAttributeUse;
import org.apache.xerces.xs.XSComplexTypeDefinition;
import org.apache.xerces.xs.XSConstants;
import org.apache.xerces.xs.XSElementDeclaration;
import org.apache.xerces.xs.XSObjectList;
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

	private static final Method GET_TEST_STR = findMethod("org.apache.xerces.xs.XSTypeAlternative", "getTestStr");

	private static final Method GET_INHERITABLE = findMethod("org.apache.xerces.xs.XSAttributeUse", "getInheritable");

	private static final Object EVALUATOR = createEvaluator();

	private static final String ANY_NAME = "*";

	private static final String NC_NAME = "[\\p{L}_][\\p{L}\\p{N}._-]*";

	private static final Pattern STRING_LITERAL = Pattern.compile("\"[^\"]*\"|'[^']*'");

	// @name and attribute::name, with an optional prefix
	private static final Pattern ATTRIBUTE_STEP = Pattern.compile("(?:@|\\battribute\\s*::)\\s*(?:(?:\\*|" + NC_NAME
			+ ")\\s*:\\s*)?(\\*|" + NC_NAME + ")");

	private XSDTypeAlternativeResolver() {
	}

	/**
	 * Returns the type that the type alternatives of the given declaration select
	 * for the given element, like the validator does.
	 *
	 * @param declaration          the declaration of the element.
	 * @param element              the element.
	 * @param ancestorDeclarations the declarations of the ancestors of the
	 *                             element: the element inherits their inheritable
	 *                             attributes.
	 * @return the selected type, or null if the declaration has no type
	 *         alternatives.
	 */
	static XSTypeDefinition findType(XSElementDeclaration declaration, DOMElement element,
			Map<DOMElement, XSElementDeclaration> ancestorDeclarations) {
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
						createAttributes(element, ancestorDeclarations), new Vector<>(),
						createNamespaceContext(element),
						element.getOwnerDocument().getDocumentURI());
			}
			return alternative != null ? (XSTypeDefinition) GET_TYPE_DEFINITION.invoke(alternative) : null;
		} catch (ReflectiveOperationException | RuntimeException e) {
			LOGGER.log(Level.WARNING, "Error while evaluating the type alternatives of '" + declaration.getName() + "'",
					e);
			return null;
		}
	}

	/**
	 * Returns true if the given declaration has type alternatives.
	 */
	static boolean hasTypeAlternatives(XSElementDeclaration declaration) {
		if (EVALUATOR == null || !(declaration instanceof XSElementDecl)) {
			return false;
		}
		try {
			return GET_TYPE_ALTERNATIVES.invoke(declaration) != null;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}

	/**
	 * Returns the attributes that can select a type alternative of the given
	 * declaration: the ones that the tests of its type alternatives refer to.
	 *
	 * @param declaration the declaration of the element.
	 * @return the attributes, as declared by the types that the element can have.
	 */
	static Collection<XSAttributeUse> findSelectorAttributes(XSElementDeclaration declaration) {
		if (EVALUATOR == null || GET_TEST_STR == null || !(declaration instanceof XSElementDecl)) {
			return Collections.emptyList();
		}
		try {
			Object[] alternatives = (Object[]) GET_TYPE_ALTERNATIVES.invoke(declaration);
			if (alternatives == null) {
				return Collections.emptyList();
			}
			Set<String> names = new HashSet<>();
			Set<XSTypeDefinition> types = new LinkedHashSet<>();
			types.add(declaration.getTypeDefinition());
			for (Object alternative : alternatives) {
				types.add((XSTypeDefinition) GET_TYPE_DEFINITION.invoke(alternative));
				collectAttributeNames((String) GET_TEST_STR.invoke(alternative), names);
			}
			Collection<XSAttributeUse> attributes = new ArrayList<>();
			for (XSTypeDefinition type : types) {
				if (type == null || type.getTypeCategory() != XSTypeDefinition.COMPLEX_TYPE) {
					continue;
				}
				XSObjectList attributeUses = ((XSComplexTypeDefinition) type).getAttributeUses();
				for (int i = 0; i < attributeUses.getLength(); i++) {
					XSAttributeUse attributeUse = (XSAttributeUse) attributeUses.item(i);
					if (names.contains(ANY_NAME) || names.contains(attributeUse.getAttrDeclaration().getName())) {
						attributes.add(attributeUse);
					}
				}
			}
			return attributes;
		} catch (ReflectiveOperationException | RuntimeException e) {
			LOGGER.log(Level.WARNING, "Error while reading the type alternatives of '" + declaration.getName() + "'",
					e);
			return Collections.emptyList();
		}
	}

	// The prefixes are ignored: the attributes are matched by local name
	private static void collectAttributeNames(String test, Set<String> names) {
		if (test == null) {
			return;
		}
		Matcher matcher = ATTRIBUTE_STEP.matcher(STRING_LITERAL.matcher(test).replaceAll("''"));
		while (matcher.find()) {
			names.add(matcher.group(1));
		}
	}

	private static QName createQName(DOMElement element) {
		return new QName(intern(element.getPrefix()), intern(element.getLocalName()), intern(element.getTagName()),
				intern(element.getNamespaceURI()));
	}

	private static XMLAttributes createAttributes(DOMElement element,
			Map<DOMElement, XSElementDeclaration> ancestorDeclarations) throws ReflectiveOperationException {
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
		// The nearest ancestor wins
		for (DOMElement ancestor = element.getParentElement(); ancestor != null; ancestor = ancestor
				.getParentElement()) {
			XSElementDeclaration declaration = ancestorDeclarations.get(ancestor);
			if (declaration != null) {
				addInheritableAttributes(declaration, ancestor, attributes);
			}
		}
		return attributes;
	}

	// Like the validator, which reads them from the declared type of the ancestor
	private static void addInheritableAttributes(XSElementDeclaration declaration, DOMElement element,
			XMLAttributesImpl attributes) throws ReflectiveOperationException {
		XSTypeDefinition type = declaration.getTypeDefinition();
		if (GET_INHERITABLE == null || type == null || type.getTypeCategory() != XSTypeDefinition.COMPLEX_TYPE) {
			return;
		}
		XSObjectList attributeUses = ((XSComplexTypeDefinition) type).getAttributeUses();
		for (int i = 0; i < attributeUses.getLength(); i++) {
			XSAttributeUse attributeUse = (XSAttributeUse) attributeUses.item(i);
			if (!Boolean.TRUE.equals(GET_INHERITABLE.invoke(attributeUse))) {
				continue;
			}
			XSAttributeDeclaration attribute = attributeUse.getAttrDeclaration();
			String name = intern(attribute.getName());
			String namespace = intern(attribute.getNamespace());
			if (attributes.getIndex(namespace, name) != -1) {
				continue;
			}
			String value = getAttributeValue(element, name, namespace);
			if (value == null) {
				value = getDefaultValue(attributeUse);
			}
			if (value != null) {
				attributes.addAttribute(new QName(null, name, name, namespace), "CDATA", value);
			}
		}
	}

	private static String getAttributeValue(DOMElement element, String localName, String namespace) {
		if (!element.hasAttributes()) {
			return null;
		}
		for (DOMAttr attr : element.getAttributeNodes()) {
			if (attr.getName() == null || isNamespaceDeclaration(attr) || !localName.equals(attr.getLocalName())) {
				continue;
			}
			String prefix = attr.getPrefix();
			if (namespace == intern(prefix != null ? element.getNamespaceURI(prefix) : null)) {
				return attr.getValue();
			}
		}
		return null;
	}

	private static String getDefaultValue(XSAttributeUse attributeUse) {
		if (attributeUse.getConstraintType() != XSConstants.VC_NONE) {
			return attributeUse.getConstraintValue();
		}
		XSAttributeDeclaration attribute = attributeUse.getAttrDeclaration();
		return attribute.getConstraintType() != XSConstants.VC_NONE ? attribute.getConstraintValue() : null;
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
			// The validator is used only for the inherited attributes, which are passed
			// with the other ones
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
