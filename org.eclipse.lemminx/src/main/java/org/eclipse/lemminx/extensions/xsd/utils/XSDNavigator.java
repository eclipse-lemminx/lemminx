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
package org.eclipse.lemminx.extensions.xsd.utils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;

/**
 * Utility class for navigating XSD document structures.
 * 
 * <p>Provides methods to find elements, attributes, types, and groups within
 * XSD documents, handling references and avoiding circular dependencies.</p>
 */
public class XSDNavigator {

	private static final int MAX_RECURSION_DEPTH = 50;

	/**
	 * Finds the {@code xs:element} with the given {@code name} inside {@code type},
	 * recursing into compositors (sequence, choice, all, group).
	 */
	public static DOMElement findChildElement(DOMElement type, String name) {
		return findChildElementIn(type, name, new HashSet<>(), 0);
	}

	private static DOMElement findChildElementIn(DOMNode node, String name, Set<DOMNode> visited, int depth) {
		if (depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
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
					|| "all".equals(local)) {
				DOMElement found = findChildElementIn(elem, name, visited, depth + 1);
				if (found != null) {
					return found;
				}
			} else if ("group".equals(local)) {
				// Handle xs:group reference — resolve to the actual group declaration
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = findGroupByName(elem.getOwnerDocument(), stripNamespacePrefix(groupRef));
					if (groupDecl != null) {
						DOMElement found = findChildElementIn(groupDecl, name, visited, depth + 1);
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
	 * Finds {@code xs:attribute} with the given {@code name} as a direct child
	 * of {@code typeContext}.
	 */
	public static DOMElement findAttributeDecl(DOMElement typeContext, String name) {
		return findAttributeDeclIn(typeContext, name, new HashSet<>(), 0);
	}

	private static DOMElement findAttributeDeclIn(DOMNode node, String name, Set<DOMNode> visited, int depth) {
		if (depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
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
						DOMElement found = findAttributeDeclIn(groupDecl, name, visited, depth + 1);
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
	 * Finds {@code <xs:complexType name="name">} anywhere in the document.
	 */
	public static DOMElement findComplexTypeByName(DOMDocument doc, String name) {
		return findComplexTypeByNameIn(doc, name, new HashSet<>(), 0);
	}

	private static DOMElement findComplexTypeByNameIn(DOMNode node, String name, Set<DOMNode> visited, int depth) {
		if (depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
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
			DOMElement found = findComplexTypeByNameIn(elem, name, visited, depth + 1);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	/**
	 * Finds a global xs:group declaration by name.
	 */
	public static DOMElement findGroupByName(DOMDocument doc, String name) {
		if (doc == null) {
			return null;
		}
		return findGroupByNameIn(doc.getDocumentElement(), name, new HashSet<>(), 0);
	}

	private static DOMElement findGroupByNameIn(DOMNode node, String name, Set<DOMNode> visited, int depth) {
		if (node == null || depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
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
				DOMElement found = findGroupByNameIn(child, name, visited, depth + 1);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	/**
	 * Finds a global xs:attributeGroup declaration by name.
	 */
	public static DOMElement findAttributeGroupByName(DOMDocument doc, String name) {
		if (doc == null) {
			return null;
		}
		return findAttributeGroupByNameIn(doc.getDocumentElement(), name, new HashSet<>(), 0);
	}

	private static DOMElement findAttributeGroupByNameIn(DOMNode node, String name, Set<DOMNode> visited, int depth) {
		if (node == null || depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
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
				DOMElement found = findAttributeGroupByNameIn(child, name, visited, depth + 1);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	/**
	 * Finds a global xs:element declaration by name.
	 */
	public static DOMElement findGlobalElement(DOMElement schema, String name) {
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

	/**
	 * Finds a global xs:attribute declaration by name.
	 */
	public static DOMElement findGlobalAttribute(DOMElement schema, String name) {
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
	 * Resolves an xs:element ref to its global declaration.
	 */
	public static DOMElement resolveElementRef(DOMElement refElement, String ref) {
		DOMDocument doc = refElement.getOwnerDocument();
		if (doc == null) {
			return null;
		}
		String localName = stripNamespacePrefix(ref);
		return findGlobalElement(doc.getDocumentElement(), localName);
	}

	/**
	 * Resolves an xs:attribute ref to its global declaration.
	 */
	public static DOMElement resolveAttributeRef(DOMElement refElement, String ref) {
		DOMDocument doc = refElement.getOwnerDocument();
		if (doc == null) {
			return null;
		}
		String localName = stripNamespacePrefix(ref);
		return findGlobalAttribute(doc.getDocumentElement(), localName);
	}

	/**
	 * Resolves the complexType for a given {@code xs:element} declaration.
	 *
	 * <ul>
	 *   <li>If the element has a {@code type="TypeName"} attribute, looks up
	 *       {@code xs:complexType name="TypeName"} in the document.</li>
	 *   <li>If the type is a simpleType, returns null (no children available).</li>
	 *   <li>Otherwise looks for an inline {@code xs:complexType} child.</li>
	 * </ul>
	 */
	public static DOMElement resolveElementType(DOMElement xsElement, DOMDocument doc) {
		String typeName = xsElement.getAttribute("type");
		if (typeName != null && !typeName.isEmpty()) {
			// Strip namespace prefix if present (e.g. "tns:Adresse" → "Adresse")
			String localTypeName = stripNamespacePrefix(typeName);
			
			// First check if it's a complexType
			DOMElement complexType = findComplexTypeByName(doc, localTypeName);
			if (complexType != null) {
				return complexType;
			}
			
			// Check if it's a simpleType - if so, return null (no children)
			if (findSimpleTypeByName(doc, localTypeName) != null) {
				return null; // simpleType has no children
			}
			
			// Type not found in schema - could be built-in type
			return null;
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
	 * Finds {@code <xs:simpleType name="name">} anywhere in the document.
	 */
	public static DOMElement findSimpleTypeByName(DOMDocument doc, String name) {
		return findSimpleTypeByNameIn(doc, name, new HashSet<>(), 0);
	}

	private static DOMElement findSimpleTypeByNameIn(DOMNode node, String name, Set<DOMNode> visited, int depth) {
		if (depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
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
			if ("simpleType".equals(elem.getLocalName()) && name.equals(elem.getAttribute("name"))) {
				return elem;
			}
			DOMElement found = findSimpleTypeByNameIn(elem, name, visited, depth + 1);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	/**
	 * Searches the entire XSD tree for the first {@code xs:element} or
	 * {@code xs:attribute} whose {@code @name} equals {@code name}.
	 */
	public static DOMElement findDeclAnywhere(DOMNode node, String kind, String name) {
		return findDeclAnywhereIn(node, kind, name, new HashSet<>(), 0);
	}

	private static DOMElement findDeclAnywhereIn(DOMNode node, String kind, String name, Set<DOMNode> visited, int depth) {
		if (node == null || depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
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
				DOMElement found = findDeclAnywhereIn(child, kind, name, visited, depth + 1);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	/**
	 * Extracts annotation documentation from an XSD element declaration.
	 */
	public static String extractAnnotationDoc(DOMElement decl) {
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

	/**
	 * Formats hover documentation for an XSD declaration.
	 */
	public static String formatDeclHover(DOMElement decl, boolean isAttribute) {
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

	/**
	 * Returns the value range of the {@code name} attribute on a declaration.
	 */
	public static org.eclipse.lemminx.dom.DOMRange getNameAttributeRange(DOMElement decl) {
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
	 * Strips namespace prefix from a QName (e.g., "ns:item" → "item").
	 */
	public static String stripNamespacePrefix(String qname) {
		if (qname == null) {
			return null;
		}
		int colon = qname.indexOf(':');
		return colon >= 0 ? qname.substring(colon + 1) : qname;
	}
}
