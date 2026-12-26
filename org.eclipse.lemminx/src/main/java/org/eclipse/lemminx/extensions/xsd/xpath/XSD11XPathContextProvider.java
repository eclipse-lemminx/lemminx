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
import org.eclipse.lemminx.extensions.xsd.utils.XSDNavigator;
import org.eclipse.lemminx.extensions.xsd.utils.XPathUtils;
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
		// Check if the path contains descendant-or-self axis (//) or explicit descendant:: or descendant-or-self:: axes
		if (xpathPrefix != null && (xpathPrefix.contains("//") || xpathPrefix.contains("descendant::") || xpathPrefix.contains("descendant-or-self::"))) {
			// Find the position of the descendant axis (// or descendant:: or descendant-or-self::)
			int descendantIndex = findDescendantAxisIndex(xpathPrefix);
			if (descendantIndex < 0) {
				// Shouldn't happen given the condition above, but handle gracefully
				DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
				if (typeContext != null) {
					collectDeclaredElementNames(typeContext, collector, new HashSet<>());
				}
				return;
			}
			
			if (descendantIndex == 0 || (descendantIndex == 1 && xpathPrefix.startsWith("/"))) {
				// Path starts with // or /descendant:: or /descendant-or-self:: → collect all descendants from current context
				DOMElement rootType = findTypeContextByAttributeKind(attr);
				if (rootType != null) {
					Set<String> seen = new HashSet<>();
					Set<DOMNode> visited = new HashSet<>();
					collectAllElementNamesFromRecursive(rootType, name -> {
						if (seen.add(name)) {
							collector.accept(name);
						}
					}, seen, visited, attr.getOwnerDocument());
				}
			} else {
				// Path has descendant axis in the middle (e.g., "section//", "section/descendant::") 
				// → navigate to context before the axis, then collect all descendants
				String prefixBeforeDescendant = xpathPrefix.substring(0, descendantIndex);
				// Remove trailing slash if present (e.g., "section/" → "section")
				if (prefixBeforeDescendant.endsWith("/")) {
					prefixBeforeDescendant = prefixBeforeDescendant.substring(0, prefixBeforeDescendant.length() - 1);
				}
				DOMElement typeContext = resolveTypeContext(attr, prefixBeforeDescendant);
				if (typeContext != null) {
					Set<String> seen = new HashSet<>();
					Set<DOMNode> visited = new HashSet<>();
					collectAllElementNamesFromRecursive(typeContext, collector, seen, visited, attr.getOwnerDocument());
				}
			}
			return;
		}
		
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext != null) {
			collectDeclaredElementNames(typeContext, collector, new HashSet<>());
		}
	}
	
	/**
	 * Finds the index of the first descendant axis in the XPath prefix.
	 * Checks for //, descendant::, and descendant-or-self:: in that order.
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
			collectDeclaredAttributeNames(typeContext, collector);
		}
	}

	@Override
	public String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute) {
		DOMElement typeContext = resolveTypeContext(attr, xpathPrefix);
		if (typeContext == null) {
			return null;
		}
		DOMElement decl = isAttribute ? XSDNavigator.findAttributeDecl(typeContext, stepName)
				: XSDNavigator.findChildElement(typeContext, stepName);
		if (decl == null) {
			return null;
		}
		return XSDNavigator.formatDeclHover(decl, isAttribute);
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
					DOMElement refDecl = XSDNavigator.resolveElementRef(elem, ref);
					if (refDecl != null) {
						collectDeclaredElementNames(refDecl, collector, visited);
					}
				}
			} else if ("sequence".equals(local) || "choice".equals(local) || "all".equals(local)) {
				collectDeclaredElementNames(elem, collector, visited);
			} else if ("group".equals(local)) {
				// Handle xs:group — resolve ref if present
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = XSDNavigator.findGroupByName(elem.getOwnerDocument(),
							XSDNavigator.stripNamespacePrefix(groupRef));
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
	 * Pushes {@code xs:attribute/@name} values from {@code node} into
	 * {@code collector}, resolving references and attributeGroup references.
	 */
	private static void collectDeclaredAttributeNames(DOMNode node, Consumer<String> collector) {
		collectDeclaredAttributeNamesInto(node, collector, new HashSet<>());
	}

	private static void collectDeclaredAttributeNamesInto(DOMNode node, Consumer<String> collector,
			Set<DOMNode> visited) {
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
					DOMElement refDecl = XSDNavigator.resolveAttributeRef(elem, ref);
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
					DOMElement groupDecl = XSDNavigator.findAttributeGroupByName(elem.getOwnerDocument(),
							XSDNavigator.stripNamespacePrefix(groupRef));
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
	 * of {@code absoluteXpathPrefix}, starting from the XSD document's root
	 * element.
	 *
	 * <p>
	 * Used by the XSLT provider to navigate the source document's XSD starting from
	 * an absolute XPath like {@code /order/lines/line}.
	 * </p>
	 *
	 * @param xsdDoc              the XSD document to navigate
	 * @param absoluteXpathPrefix absolute XPath prefix (e.g.
	 *                            {@code "/order/lines/line"})
	 * @return the complexType at the end of the path, or {@code null} if
	 *         unresolvable
	 */
	public static DOMElement resolveTypeContextFromXsd(DOMDocument xsdDoc, String absoluteXpathPrefix) {
		if (xsdDoc == null) {
			return null;
		}
		DOMElement schema = xsdDoc.getDocumentElement();
		if (schema == null) {
			return null;
		}

		String[] steps = XPathUtils.splitPathSteps(absoluteXpathPrefix != null ? absoluteXpathPrefix : "");
		int firstStep = 0;
		while (firstStep < steps.length && steps[firstStep].trim().isEmpty()) {
			firstStep++;
		}
		if (firstStep >= steps.length) {
			return schema;
		}

		String rootName = XPathUtils.stripPredicates(steps[firstStep].trim());
		DOMElement rootElement = XSDNavigator.findGlobalElement(schema, rootName);
		if (rootElement == null) {
			// Not a root-level element — search the entire XSD so non-root XSLT
			// template matches (e.g. match="customer") can still be resolved.
			rootElement = XSDNavigator.findDeclAnywhere(schema, "element", rootName);
		}
		if (rootElement == null) {
			return null;
		}
		DOMElement currentType = XSDNavigator.resolveElementType(rootElement, xsdDoc);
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
			step = XPathUtils.stripPredicates(step);
			if (step.isEmpty()) {
				continue;
			}
			DOMElement xsElement = XSDNavigator.findChildElement(currentType, step);
			if (xsElement == null) {
				return null;
			}
			currentType = XSDNavigator.resolveElementType(xsElement, xsdDoc);
			if (currentType == null) {
				return null;
			}
		}
		return currentType;
	}

	/**
	 * Collects element names declared in the given complexType into
	 * {@code collector}. Intended for use by the XSLT provider.
	 */
	public static void collectElementNamesFrom(DOMElement contextType, Consumer<String> collector) {
		collectDeclaredElementNames(contextType, collector, new HashSet<>());
	}

	/**
	 * Collects attribute names declared in the given complexType into
	 * {@code collector}. Intended for use by the XSLT provider.
	 */
	public static void collectAttributeNamesFrom(DOMElement contextType, Consumer<String> collector) {
		collectDeclaredAttributeNames(contextType, collector);
	}

	/**
	 * Returns hover markdown for a step name inside the given complexType. Intended
	 * for use by the XSLT provider.
	 *
	 * @param contextType the XSD complexType that is the current XPath context
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an attribute declaration
	 * @param xsdDoc      the owner XSD document (unused currently, reserved for
	 *                    future use)
	 * @return Markdown hover string, or {@code null} if not found
	 */
	public static String getStepHoverFrom(DOMElement contextType, String stepName, boolean isAttribute,
			DOMDocument xsdDoc) {
		DOMElement decl = isAttribute

				? XSDNavigator.findAttributeDecl(contextType, stepName)

				: XSDNavigator.findChildElement(contextType, stepName);
		if (decl == null) {
			return null;
		}
		return XSDNavigator.formatDeclHover(decl, isAttribute);
	}

	/**
	 * Returns the value range of the {@code name} attribute on the declaration of
	 * {@code stepName} inside {@code contextType}.
	 *
	 * <p>
	 * Used by the XSLT provider to implement go-to-definition: clicking on an
	 * element or attribute name in an XPath expression navigates to its
	 * {@code xs:element} or {@code xs:attribute} declaration in the XSD.
	 * </p>
	 *
	 * @param contextType the XSD complexType that is the current XPath context
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an attribute declaration
	 * @return the range of the {@code name} attribute value in the XSD, or
	 *         {@code null} if not found
	 */
	public static DOMRange findDefinitionRange(DOMElement contextType, String stepName, boolean isAttribute) {
		DOMElement decl = isAttribute

				? XSDNavigator.findAttributeDecl(contextType, stepName)

				: XSDNavigator.findChildElement(contextType, stepName);
		if (decl == null) {
			return null;
		}
		return XSDNavigator.getNameAttributeRange(decl);
	}

	/**
	 * Collects the local names of all {@code xs:element} declarations found
	 * anywhere in the XSD document (global and local). Duplicates are suppressed.
	 *
	 * <p>
	 * Used by the XSLT provider for {@code match} attribute completion, where XPath
	 * patterns can target elements at any depth.
	 * </p>
	 *
	 * @param xsdDoc    the XSD document to scan
	 * @param collector receives each distinct element name
	 */
	public static void collectAllElementNames(DOMDocument xsdDoc, Consumer<String> collector) {
		if (xsdDoc == null) {
			return;
		}
		DOMElement schema = xsdDoc.getDocumentElement();
		if (schema == null) {
			return;
		}
		
		Set<String> seen = new HashSet<>();
		Set<DOMNode> visited = new HashSet<>();
		
		// Collect from all global elements and complexTypes
		List<DOMNode> children = schema.getChildren();
		if (children != null) {
			for (DOMNode child : children) {
				if (child.isElement()) {
					DOMElement elem = (DOMElement) child;
					String localName = elem.getLocalName();
					if ("element".equals(localName)) {
						// For element declarations, collect the element name itself
						String name = elem.getAttribute("name");
						if (name != null && !name.isEmpty() && seen.add(name)) {
							collector.accept(name);
						}
						// Then collect ALL nested elements recursively from its type
						DOMElement typeDecl = XSDNavigator.resolveElementType(elem, xsdDoc);
						if (typeDecl != null) {
							collectAllElementNamesFromRecursive(typeDecl, n -> {
								if (seen.add(n)) {
									collector.accept(n);
								}
							}, seen, visited, xsdDoc);
						}
					} else if ("complexType".equals(localName)) {
						// For complexType declarations, collect ALL nested elements recursively
						collectAllElementNamesFromRecursive(elem, n -> {
							if (seen.add(n)) {
								collector.accept(n);
							}
						}, seen, visited, xsdDoc);
					}
				}
			}
		}
	}

	/**
	 * Collects all element names (direct and nested) from the given complexType
	 * and its descendants. Used for XPath // completion when a context is specified
	 * (e.g., "section//" should collect all descendants of section).
	 *
	 * @param contextType the XSD complexType to start from
	 * @param collector   receives each distinct element name
	 * @param seen        tracks already-collected names to avoid duplicates
	 */
	private static void collectAllElementNamesFrom(DOMElement contextType, Consumer<String> collector, Set<String> seen) {
		if (contextType == null) {
			return;
		}
		
		Set<DOMNode> visited = new HashSet<>();
		collectAllElementNamesFromRecursive(contextType, collector, seen, visited, contextType.getOwnerDocument());
	}
	
	/**
	 * Recursively collects element names from a type and all nested types.
	 */
	private static void collectAllElementNamesFromRecursive(DOMElement typeNode, Consumer<String> collector, 
			Set<String> seen, Set<DOMNode> visited, DOMDocument xsdDoc) {
		if (!visited.add(typeNode)) {
			return;
		}
		
		List<DOMNode> children = typeNode.getChildren();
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
				// Collect the element name
				String name = elem.getAttribute("name");
				if (name != null && !name.isEmpty()) {
					if (seen.add(name)) {
						collector.accept(name);
					}
				}
				
				// Recurse into the element's type to collect nested elements
				DOMElement elementType = XSDNavigator.resolveElementType(elem, xsdDoc);
				if (elementType != null) {
					collectAllElementNamesFromRecursive(elementType, collector, seen, visited, xsdDoc);
				}
				
				// Handle element refs
				String ref = elem.getAttribute("ref");
				if (ref != null && !ref.isEmpty()) {
					DOMElement refDecl = XSDNavigator.resolveElementRef(elem, ref);
					if (refDecl != null) {
						// Collect the ref name itself
						String refName = refDecl.getAttribute("name");
						if (refName != null && !refName.isEmpty()) {
							if (seen.add(refName)) {
								collector.accept(refName);
							}
						}
						// Then recurse into its type
						DOMElement refType = XSDNavigator.resolveElementType(refDecl, xsdDoc);
						if (refType != null) {
							collectAllElementNamesFromRecursive(refType, collector, seen, visited, xsdDoc);
						}
					}
				}
			} else if ("sequence".equals(local) || "choice".equals(local) || "all".equals(local) || "complexContent".equals(local) || "simpleContent".equals(local)) {
				// Recurse into compositors and content models
				collectAllElementNamesFromRecursive(elem, collector, seen, visited, xsdDoc);
			} else if ("group".equals(local)) {
				// Handle xs:group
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
	 * Searches the entire XSD document tree for the declaration of {@code stepName}
	 * and returns the value range of its {@code name} attribute.
	 *
	 * <p>
	 * Used by the XSLT provider as a fallback when the XPath context cannot be
	 * resolved (e.g. for {@code match="billingAddress"} where the element is
	 * nested, not global).
	 * </p>
	 *
	 * @param xsdDoc      the XSD document to search
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an {@code xs:attribute}
	 *                    declaration
	 * @return the range of the {@code name} attribute value, or {@code null} if not
	 *         found
	 */
	public static DOMRange findDefinitionRangeAnywhere(DOMDocument xsdDoc, String stepName, boolean isAttribute) {
		if (xsdDoc == null || stepName == null) {
			return null;
		}
		String kind = isAttribute ? "attribute" : "element";
		DOMElement decl = XSDNavigator.findDeclAnywhere(xsdDoc.getDocumentElement(), kind, stepName);
		if (decl == null) {
			return null;
		}
		return XSDNavigator.getNameAttributeRange(decl);
	}

}
