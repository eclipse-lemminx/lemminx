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
package org.eclipse.lemminx.extensions.xsd.xpath;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.xpath.IXPathContextProvider;
import org.eclipse.lemminx.xpath.XPathVersion;

/**
 * {@link IXPathContextProvider} for XSD 1.1 XPath expressions.
 *
 * <p>Recognises XPath-valued attributes on XSD elements (xs:assert/@test,
 * xs:alternative/@test, xs:selector/@xpath, xs:field/@xpath) and provides
 * element/attribute name completions by traversing the XSD type hierarchy.</p>
 *
 * <p>The {@code xpathPrefix} parameter is used to follow path steps through
 * the schema: for {@code "lignes/ligne/|"} it navigates from the root
 * complexType into the type of {@code lignes}, then into the type of
 * {@code ligne}, and collects that type's children.</p>
 *
 * <p>XSD 1.1 formally specifies an XPath 2.0 subset, but modern implementations
 * also expose XPath 3.1 built-in functions (math:, map:, array:), so
 * {@link #getXPathVersion} returns {@link XPathVersion#XPath_3_1} to offer
 * the full function catalog in completion and hover.</p>
 */
public class XSDXPathContextProvider implements IXPathContextProvider {

	private static final String XS_NAMESPACE = "http://www.w3.org/2001/XMLSchema";

	@Override
	public boolean canProvide(DOMAttr attr) {
		if (attr == null) {
			return false;
		}
		String localName = attr.getLocalName();
		if (localName == null) {
			return false;
		}
		DOMElement owner = attr.getOwnerElement();
		if (owner == null) {
			return false;
		}
		String ns = owner.getNamespaceURI();
		if (!XS_NAMESPACE.equals(ns)) {
			return false;
		}
		switch (localName) {
			case "test":  // xs:assert/@test, xs:alternative/@test
			case "xpath": // xs:selector/@xpath, xs:field/@xpath
				return true;
			default:
				return false;
		}
	}

	@Override
	public XPathVersion getXPathVersion(DOMAttr attr) {
		// XSD 1.1 validator (xmlschema11-parser) evaluates the expressions
		// with https://github.com/xmlschema11/xpath20
		return XPathVersion.XPath_2_0;
	}

	@Override
	public void collectElementNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector) {
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext != null) {
			collectDeclaredElementNames(typeContext, collector, new HashSet<>());
		}
	}

	@Override
	public void collectAttributeNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector) {
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext != null) {
			collectDeclaredAttributeNames(typeContext, collector);
		}
	}

	@Override
	public String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute) {
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext == null) {
			return null;
		}
		DOMElement decl = isAttribute
				? findAttributeDecl(typeContext, stepName)
				: findChildElement(typeContext, stepName);
		if (decl == null) {
			return null;
		}
		return formatDeclHover(decl, isAttribute);
	}

	private static String formatDeclHover(DOMElement decl, boolean isAttribute) {
		String name = decl.getAttribute("name");
		if (name == null) {
			return null;
		}
		StringBuilder sb = new StringBuilder();
		sb.append("**").append(isAttribute ? "@" : "").append(name).append("**");
		String type = decl.getAttribute("type");
		if (type != null && !type.isEmpty()) {
			sb.append("  `").append(type).append("`");
		}
		String doc = extractAnnotationDoc(decl);
		if (doc != null && !doc.isBlank()) {
			sb.append("\n\n").append(doc.strip());
		}
		return sb.toString();
	}

	private static String extractAnnotationDoc(DOMElement decl) {
		List<DOMNode> children = decl.getChildren();
		if (children == null) {
			return null;
		}
		for (DOMNode child : children) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			if ("annotation".equals(elem.getLocalName())) {
				List<DOMNode> annChildren = elem.getChildren();
				if (annChildren == null) {
					continue;
				}
				for (DOMNode annChild : annChildren) {
					if (!annChild.isElement()) {
						continue;
					}
					DOMElement annElem = (DOMElement) annChild;
					if ("documentation".equals(annElem.getLocalName())) {
						return annElem.getTextContent();
					}
				}
			}
		}
		return null;
	}

	@Override
	public void findDefinition(DOMAttr attr, String xpathPrefix, String stepName,
			boolean isAttribute, Consumer<DOMRange> collector) {
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext == null) {
			return;
		}
		DOMElement decl = isAttribute ? findAttributeDecl(typeContext, stepName)
				: findChildElement(typeContext, stepName);
		if (decl == null) {
			return;
		}
		DOMAttr nameAttr = decl.getAttributeNode("name");
		if (nameAttr != null) {
			DOMRange nameValue = nameAttr.getNodeAttrValue();
			if (nameValue != null) {
				collector.accept(nameValue);
			}
		}
	}

	/**
	 * Finds {@code xs:attribute} with the given {@code name} as a direct child
	 * of {@code typeContext}.
	 */
	private static DOMElement findAttributeDecl(DOMElement typeContext, String name) {
		return findAttributeDeclIn(typeContext, name, new HashSet<>());
	}

	private static DOMElement findAttributeDeclIn(DOMNode node, String name, Set<DOMNode> visited) {
		if (!visited.add(node)) {
			return null;
		}
		List<DOMNode> children = node.getChildren();
		if (children == null) {
			return null;
		}
		for (DOMNode child : children) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			String local = elem.getLocalName();
			if ("attribute".equals(local)) {
				// Check both name and ref attributes
				if (name.equals(elem.getAttribute("name"))) {
					return elem;
				}
				// If ref attribute exists, resolve it to the actual declaration
				String ref = elem.getAttribute("ref");
				if (ref != null && !ref.isEmpty() && name.equals(stripNamespacePrefix(ref))) {
					DOMElement resolved = resolveAttributeRef(elem, ref);
					if (resolved != null) {
						return resolved;
					}
				}
			} else if ("attributeGroup".equals(local)) {
				// Handle xs:attributeGroup reference — resolve to the actual declaration
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = findAttributeGroupByName(elem.getOwnerDocument(), stripNamespacePrefix(groupRef));
					if (groupDecl != null) {
						DOMElement found = findAttributeDeclIn(groupDecl, name, visited);
						if (found != null) {
							return found;
						}
					}
				}
			}
		}
		return null;
	}

	/**
	 * Resolves an xs:attribute ref to its global declaration.
	 */
	private static DOMElement resolveAttributeRef(DOMElement refElement, String ref) {
		DOMDocument doc = refElement.getOwnerDocument();
		if (doc == null) {
			return null;
		}
		String localName = stripNamespacePrefix(ref);
		return findGlobalAttribute(doc.getDocumentElement(), localName);
	}

	/**
	 * Finds a global xs:attribute declaration by name.
	 */
	private static DOMElement findGlobalAttribute(DOMElement schema, String name) {
		List<DOMNode> children = schema.getChildren();
		if (children == null) {
			return null;
		}
		for (DOMNode child : children) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			if ("attribute".equals(elem.getLocalName()) && name.equals(elem.getAttribute("name"))) {
				return elem;
			}
		}
		return null;
	}

	/**
	 * Finds a global xs:attributeGroup declaration by name.
	 */
	private static DOMElement findAttributeGroupByName(DOMDocument doc, String name) {
		if (doc == null) {
			return null;
		}
		return findAttributeGroupByNameIn(doc.getDocumentElement(), name, new HashSet<>());
	}

	private static DOMElement findAttributeGroupByNameIn(DOMNode node, String name, Set<DOMNode> visited) {
		if (node == null || !visited.add(node)) {
			return null;
		}
		if (node.isElement()) {
			DOMElement elem = (DOMElement) node;
			if ("attributeGroup".equals(elem.getLocalName()) && name.equals(elem.getAttribute("name"))) {
				return elem;
			}
		}
		List<DOMNode> children = node.getChildren();
		if (children != null) {
			for (DOMNode child : children) {
				DOMElement found = findAttributeGroupByNameIn(child, name, visited);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	/**
	 * Splits an XPath path string on {@code /} separators, skipping separators
	 * that appear inside predicate brackets or quoted string literals.
	 * Example: {@code "items[x/y='z']/item"} → {@code ["items[x/y='z']", "item"]}.
	 */
	private static String[] splitPathSteps(String path) {
		if (path == null || path.isEmpty()) {
			return new String[0];
		}
		java.util.List<String> steps = new java.util.ArrayList<>();
		StringBuilder current = new StringBuilder();
		int depth = 0;
		char inQuote = 0;
		for (int i = 0; i < path.length(); i++) {
			char c = path.charAt(i);
			if (inQuote != 0) {
				current.append(c);
				if (c == inQuote) {
					inQuote = 0;
				}
			} else if (c == '\'' || c == '"') {
				current.append(c);
				inQuote = c;
			} else if (c == '[') {
				current.append(c);
				depth++;
			} else if (c == ']') {
				current.append(c);
				if (depth > 0) {
					depth--;
				}
			} else if (c == '/' && depth == 0) {
				steps.add(current.toString());
				current.setLength(0);
			} else {
				current.append(c);
			}
		}
		steps.add(current.toString());
		return steps.toArray(new String[0]);
	}

	/**
	 * Resolves the XSD complexType that is the XPath evaluation context at the
	 * end of {@code xpathPrefix}.
	 *
	 * <p>Starts from the complexType that owns the XPath attribute, then follows
	 * each step name in {@code xpathPrefix} through the schema type hierarchy.</p>
	 */
	private static DOMElement resolveTypeContext(DOMAttr attr, String xpathPrefix) {
		DOMElement rootType = findTypeContextByAttributeKind(attr);
		if (rootType == null) {
			return null;
		}
		if (xpathPrefix == null || xpathPrefix.isEmpty()) {
			return rootType;
		}
		// Split on '/' respecting predicates/quotes, then follow each step
		String[] steps = splitPathSteps(xpathPrefix);
		DOMElement current = rootType;
		DOMDocument doc = attr.getOwnerElement().getOwnerDocument();
		for (String step : steps) {
			step = step.trim();
			if (step.isEmpty() || step.startsWith("@")) {
				continue;
			}
			if (step.equals(".")) {
				continue; // self step — keep current context
			}
			if (step.startsWith("*")) {
				return null; // wildcard — child type is indeterminate
			}
			// Axes like "child::", "ancestor::" — skip the axis, keep the name
			int colonColon = step.indexOf("::");
			if (colonColon >= 0) {
				step = step.substring(colonColon + 2).trim();
			}
			if (step.isEmpty() || step.equals(".")) {
				continue;
			}
			if (step.startsWith("*")) {
				return null; // wildcard after axis strip
			}
			// Strip predicates like items[1] → items before schema lookup
			step = stripPredicates(step);
			if (step.isEmpty()) {
				continue;
			}
			DOMElement xsElement = findChildElement(current, step);
			if (xsElement == null) {
				// Element not declared in the type — keep the current context so that
				// partially-typed paths still offer completions (e.g. unknownStep/|).
				break;
			}
			DOMElement nextType = resolveElementType(xsElement, doc);
			if (nextType == null) {
				// Element is declared but has a simple type (leaf) or an unresolvable type —
				// it has no children, so return null to suppress completions.
				return null;
			}
			current = nextType;
		}
		return current;
	}

	/**
	 * Resolves the XPath evaluation context based on the attribute kind:
	 * <ul>
	 *   <li>xs:assert/@test, xs:alternative/@test: complexType containing the attribute</li>
	 *   <li>xs:selector/@xpath: type of the element that contains the selector's xs:key/xs:unique/xs:keyref parent</li>
	 *   <li>xs:field/@xpath: result type from evaluating the sibling selector/@xpath</li>
	 * </ul>
	 */
	private static DOMElement findTypeContextByAttributeKind(DOMAttr attr) {
		if (attr == null) {
			return null;
		}
		String attrLocal = attr.getLocalName();
		DOMElement attrOwner = attr.getOwnerElement();
		if (attrOwner == null) {
			return null;
		}

		if ("xpath".equals(attrLocal)) {
			String ownerLocal = attrOwner.getLocalName();
			if ("selector".equals(ownerLocal)) {
				return findTypeContextForSelector(attrOwner);
			} else if ("field".equals(ownerLocal)) {
				return findTypeContextForField(attrOwner);
			}
		}
		// xs:assert/@test, xs:alternative/@test, and others: use standard context
		return findTypeContextStandard(attrOwner);
	}

	/**
	 * For xs:selector/@xpath: resolve from the containing element's type.
	 * The selector is inside xs:key/xs:unique/xs:keyref, which is inside xs:element.
	 */
	private static DOMElement findTypeContextForSelector(DOMElement selectorElem) {
		DOMElement keyRef = selectorElem.getParentElement(); // xs:key/xs:unique/xs:keyref
		if (keyRef == null) {
			return null;
		}
		DOMElement parent = keyRef.getParentElement();
		if (parent == null) {
			return null;
		}
		String local = parent.getLocalName();
		if ("element".equals(local)) {
			// Key on an element — resolve the element's type
			return resolveElementType(parent, parent.getOwnerDocument());
		} else if ("complexType".equals(local)) {
			// Key on a complexType — the type itself is the context
			return parent;
		}
		return null;
	}

	/**
	 * For xs:field/@xpath: resolve from the selector's result context.
	 * The field is inside xs:key/xs:unique/xs:keyref alongside xs:selector.
	 * First find the sibling selector, evaluate its context, then use that as the base for the field.
	 */
	private static DOMElement findTypeContextForField(DOMElement fieldElem) {
		DOMElement keyRef = fieldElem.getParentElement(); // xs:key/xs:unique/xs:keyref
		if (keyRef == null) {
			return null;
		}
		// Find the sibling xs:selector
		DOMElement selector = null;
		List<DOMNode> children = keyRef.getChildren();
		if (children != null) {
			for (DOMNode child : children) {
				if (child.isElement() && "selector".equals(((DOMElement) child).getLocalName())) {
					selector = (DOMElement) child;
					break;
				}
			}
		}
		if (selector == null) {
			return null;
		}
		// Get the selector's xpath attribute
		String selectorXpath = selector.getAttribute("xpath");
		if (selectorXpath == null || selectorXpath.isEmpty()) {
			return null;
		}
		// Resolve the selector's context (which is the element's type)
		DOMElement elementType = findTypeContextForSelector(selector);
		if (elementType == null) {
			return null;
		}
		// Now evaluate the selector's xpath within that context to get the field context
		return resolveTypeContextFromElements(elementType, selectorXpath, fieldElem.getOwnerDocument());
	}

	/**
	 * Evaluates an XPath within a complexType context (used for field context resolution).
	 * Similar to resolveTypeContext but doesn't strip predicates for the final result.
	 */
	private static DOMElement resolveTypeContextFromElements(DOMElement contextType, String xpath, DOMDocument doc) {
		if (contextType == null || xpath == null || xpath.isEmpty()) {
			return contextType;
		}
		String[] steps = splitPathSteps(xpath);
		DOMElement current = contextType;
		for (String step : steps) {
			step = step.trim();
			if (step.isEmpty() || step.startsWith("@")) {
				continue;
			}
			if (step.equals(".")) {
				continue;
			}
			if (step.startsWith("*")) {
				return null;
			}
			int colonColon = step.indexOf("::");
			if (colonColon >= 0) {
				step = step.substring(colonColon + 2).trim();
			}
			if (step.isEmpty() || step.equals(".")) {
				continue;
			}
			if (step.startsWith("*")) {
				return null;
			}
			step = stripPredicates(step);
			if (step.isEmpty()) {
				continue;
			}
			DOMElement xsElement = findChildElement(current, step);
			if (xsElement == null) {
				break;
			}
			DOMElement nextType = resolveElementType(xsElement, doc);
			if (nextType == null) {
				return null;
			}
			current = nextType;
		}
		return current;
	}

	/**
	 * Standard type context resolution for xs:assert/@test, xs:alternative/@test, etc.
	 * Walks up to the enclosing complexType.
	 */
	private static DOMElement findTypeContextStandard(DOMElement element) {
		if (element == null) {
			return null;
		}
		DOMElement parent = element.getParentElement();
		if (parent == null) {
			return null;
		}
		String local = parent.getLocalName();
		if ("complexType".equals(local)) {
			return parent;
		}
		if ("sequence".equals(local) || "choice".equals(local) || "all".equals(local)) {
			return parent.getParentElement();
		}
		return parent;
	}

	/**
	 * Finds the {@code xs:element} with the given {@code name} inside {@code type},
	 * recursing into compositors (sequence, choice, all, group).
	 */
	private static DOMElement findChildElement(DOMElement type, String name) {
		return findChildElementIn(type, name, new HashSet<>());
	}

	private static DOMElement findChildElementIn(DOMNode node, String name, Set<DOMNode> visited) {
		if (!visited.add(node)) {
			return null;
		}
		List<DOMNode> children = node.getChildren();
		if (children == null) {
			return null;
		}
		for (DOMNode child : children) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			String local = elem.getLocalName();
			if ("element".equals(local)) {
				// Check both name attribute and ref attribute
				if (name.equals(elem.getAttribute("name"))) {
					return elem;
				}
				// If ref attribute exists, resolve it to the actual declaration
				String ref = elem.getAttribute("ref");
				if (ref != null && !ref.isEmpty() && name.equals(stripNamespacePrefix(ref))) {
					DOMElement resolved = resolveElementRef(elem, ref);
					if (resolved != null) {
						return resolved;
					}
				}
			} else if ("sequence".equals(local) || "choice".equals(local)
					|| "all".equals(local) || "group".equals(local)) {
				DOMElement found = findChildElementIn(elem, name, visited);
				if (found != null) {
					return found;
				}
			} else if ("group".equals(local)) {
				// Handle xs:group reference — resolve to the actual group declaration
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = findGroupByName(elem.getOwnerDocument(), stripNamespacePrefix(groupRef));
					if (groupDecl != null) {
						DOMElement found = findChildElementIn(groupDecl, name, visited);
						if (found != null) {
							return found;
						}
					}
				}
			}
		}
		return null;
	}

	/**
	 * Resolves an xs:element ref to its global declaration.
	 */
	private static DOMElement resolveElementRef(DOMElement refElement, String ref) {
		DOMDocument doc = refElement.getOwnerDocument();
		if (doc == null) {
			return null;
		}
		String localName = stripNamespacePrefix(ref);
		return findGlobalElement(doc.getDocumentElement(), localName);
	}

	/**
	 * Finds a global xs:group declaration by name.
	 */
	private static DOMElement findGroupByName(DOMDocument doc, String name) {
		if (doc == null) {
			return null;
		}
		return findGroupByNameIn(doc.getDocumentElement(), name, new HashSet<>());
	}

	private static DOMElement findGroupByNameIn(DOMNode node, String name, Set<DOMNode> visited) {
		if (node == null || !visited.add(node)) {
			return null;
		}
		if (node.isElement()) {
			DOMElement elem = (DOMElement) node;
			if ("group".equals(elem.getLocalName()) && name.equals(elem.getAttribute("name"))) {
				return elem;
			}
		}
		List<DOMNode> children = node.getChildren();
		if (children != null) {
			for (DOMNode child : children) {
				DOMElement found = findGroupByNameIn(child, name, visited);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	/**
	 * Strips namespace prefix from a QName (e.g., "ns:item" → "item").
	 */
	private static String stripNamespacePrefix(String qname) {
		if (qname == null) {
			return null;
		}
		int colon = qname.indexOf(':');
		return colon >= 0 ? qname.substring(colon + 1) : qname;
	}

	/**
	 * Resolves the complexType for a given {@code xs:element} declaration.
	 *
	 * <ul>
	 *   <li>If the element has a {@code type="TypeName"} attribute, looks up
	 *       {@code xs:complexType name="TypeName"} in the document.</li>
	 *   <li>Otherwise looks for an inline {@code xs:complexType} child.</li>
	 * </ul>
	 */
	private static DOMElement resolveElementType(DOMElement xsElement, DOMDocument doc) {
		String typeName = xsElement.getAttribute("type");
		if (typeName != null && !typeName.isEmpty()) {
			// Strip namespace prefix if present (e.g. "tns:Adresse" → "Adresse")
			int colon = typeName.indexOf(':');
			String localTypeName = colon >= 0 ? typeName.substring(colon + 1) : typeName;
			return findComplexTypeByName(doc, localTypeName);
		}
		// Inline complexType
		List<DOMNode> children = xsElement.getChildren();
		if (children == null) {
			return null;
		}
		for (DOMNode child : children) {
			if (child.isElement() && "complexType".equals(((DOMElement) child).getLocalName())) {
				return (DOMElement) child;
			}
		}
		return null;
	}

	/**
	 * Finds {@code <xs:complexType name="name">} anywhere in the document.
	 */
	private static DOMElement findComplexTypeByName(DOMDocument doc, String name) {
		return findComplexTypeByNameIn(doc, name, new HashSet<>());
	}

	private static DOMElement findComplexTypeByNameIn(DOMNode node, String name, Set<DOMNode> visited) {
		if (!visited.add(node)) {
			return null;
		}
		List<DOMNode> children = node.getChildren();
		if (children == null) {
			return null;
		}
		for (DOMNode child : children) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			if ("complexType".equals(elem.getLocalName()) && name.equals(elem.getAttribute("name"))) {
				return elem;
			}
			DOMElement found = findComplexTypeByNameIn(elem, name, visited);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	/**
	 * Pushes {@code xs:element/@name} values from {@code node}'s subtree into
	 * {@code collector}, recursing into compositors and resolving references.
	 */
	private static void collectDeclaredElementNames(DOMNode node, Consumer<String> collector, Set<DOMNode> visited) {
		if (!visited.add(node)) {
			return;
		}
		List<DOMNode> children = node.getChildren();
		if (children == null) {
			return;
		}
		for (DOMNode child : children) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			String local = elem.getLocalName();
			if ("element".equals(local)) {
				// Collect name attribute
				String name = elem.getAttribute("name");
				if (name != null && !name.isEmpty()) {
					collector.accept(name);
				}
				// If element has a ref, resolve it and collect from its declaration
				String ref = elem.getAttribute("ref");
				if (ref != null && !ref.isEmpty()) {
					DOMElement refDecl = resolveElementRef(elem, ref);
					if (refDecl != null) {
						collectDeclaredElementNames(refDecl, collector, visited);
					}
				}
			} else if ("sequence".equals(local) || "choice".equals(local)
					|| "all".equals(local)) {
				collectDeclaredElementNames(elem, collector, visited);
			} else if ("group".equals(local)) {
				// Handle xs:group — resolve ref if present
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = findGroupByName(elem.getOwnerDocument(), stripNamespacePrefix(groupRef));
					if (groupDecl != null) {
						collectDeclaredElementNames(groupDecl, collector, visited);
					}
				} else {
					// Named group — traverse its children
					collectDeclaredElementNames(elem, collector, visited);
				}
			}
		}
	}

	/**
	 * Pushes {@code xs:attribute/@name} values from {@code node} into {@code collector},
	 * resolving references and attributeGroup references.
	 */
	private static void collectDeclaredAttributeNames(DOMNode node, Consumer<String> collector) {
		collectDeclaredAttributeNamesInto(node, collector, new HashSet<>());
	}

	private static void collectDeclaredAttributeNamesInto(DOMNode node, Consumer<String> collector, Set<DOMNode> visited) {
		if (!visited.add(node)) {
			return;
		}
		List<DOMNode> children = node.getChildren();
		if (children == null) {
			return;
		}
		for (DOMNode child : children) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			String local = elem.getLocalName();
			if ("attribute".equals(local)) {
				// Collect name attribute
				String name = elem.getAttribute("name");
				if (name != null && !name.isEmpty()) {
					collector.accept(name);
				}
				// If attribute has a ref, resolve it and collect from its declaration
				String ref = elem.getAttribute("ref");
				if (ref != null && !ref.isEmpty()) {
					DOMElement refDecl = resolveAttributeRef(elem, ref);
					if (refDecl != null) {
						String refName = refDecl.getAttribute("name");
						if (refName != null && !refName.isEmpty()) {
							collector.accept(refName);
						}
					}
				}
			} else if ("attributeGroup".equals(local)) {
				// Handle xs:attributeGroup — resolve ref if present
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = findAttributeGroupByName(elem.getOwnerDocument(), stripNamespacePrefix(groupRef));
					if (groupDecl != null) {
						collectDeclaredAttributeNamesInto(groupDecl, collector, visited);
					}
				} else {
					// Named attributeGroup — traverse its children
					collectDeclaredAttributeNamesInto(elem, collector, visited);
				}
			}
		}
	}

	// -------------------------------------------------------------------------
	// Public API for external consumers (e.g. XSLT provider)
	// -------------------------------------------------------------------------

	/**
	 * Resolves the XSD complexType that is the XPath evaluation context at the end
	 * of {@code absoluteXpathPrefix}, starting from the XSD document's root element.
	 *
	 * <p>Used by the XSLT provider to navigate the source document's XSD starting
	 * from an absolute XPath like {@code /order/lines/line}.</p>
	 *
	 * @param xsdDoc              the XSD document to navigate
	 * @param absoluteXpathPrefix absolute XPath prefix (e.g. {@code "/order/lines/line"})
	 * @return the complexType at the end of the path, or {@code null} if unresolvable
	 */
	public static DOMElement resolveTypeContextFromXsd(DOMDocument xsdDoc, String absoluteXpathPrefix) {
		if (xsdDoc == null) {
			return null;
		}
		DOMElement schema = xsdDoc.getDocumentElement();
		if (schema == null) {
			return null;
		}

		String[] steps = splitPathSteps(absoluteXpathPrefix != null ? absoluteXpathPrefix : "");
		int firstStep = 0;
		while (firstStep < steps.length && steps[firstStep].trim().isEmpty()) {
			firstStep++;
		}
		if (firstStep >= steps.length) {
			return schema;
		}

		String rootName = stripPredicates(steps[firstStep].trim());
		DOMElement rootElement = findGlobalElement(schema, rootName);
		if (rootElement == null) {
			// Not a root-level element — search the entire XSD so non-root XSLT
			// template matches (e.g. match="customer") can still be resolved.
			rootElement = findDeclAnywhere(schema, "element", rootName, new HashSet<>());
		}
		if (rootElement == null) {
			return null;
		}
		DOMElement currentType = resolveElementType(rootElement, xsdDoc);
		if (currentType == null) {
			return null;
		}

		for (int i = firstStep + 1; i < steps.length; i++) {
			String step = steps[i].trim();
			if (step.isEmpty() || step.startsWith("@")) {
				continue;
			}
			if (step.equals(".")) {
				continue; // self step — keep current context
			}
			if (step.startsWith("*")) {
				return null; // wildcard — child type is indeterminate
			}
			int colonColon = step.indexOf("::");
			if (colonColon >= 0) {
				step = step.substring(colonColon + 2).trim();
			}
			if (step.isEmpty() || step.equals(".")) {
				continue;
			}
			if (step.startsWith("*")) {
				return null; // wildcard after axis strip
			}
			step = stripPredicates(step);
			if (step.isEmpty()) {
				continue;
			}
			DOMElement xsElement = findChildElement(currentType, step);
			if (xsElement == null) {
				return null;
			}
			currentType = resolveElementType(xsElement, xsdDoc);
			if (currentType == null) {
				return null;
			}
		}
		return currentType;
	}

	/**
	 * Collects element names declared in the given complexType into {@code collector}.
	 * Intended for use by the XSLT provider.
	 */
	public static void collectElementNamesFrom(DOMElement contextType, Consumer<String> collector) {
		collectDeclaredElementNames(contextType, collector, new HashSet<>());
	}

	/**
	 * Collects attribute names declared in the given complexType into {@code collector}.
	 * Intended for use by the XSLT provider.
	 */
	public static void collectAttributeNamesFrom(DOMElement contextType, Consumer<String> collector) {
		collectDeclaredAttributeNames(contextType, collector);
	}

	/**
	 * Returns hover markdown for a step name inside the given complexType.
	 * Intended for use by the XSLT provider.
	 *
	 * @param contextType the XSD complexType that is the current XPath context
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an attribute declaration
	 * @param xsdDoc      the owner XSD document (unused currently, reserved for future use)
	 * @return Markdown hover string, or {@code null} if not found
	 */
	public static String getStepHoverFrom(DOMElement contextType, String stepName,
			boolean isAttribute, DOMDocument xsdDoc) {
		DOMElement decl = isAttribute
				? findAttributeDecl(contextType, stepName)
				: findChildElement(contextType, stepName);
		if (decl == null) {
			return null;
		}
		return formatDeclHover(decl, isAttribute);
	}

	/**
	 * Returns the value range of the {@code name} attribute on the declaration of
	 * {@code stepName} inside {@code contextType}.
	 *
	 * <p>Used by the XSLT provider to implement go-to-definition: clicking on an
	 * element or attribute name in an XPath expression navigates to its
	 * {@code xs:element} or {@code xs:attribute} declaration in the XSD.</p>
	 *
	 * @param contextType the XSD complexType that is the current XPath context
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an attribute declaration
	 * @return the range of the {@code name} attribute value in the XSD, or {@code null} if not found
	 */
	public static DOMRange findDefinitionRange(DOMElement contextType, String stepName, boolean isAttribute) {
		DOMElement decl = isAttribute
				? findAttributeDecl(contextType, stepName)
				: findChildElement(contextType, stepName);
		if (decl == null) {
			return null;
		}
		DOMAttr nameAttr = decl.getAttributeNode("name");
		if (nameAttr == null) {
			return null;
		}
		return nameAttr.getNodeAttrValue();
	}

	/**
	 * Collects the local names of all {@code xs:element} declarations found anywhere
	 * in the XSD document (global and local). Duplicates are suppressed.
	 *
	 * <p>Used by the XSLT provider for {@code match} attribute completion, where
	 * XPath patterns can target elements at any depth.</p>
	 *
	 * @param xsdDoc    the XSD document to scan
	 * @param collector receives each distinct element name
	 */
	public static void collectAllElementNames(DOMDocument xsdDoc, Consumer<String> collector) {
		if (xsdDoc == null) {
			return;
		}
		Set<String> seen = new HashSet<>();
		collectAllElementNamesFromNode(xsdDoc.getDocumentElement(), collector, seen);
	}

	private static void collectAllElementNamesFromNode(DOMNode node, Consumer<String> collector, Set<String> seen) {
		if (node == null) {
			return;
		}
		if (node.isElement()) {
			DOMElement element = (DOMElement) node;
			if ("element".equals(element.getLocalName())) {
				String name = element.getAttribute("name");
				if (name != null && !name.isEmpty() && seen.add(name)) {
					collector.accept(name);
				}
			}
		}
		DOMNode child = node.getFirstChild();
		while (child != null) {
			collectAllElementNamesFromNode(child, collector, seen);
			child = child.getNextSibling();
		}
	}

	/**
	 * Searches the entire XSD document tree for the declaration of {@code stepName}
	 * and returns the value range of its {@code name} attribute.
	 *
	 * <p>Used by the XSLT provider as a fallback when the XPath context cannot be
	 * resolved (e.g. for {@code match="billingAddress"} where the element is
	 * nested, not global).</p>
	 *
	 * @param xsdDoc      the XSD document to search
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an {@code xs:attribute} declaration
	 * @return the range of the {@code name} attribute value, or {@code null} if not found
	 */
	public static DOMRange findDefinitionRangeAnywhere(DOMDocument xsdDoc, String stepName, boolean isAttribute) {
		if (xsdDoc == null || stepName == null) {
			return null;
		}
		String kind = isAttribute ? "attribute" : "element";
		DOMElement decl = findDeclAnywhere(xsdDoc.getDocumentElement(), kind, stepName, new HashSet<>());
		if (decl == null) {
			return null;
		}
		DOMAttr nameAttr = decl.getAttributeNode("name");
		if (nameAttr == null) {
			return null;
		}
		return nameAttr.getNodeAttrValue();
	}

	/**
	 * Searches the entire XSD tree for the first {@code xs:element} or
	 * {@code xs:attribute} whose {@code @name} equals {@code name}.
	 * Used both by {@link #resolveTypeContextFromXsd} (element fallback) and
	 * {@link #findDefinitionRangeAnywhere}.
	 */
	private static DOMElement findDeclAnywhere(DOMNode node, String kind, String name, Set<DOMNode> visited) {
		if (node == null) {
			return null;
		}
		if (!visited.add(node)) {
			return null;
		}
		if (node.isElement()) {
			DOMElement elem = (DOMElement) node;
			if (kind.equals(elem.getLocalName()) && name.equals(elem.getAttribute("name"))) {
				return elem;
			}
		}
		List<DOMNode> children = node.getChildren();
		if (children != null) {
			for (DOMNode child : children) {
				DOMElement found = findDeclAnywhere(child, kind, name, visited);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	/**
	 * Finds {@code xs:element name="name"} at the top level of the schema element
	 * (global element declaration).
	 */
	private static DOMElement findGlobalElement(DOMElement schema, String name) {
		List<DOMNode> children = schema.getChildren();
		if (children == null) {
			return null;
		}
		for (DOMNode child : children) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			if ("element".equals(elem.getLocalName()) && name.equals(elem.getAttribute("name"))) {
				return elem;
			}
		}
		return null;
	}

	/** Strips XPath predicates from a single step: {@code "line[1]"} → {@code "line"}. */
	private static String stripPredicates(String step) {
		int bracket = step.indexOf('[');
		return bracket >= 0 ? step.substring(0, bracket).trim() : step;
	}
}
