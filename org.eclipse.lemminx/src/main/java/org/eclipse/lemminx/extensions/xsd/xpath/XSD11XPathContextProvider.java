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
import java.util.Set;
import java.util.function.Consumer;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.extensions.xsd.utils.XPathUtils;
import org.eclipse.lemminx.extensions.xsd.utils.XSDNavigator;
import org.eclipse.lemminx.xpath.IXPathContextProvider;
import org.eclipse.lemminx.xpath.XPathVersion;

/**
 * {@link IXPathContextProvider} for XSD 1.1 XPath expressions.
 *
 * <p>
 * Recognises XPath-valued attributes on XSD elements (xs:assert/@test,
 * xs:alternative/@test, xs:selector/@xpath, xs:field/@xpath) and provides
 * element/attribute name completions by traversing the XSD type hierarchy.
 * </p>
 *
 * <p>
 * The {@code xpathPrefix} parameter is used to follow path steps through the
 * schema: for {@code "lignes/ligne/|"} it navigates from the root complexType
 * into the type of {@code lignes}, then into the type of {@code ligne}, and
 * collects that type's children.
 * </p>
 *
 * <p>
 * XSD 1.1 formally specifies an XPath 2.0 subset, but modern implementations
 * also expose XPath 3.1 built-in functions (math:, map:, array:), so
 * {@link #getXPathVersion} returns {@link XPathVersion#XPath_3_1} to offer the
 * full function catalog in completion and hover.
 * </p>
 */
public class XSD11XPathContextProvider implements IXPathContextProvider {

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
		case "test": // xs:assert/@test, xs:alternative/@test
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
		// Check if the path contains descendant-or-self axis (//) or explicit
		// descendant:: or descendant-or-self:: axes
		if (xpathPrefix != null && (xpathPrefix.contains("//") || xpathPrefix.contains("descendant::")
				|| xpathPrefix.contains("descendant-or-self::"))) {
			DOMDocument xsdDoc = attr.getOwnerDocument();
			if (xsdDoc == null) {
				return;
			}

			// Find the position of the descendant axis (// or descendant:: or
			// descendant-or-self::)
			int descendantIndex = findDescendantAxisIndex(xpathPrefix);
			if (descendantIndex < 0) {
				// Shouldn't happen given the condition above, but handle gracefully
				DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
				if (typeContext != null) {
					XSDNavigator.collectElementNamesFrom(typeContext, collector);
				}
				return;
			}

			if (descendantIndex == 0 || (descendantIndex == 1 && xpathPrefix.startsWith("/"))) {
				// Path starts with // or /descendant:: or /descendant-or-self:: → collect all
				// elements from entire schema
				XSDNavigator.collectAllElementNames(xsdDoc, collector);
			} else {
				// Path has descendant axis in the middle (e.g., "section//",
				// "section/descendant::")
				// → navigate to context before the axis, then collect all descendants from that context
				String prefixBeforeDescendant = xpathPrefix.substring(0, descendantIndex);
				// Remove trailing slash if present (e.g., "section/" → "section")
				if (prefixBeforeDescendant.endsWith("/")) {
					prefixBeforeDescendant = prefixBeforeDescendant.substring(0, prefixBeforeDescendant.length() - 1);
				}
				DOMElement typeContext = resolveTypeContext(attr, prefixBeforeDescendant);
				if (typeContext != null) {
					// Collect all descendants from this specific context, not the entire schema
					Set<String> seen = new HashSet<>();
					collectAllElementNamesFromContext(typeContext, collector, seen, xsdDoc);
				}
			}
			return;
		}

		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext != null) {
			XSDNavigator.collectElementNamesFrom(typeContext, collector);
		}
	}

	/**
	 * Collects all element names from a specific context type and its descendants.
	 * Used for "section//" to collect only descendants of section, not siblings.
	 */
	private static void collectAllElementNamesFromContext(DOMElement contextType, Consumer<String> collector,
			Set<String> seen, DOMDocument xsdDoc) {
		if (contextType == null) {
			return;
		}
		Set<DOMNode> visited = new HashSet<>();
		collectAllElementNamesFromRecursive(contextType, collector, seen, visited, xsdDoc);
	}

	/**
	 * Recursively collects element names from a type and all nested types.
	 */
	private static void collectAllElementNamesFromRecursive(DOMElement typeNode, Consumer<String> collector,
			Set<String> seen, Set<DOMNode> visited, DOMDocument xsdDoc) {
		if (!visited.add(typeNode)) {
			return;
		}

		for (DOMNode child : typeNode.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			String local = elem.getLocalName();

			if ("element".equals(local)) {
				String name = elem.getAttribute("name");
				if (name != null && !name.isEmpty() && seen.add(name)) {
					collector.accept(name);
				}

				DOMElement elementType = XSDNavigator.resolveElementType(elem, xsdDoc);
				if (elementType != null) {
					collectAllElementNamesFromRecursive(elementType, collector, seen, visited, xsdDoc);
				}

				String ref = elem.getAttribute("ref");
				if (ref != null && !ref.isEmpty()) {
					DOMElement refDecl = XSDNavigator.resolveElementRef(elem, ref);
					if (refDecl != null) {
						collectAllElementNamesFromRecursive(refDecl, collector, seen, visited, xsdDoc);
					}
				}
			} else if ("sequence".equals(local) || "choice".equals(local) || "all".equals(local)) {
				collectAllElementNamesFromRecursive(elem, collector, seen, visited, xsdDoc);
			} else if ("group".equals(local)) {
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = XSDNavigator.findGroupByName(xsdDoc,
							XSDNavigator.stripNamespacePrefix(groupRef));
					if (groupDecl != null) {
						collectAllElementNamesFromRecursive(groupDecl, collector, seen, visited, xsdDoc);
					}
				} else {
					collectAllElementNamesFromRecursive(elem, collector, seen, visited, xsdDoc);
				}
			}
		}
	}

	/**
	 * Finds the index of the first descendant axis in the XPath prefix. Checks for
	 * //, descendant::, and descendant-or-self:: in that order.
	 * 
	 * @param xpathPrefix the XPath prefix to search
	 * @return the index of the descendant axis, or -1 if not found
	 */
	private static int findDescendantAxisIndex(String xpathPrefix) {
		int doubleSlash = xpathPrefix.indexOf("//");
		int descendant = xpathPrefix.indexOf("descendant::");
		int descendantOrSelf = xpathPrefix.indexOf("descendant-or-self::");

		// Find the earliest occurrence
		int result = -1;
		if (doubleSlash >= 0) {
			result = doubleSlash;
		}
		if (descendant >= 0 && (result < 0 || descendant < result)) {
			result = descendant;
		}
		if (descendantOrSelf >= 0 && (result < 0 || descendantOrSelf < result)) {
			result = descendantOrSelf;
		}
		return result;
	}

	@Override
	public void collectAttributeNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector) {
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext != null) {
			XSDNavigator.collectAttributeNamesFrom(typeContext, collector);
		}
	}

	@Override
	public String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute) {
		return getStepHover(attr, xpathPrefix, stepName, isAttribute, false);
	}
	
	@Override
	public String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute, boolean markdown) {
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext == null) {
			return null;
		}
		DOMElement decl = isAttribute ? XSDNavigator.findAttributeDecl(typeContext, stepName)
				: XSDNavigator.findChildElement(typeContext, stepName);
		if (decl == null) {
			return null;
		}
		DOMDocument xsdDoc = attr.getOwnerDocument();
		return XSDNavigator.formatDeclHover(decl, isAttribute, xsdDoc, markdown);
	}

	@Override
	public void findDefinition(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute,
			Consumer<DOMRange> collector) {
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext == null) {
			return;
		}
		DOMElement decl = isAttribute ? XSDNavigator.findAttributeDecl(typeContext, stepName)

				: XSDNavigator.findChildElement(typeContext, stepName);
		if (decl == null) {
			return;
		}
		DOMRange nameValue = XSDNavigator.getNameAttributeRange(decl);

		if (nameValue != null) {

			collector.accept(nameValue);

		}
	}

	/**
	 * Resolves the XSD complexType that is the XPath evaluation context at the end
	 * of {@code xpathPrefix}.
	 *
	 * <p>
	 * Starts from the complexType that owns the XPath attribute, then follows each
	 * step name in {@code xpathPrefix} through the schema type hierarchy.
	 * </p>
	 */
	private static DOMElement resolveTypeContext(DOMAttr attr, String xpathPrefix) {
		DOMElement owner = validateAndGetOwner(attr);
		if (owner == null) {
			return null;
		}

		DOMElement rootType = findTypeContextByAttributeKind(attr);
		if (rootType == null) {
			return null;
		}

		if (xpathPrefix == null || xpathPrefix.isEmpty()) {
			return rootType;
		}

		return followXPathSteps(rootType, xpathPrefix, owner.getOwnerDocument());
	}

	/**
	 * Validates the attribute and returns its owner element.
	 */
	private static DOMElement validateAndGetOwner(DOMAttr attr) {
		if (attr == null) {
			return null;
		}
		return attr.getOwnerElement();
	}

	/**
	 * Follows XPath steps through the schema type hierarchy.
	 */
	private static DOMElement followXPathSteps(DOMElement rootType, String xpathPrefix, DOMDocument doc) {
		String[] steps = XPathUtils.splitPathSteps(xpathPrefix);
		DOMElement current = rootType;

		for (String step : steps) {
			String normalizedStep = normalizeStep(step);
			if (normalizedStep == null) {
				continue; // Skip empty, attribute, or self steps
			}
			if (normalizedStep.equals("*")) {
				return null; // Wildcard — indeterminate type
			}

			DOMElement nextType = resolveNextType(current, normalizedStep, doc);
			if (nextType == null) {
				return null; // Element not found or simpleType leaf - no valid context
			}
			current = nextType;
		}

		return current;
	}

	/**
	 * Normalizes an XPath step by trimming, stripping axis and predicates. Returns
	 * null for steps that should be skipped (empty, @attribute, self).
	 */
	private static String normalizeStep(String step) {
		step = step.trim();
		if (step.isEmpty() || step.startsWith("@") || step.equals(".")) {
			return null;
		}
		if (step.startsWith("*")) {
			return "*";
		}

		// Strip axis (e.g., "child::foo" → "foo")
		int colonColon = step.indexOf("::");
		if (colonColon >= 0) {
			step = step.substring(colonColon + 2).trim();
			if (step.isEmpty() || step.equals(".")) {
				return null;
			}
			if (step.startsWith("*")) {
				return "*";
			}
		}

		// Strip predicates (e.g., "items[1]" → "items")
		step = XPathUtils.stripPredicates(step);
		return step.isEmpty() ? null : step;
	}

	/**
	 * Resolves the next type in the hierarchy for a given step name. Returns null
	 * if the element has no children (simple type or unresolvable).
	 */
	private static DOMElement resolveNextType(DOMElement current, String stepName, DOMDocument doc) {
		DOMElement xsElement = XSDNavigator.findChildElement(current, stepName);
		if (xsElement == null) {
			return null; // Element not declared
		}
		return XSDNavigator.resolveElementType(xsElement, doc);
	}

	/**
	 * Resolves the XPath evaluation context based on the attribute kind:
	 * <ul>
	 * <li>xs:assert/@test, xs:alternative/@test: complexType containing the
	 * attribute</li>
	 * <li>xs:selector/@xpath: type of the element that contains the selector's
	 * xs:key/xs:unique/xs:keyref parent</li>
	 * <li>xs:field/@xpath: result type from evaluating the sibling
	 * selector/@xpath</li>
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
	 * For xs:selector/@xpath: resolve from the containing element's type. The
	 * selector is inside xs:key/xs:unique/xs:keyref, which is inside xs:element.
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
			return XSDNavigator.resolveElementType(parent, parent.getOwnerDocument());
		} else if ("complexType".equals(local)) {
			// Key on a complexType — the type itself is the context
			return parent;
		}
		return null;
	}

	/**
	 * For xs:field/@xpath: resolve from the selector's result context. The field is
	 * inside xs:key/xs:unique/xs:keyref alongside xs:selector. First find the
	 * sibling selector, evaluate its context, then use that as the base for the
	 * field.
	 */
	private static DOMElement findTypeContextForField(DOMElement fieldElem) {
		DOMElement keyRef = fieldElem.getParentElement(); // xs:key/xs:unique/xs:keyref
		if (keyRef == null) {
			return null;
		}
		// Find the sibling xs:selector
		DOMElement selector = null;
		for (DOMNode child : keyRef.children()) {
			if (child.isElement() && "selector".equals(((DOMElement) child).getLocalName())) {
				selector = (DOMElement) child;
				break;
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
		// Now evaluate the selector's xpath within that context to get the field
		// context
		return resolveTypeContextFromElements(elementType, selectorXpath, fieldElem.getOwnerDocument());
	}

	/**
	 * Evaluates an XPath within a complexType context (used for field context
	 * resolution). Similar to resolveTypeContext but doesn't strip predicates for
	 * the final result.
	 */
	private static DOMElement resolveTypeContextFromElements(DOMElement contextType, String xpath, DOMDocument doc) {
		if (contextType == null || xpath == null || xpath.isEmpty()) {
			return contextType;
		}
		String[] steps = XPathUtils.splitPathSteps(xpath);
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
			step = XPathUtils.stripPredicates(step);
			if (step.isEmpty()) {
				continue;
			}
			DOMElement xsElement = XSDNavigator.findChildElement(current, step);
			if (xsElement == null) {
				break;
			}
			DOMElement nextType = XSDNavigator.resolveElementType(xsElement, doc);
			if (nextType == null) {
				return null;
			}
			current = nextType;
		}
		return current;
	}

	/**
	 * Standard type context resolution for xs:assert/@test, xs:alternative/@test,
	 * etc. Walks up to the enclosing complexType.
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

}
