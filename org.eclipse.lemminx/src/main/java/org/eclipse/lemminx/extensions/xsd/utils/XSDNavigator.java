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
 * <p>
 * Provides methods to find elements, attributes, types, and groups within XSD
 * documents, handling references and avoiding circular dependencies.
 * </p>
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
		for (DOMNode child : node.children()) {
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
			} else if ("sequence".equals(local) || "choice".equals(local) || "all".equals(local)) {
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
	 * Finds {@code xs:attribute} with the given {@code name} as a direct child of
	 * {@code typeContext}.
	 */
	public static DOMElement findAttributeDecl(DOMElement typeContext, String name) {
		return findAttributeDeclIn(typeContext, name, new HashSet<>(), 0);
	}

	private static DOMElement findAttributeDeclIn(DOMNode node, String name, Set<DOMNode> visited, int depth) {
		if (depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
			return null;
		}
		for (DOMNode child : node.children()) {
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
					DOMElement groupDecl = findAttributeGroupByName(elem.getOwnerDocument(),
							stripNamespacePrefix(groupRef));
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
		for (DOMNode child : node.children()) {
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
		for (DOMNode child : node.children()) {
			DOMElement found = findGroupByNameIn(child, name, visited, depth + 1);
			if (found != null) {
				return found;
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
		for (DOMNode child : node.children()) {
			DOMElement found = findAttributeGroupByNameIn(child, name, visited, depth + 1);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	/**
	 * Finds a global xs:element declaration by name.
	 */
	public static DOMElement findGlobalElement(DOMElement schema, String name) {		
		for (DOMNode child : schema.children()) {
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
		for (DOMNode child : schema.children()) {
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
	 * <li>If the element has a {@code type="TypeName"} attribute, looks up
	 * {@code xs:complexType name="TypeName"} in the document.</li>
	 * <li>If the type is a simpleType, returns null (no children available).</li>
	 * <li>Otherwise looks for an inline {@code xs:complexType} child.</li>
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
		for (DOMNode child : xsElement.children()) {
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
		for (DOMNode child : node.children()) {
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

	private static DOMElement findDeclAnywhereIn(DOMNode node, String kind, String name, Set<DOMNode> visited,
			int depth) {
		if (node == null || depth > MAX_RECURSION_DEPTH || !visited.add(node)) {
			return null;
		}
		if (node.isElement()) {
			DOMElement elem = (DOMElement) node;
			if (kind.equals(elem.getLocalName()) && name.equals(elem.getAttribute("name"))) {
				return elem;
			}
		}
		for (DOMNode child : node.children()) {
			DOMElement found = findDeclAnywhereIn(child, kind, name, visited, depth + 1);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	/**
	 * Extracts annotation documentation from an XSD element declaration.
	 */
	public static String extractAnnotationDoc(DOMElement decl) {
		for (DOMNode child : decl.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			if ("annotation".equals(elem.getLocalName())) {
				for (DOMNode annChild : elem.children()) {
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
	 * Finds the parent element context for an attribute declaration.
	 * Returns the name of the element or complexType that contains this attribute.
	 */
	private static String findParentElementContext(DOMElement attrDecl) {
		DOMNode parent = attrDecl.getParentNode();
		while (parent != null) {
			if (parent.isElement()) {
				DOMElement parentElem = (DOMElement) parent;
				String localName = parentElem.getLocalName();
				
				// Direct parent is complexType - look for element that uses it
				if ("complexType".equals(localName)) {
					String typeName = parentElem.getAttribute("name");
					if (typeName != null && !typeName.isEmpty()) {
						// Named complexType - find element using it
						DOMDocument doc = parentElem.getOwnerDocument();
						if (doc != null) {
							DOMElement schema = doc.getDocumentElement();
							if (schema != null) {
								for (DOMNode child : schema.children()) {
									if (child.isElement()) {
										DOMElement elem = (DOMElement) child;
										if ("element".equals(elem.getLocalName())) {
											String elemType = elem.getAttribute("type");
											if (elemType != null && stripNamespacePrefix(elemType).equals(typeName)) {
												String elemName = elem.getAttribute("name");
												if (elemName != null && !elemName.isEmpty()) {
													return elemName;
												}
											}
										}
									}
								}
							}
						}
						// If no element found, return the type name
						return typeName + " (type)";
					}
					// Inline complexType - look for parent element
					DOMNode typeParent = parentElem.getParentNode();
					if (typeParent != null && typeParent.isElement()) {
						DOMElement typeParentElem = (DOMElement) typeParent;
						if ("element".equals(typeParentElem.getLocalName())) {
							String elemName = typeParentElem.getAttribute("name");
							if (elemName != null && !elemName.isEmpty()) {
								return elemName;
							}
						}
					}
				}
				
				// Direct parent is element
				if ("element".equals(localName)) {
					String elemName = parentElem.getAttribute("name");
					if (elemName != null && !elemName.isEmpty()) {
						return elemName;
					}
				}
			}
			parent = parent.getParentNode();
		}
		return null;
	}
	
	/**
	 * Formats hover documentation for an XSD declaration.
	 */
	public static String formatDeclHover(DOMElement decl, boolean isAttribute) {
		return formatDeclHover(decl, isAttribute, null, false);
	}
	
	/**
	 * Formats hover documentation for an XSD declaration with optional schema location.
	 * 
	 * @param decl the XSD element or attribute declaration
	 * @param isAttribute true if this is an attribute declaration
	 * @param xsdDoc the XSD document (used to extract schema location)
	 * @return formatted hover markdown
	 */
	public static String formatDeclHover(DOMElement decl, boolean isAttribute, DOMDocument xsdDoc) {
		return formatDeclHover(decl, isAttribute, xsdDoc, false);
	}
	
	/**
	 * Formats hover documentation for an XSD declaration with optional schema location.
	 *
	 * @param decl the XSD element or attribute declaration
	 * @param isAttribute true if this is an attribute declaration
	 * @param xsdDoc the XSD document (used to extract schema location)
	 * @param markdown true if markdown links are supported
	 * @return formatted hover markdown or plain text
	 */
	public static String formatDeclHover(DOMElement decl, boolean isAttribute, DOMDocument xsdDoc, boolean markdown) {
		String name = decl.getAttribute("name");
		if (name == null) {
			return null;
		}
		StringBuilder sb = new StringBuilder();

		// Title: **name** (xs:element/xs:attribute)
		String declKind = isAttribute ? "xs:attribute" : "xs:element";
		if (markdown) {
			sb.append("**").append(isAttribute ? "@" : "").append(name).append("** (").append(declKind).append(")");
		} else {
			sb.append(isAttribute ? "@" : "").append(name).append(" (").append(declKind).append(")");
		}

		// Documentation first (if available)
		String doc = extractAnnotationDoc(decl);
		if (doc != null && !doc.isBlank()) {
			sb.append("\n\n").append(doc.strip());
		}

		// Type (for all declarations) - most important for XPath/code writing
		String type = decl.getAttribute("type");
		boolean typeDisplayed = false;
		if (type != null && !type.isEmpty()) {
			String enumValues = extractEnumerationValuesFromType(decl, type, xsdDoc);
			String typeValue = enumValues != null ? type + " — " + enumValues : type;
			appendProperty(sb, "Type", typeValue, markdown, true, true);
			typeDisplayed = true;
		} else {
			// Check for inline complexType or simpleType
			for (DOMNode child : decl.children()) {
				if (child.isElement()) {
					String childLocal = ((DOMElement) child).getLocalName();
					if ("complexType".equals(childLocal)) {
						appendProperty(sb, "Type", "(inline complexType)", markdown, false, true);
						typeDisplayed = true;
						break;
					} else if ("simpleType".equals(childLocal)) {
						String enumValues = extractEnumerationValuesFromInline((DOMElement) child);
						String typeValue = enumValues != null ? "(inline simpleType — " + enumValues + ")" : "(inline simpleType)";
						appendProperty(sb, "Type", typeValue, markdown, false, true);
						typeDisplayed = true;
						break;
					}
				}
			}
			if (!typeDisplayed) {
				appendProperty(sb, "Type", isAttribute ? "(xs:anySimpleType)" : "(anyType)", markdown, false, true);
			}
		}

		// Occurrence constraints (for elements, minOccurs..maxOccurs format)
		if (!isAttribute) {
			String minOccurs = decl.getAttribute("minOccurs");
			String maxOccurs = decl.getAttribute("maxOccurs");
			if (minOccurs != null || maxOccurs != null) {
				String min = (minOccurs != null && !minOccurs.isEmpty()) ? minOccurs : "1";
				String max = (maxOccurs != null && !maxOccurs.isEmpty()) ? maxOccurs : "1";
				appendProperty(sb, "Occurrence", min + ".." + max, markdown, true, false);
			}
		}

		// Required/optional (for attributes)
		if (isAttribute) {
			String use = decl.getAttribute("use");
			if (use != null && !use.isEmpty()) {
				appendProperty(sb, "Use", use, markdown, false, false);
			}
		}

		// Parent context (least important, visible in XPath context)
		String parentContext = findParentElementContext(decl);
		if (parentContext != null) {
			appendProperty(sb, "Parent", parentContext, markdown, true, false);
		}

		// Default and fixed values
		String defaultValue = decl.getAttribute("default");
		if (defaultValue != null && !defaultValue.isEmpty()) {
			appendProperty(sb, "Default", defaultValue, markdown, true, true);
		}
		String fixedValue = decl.getAttribute("fixed");
		if (fixedValue != null && !fixedValue.isEmpty()) {
			appendProperty(sb, "Fixed", fixedValue, markdown, true, false);
		}

		// Type restrictions (if inline simpleType with restrictions)
		String restrictions = extractTypeRestrictions(decl);
		if (restrictions != null && !restrictions.isEmpty()) {
			sb.append("\n\n").append(restrictions);
		}

		// Show XSD schema location at the bottom
		if (xsdDoc != null) {
			String schemaUri = xsdDoc.getDocumentURI();
			if (schemaUri != null && !schemaUri.isEmpty()) {
				// Extract filename from URI for cleaner display
				String schemaName = schemaUri.substring(schemaUri.lastIndexOf('/') + 1);
				sb.append("\n\n---\n\n");
				if (markdown) {
					sb.append("**Schema:** [").append(schemaName).append("](").append(schemaUri).append(")");
				} else {
					sb.append("Schema: ").append(schemaName);
				}
			}
		}

		return sb.toString();
	}

	private static void appendProperty(StringBuilder sb, String label, String value, boolean markdown, boolean code,
			boolean spaceBefore) {
		if (spaceBefore) {
			sb.append("\n\n");
		} else {
			// Soft line break in markdown (two spaces + newline)
			if (markdown) {
				sb.append("  \n");
			} else {
				sb.append("\n");
			}
		}
		if (markdown) {
			sb.append("**").append(label).append(":** ");
			if (code) {
				sb.append("`").append(value).append("`");
			} else {
				sb.append(value);
			}
		} else {
			sb.append(label).append(": ").append(value);
		}
	}
	
	/**
	 * Extracts enumeration values from an inline simpleType element.
	 */
	private static String extractEnumerationValuesFromInline(DOMElement simpleType) {
		if (simpleType == null || !"simpleType".equals(simpleType.getLocalName())) {
			return null;
		}
		for (DOMNode child : simpleType.children()) {
			if (child.isElement() && "restriction".equals(((DOMElement) child).getLocalName())) {
				return extractEnumerationValuesFromRestriction((DOMElement) child);
			}
		}
		return null;
	}

	/**
	 * Extracts enumeration values from a named type in the XSD document.
	 */
	private static String extractEnumerationValuesFromType(DOMElement decl, String typeName, DOMDocument xsdDoc) {
		if (xsdDoc == null) {
			return null;
		}
		String localTypeName = stripNamespacePrefix(typeName);
		DOMElement simpleType = findSimpleTypeByName(xsdDoc, localTypeName);
		if (simpleType != null) {
			for (DOMNode child : simpleType.children()) {
				if (child.isElement() && "restriction".equals(((DOMElement) child).getLocalName())) {
					return extractEnumerationValuesFromRestriction((DOMElement) child);
				}
			}
		}
		return null;
	}

	/**
	 * Extracts enumeration values from a restriction element.
	 */
	private static String extractEnumerationValuesFromRestriction(DOMElement restriction) {
		java.util.List<String> values = new java.util.ArrayList<>();
		for (DOMNode child : restriction.children()) {
			if (child.isElement()) {
				DOMElement facet = (DOMElement) child;
				if ("enumeration".equals(facet.getLocalName())) {
					String value = facet.getAttribute("value");
					if (value != null && !value.isEmpty()) {
						values.add(value);
					}
				}
			}
		}
		if (values.isEmpty()) {
			return null;
		}
		return String.join(", ", values.stream().limit(3).toArray(String[]::new))
				+ (values.size() > 3 ? "…" : "");
	}

	/**
	 * Extracts type restriction information from inline simpleType definitions.
	 */
	private static String extractTypeRestrictions(DOMElement decl) {
		// Look for inline simpleType
		DOMElement simpleType = null;
		for (DOMNode child : decl.children()) {
			if (child.isElement() && "simpleType".equals(((DOMElement) child).getLocalName())) {
				simpleType = (DOMElement) child;
				break;
			}
		}
		if (simpleType == null) {
			return null;
		}
		
		// Look for restriction
		DOMElement restriction = null;
		for (DOMNode child : simpleType.children()) {
			if (child.isElement() && "restriction".equals(((DOMElement) child).getLocalName())) {
				restriction = (DOMElement) child;
				break;
			}
		}
		if (restriction == null) {
			return null;
		}
		
		StringBuilder sb = new StringBuilder();
		sb.append("**Restrictions:**");
		
		// Collect all restriction facets
		boolean hasRestrictions = false;
		for (DOMNode child : restriction.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement facet = (DOMElement) child;
			String facetName = facet.getLocalName();
			String value = facet.getAttribute("value");
			
			if (value != null && !value.isEmpty()) {
				hasRestrictions = true;
				sb.append("\n- ");
				switch (facetName) {
					case "minLength":
						sb.append("Minimum length: ").append(value);
						break;
					case "maxLength":
						sb.append("Maximum length: ").append(value);
						break;
					case "length":
						sb.append("Length: ").append(value);
						break;
					case "minInclusive":
						sb.append("Minimum (inclusive): ").append(value);
						break;
					case "maxInclusive":
						sb.append("Maximum (inclusive): ").append(value);
						break;
					case "minExclusive":
						sb.append("Minimum (exclusive): ").append(value);
						break;
					case "maxExclusive":
						sb.append("Maximum (exclusive): ").append(value);
						break;
					case "pattern":
						sb.append("Pattern: `").append(value).append("`");
						break;
					case "enumeration":
						sb.append("Allowed value: `").append(value).append("`");
						break;
					case "whiteSpace":
						sb.append("Whitespace: ").append(value);
						break;
					case "totalDigits":
						sb.append("Total digits: ").append(value);
						break;
					case "fractionDigits":
						sb.append("Fraction digits: ").append(value);
						break;
					default:
						sb.append(facetName).append(": ").append(value);
						break;
				}
			}
		}
		
		return hasRestrictions ? sb.toString() : null;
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

	// -------------------------------------------------------------------------
	// XPath navigation methods (for XPath context providers)
	// -------------------------------------------------------------------------

	/**
	 * Resolves the XSD complexType that is the XPath evaluation context at the end
	 * of {@code absoluteXpathPrefix}, starting from the XSD document's root
	 * element.
	 *
	 * <p>
	 * Used by XPath providers to navigate the XSD starting from an absolute XPath
	 * like {@code /order/lines/line}.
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
		
		// Find first non-empty step (skip leading slashes)
		int firstStep = findFirstNonEmptyStep(steps);
		if (firstStep >= steps.length) {
			return schema;
		}

		// Resolve root element
		String rootName = XPathUtils.stripPredicates(steps[firstStep].trim());
		DOMElement rootElement = findGlobalElement(schema, rootName);
		if (rootElement == null) {
			// Not a root-level element — search the entire XSD for nested elements
			rootElement = findDeclAnywhere(schema, "element", rootName);
		}
		if (rootElement == null) {
			return null;
		}
		
		// Navigate through remaining steps
		DOMElement currentType = resolveElementType(rootElement, xsdDoc);
		if (currentType == null) {
			return null;
		}

		for (int i = firstStep + 1; i < steps.length; i++) {
			String normalizedStep = normalizeXPathStep(steps[i]);
			if (normalizedStep == null) {
				continue; // Skip empty, attribute, or self steps
			}
			if (normalizedStep.equals("*")) {
				return null; // Wildcard — type is indeterminate
			}

			currentType = navigateToChildType(currentType, normalizedStep, xsdDoc);
			if (currentType == null) {
				return null; // Element not found or reached simple type
			}
		}
		return currentType;
	}

	/**
	 * Finds the index of the first non-empty step in the XPath steps array.
	 * 
	 * @param steps array of XPath steps
	 * @return index of first non-empty step, or steps.length if all are empty
	 */
	private static int findFirstNonEmptyStep(String[] steps) {
		int index = 0;
		while (index < steps.length && steps[index].trim().isEmpty()) {
			index++;
		}
		return index;
	}

	/**
	 * Normalizes an XPath step by trimming whitespace, stripping axis prefixes,
	 * and removing predicates. Returns null for steps that should be skipped.
	 * 
	 * @param step the raw XPath step
	 * @return normalized step name, "*" for wildcards, or null to skip
	 */
	private static String normalizeXPathStep(String step) {
		step = step.trim();
		
		// Skip empty, attribute, or self steps
		if (step.isEmpty() || step.startsWith("@") || step.equals(".")) {
			return null;
		}
		
		// Handle wildcards
		if (step.startsWith("*")) {
			return "*";
		}

		// Strip axis prefix (e.g., "child::foo" → "foo")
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
	 * Navigates from the current type to a child element's type.
	 * 
	 * @param currentType the current XSD complexType
	 * @param stepName    the child element name to navigate to
	 * @param xsdDoc      the XSD document
	 * @return the child element's type, or null if not found
	 */
	private static DOMElement navigateToChildType(DOMElement currentType, String stepName, DOMDocument xsdDoc) {
		DOMElement childElement = findChildElement(currentType, stepName);
		if (childElement == null) {
			return null;
		}
		return resolveElementType(childElement, xsdDoc);
	}

	/**
	 * Collects element names declared in the given complexType.
	 *
	 * @param contextType the XSD complexType to collect from
	 * @param collector   receives each element name
	 */
	public static void collectElementNamesFrom(DOMElement contextType, java.util.function.Consumer<String> collector) {
		collectDeclaredElementNames(contextType, collector, new HashSet<>());
	}

	/**
	 * Collects attribute names declared in the given complexType.
	 *
	 * @param contextType the XSD complexType to collect from
	 * @param collector   receives each attribute name
	 */
	public static void collectAttributeNamesFrom(DOMElement contextType,
			java.util.function.Consumer<String> collector) {
		collectDeclaredAttributeNames(contextType, collector);
	}

	/**
	 * Returns hover markdown for a step name inside the given complexType.
	 *
	 * @param contextType the XSD complexType that is the current XPath context
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an attribute declaration
	 * @param xsdDoc      the owner XSD document (used to display schema location)
	 * @return Markdown hover string, or {@code null} if not found
	 */
	public static String getStepHoverFrom(DOMElement contextType, String stepName, boolean isAttribute,
			DOMDocument xsdDoc) {
		return getStepHoverFrom(contextType, stepName, isAttribute, xsdDoc, false);
	}
	
	/**
	 * Returns hover documentation for a step name inside the given complexType.
	 *
	 * @param contextType the XSD complexType that is the current XPath context
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an attribute declaration
	 * @param xsdDoc      the owner XSD document (used to display schema location)
	 * @param markdown    {@code true} if markdown formatting is supported
	 * @return Hover string (markdown or plain text), or {@code null} if not found
	 */
	public static String getStepHoverFrom(DOMElement contextType, String stepName, boolean isAttribute,
			DOMDocument xsdDoc, boolean markdown) {
		DOMElement decl = isAttribute ? findAttributeDecl(contextType, stepName)
				: findChildElement(contextType, stepName);
		if (decl == null) {
			return null;
		}
		return formatDeclHover(decl, isAttribute, xsdDoc, markdown);
	}

	/**
	 * Returns the value range of the {@code name} attribute on the declaration of
	 * {@code stepName} inside {@code contextType}.
	 *
	 * @param contextType the XSD complexType that is the current XPath context
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an attribute declaration
	 * @return the range of the {@code name} attribute value, or {@code null}
	 */
	public static org.eclipse.lemminx.dom.DOMRange findDefinitionRange(DOMElement contextType, String stepName,
			boolean isAttribute) {
		DOMElement decl = isAttribute ? findAttributeDecl(contextType, stepName)
				: findChildElement(contextType, stepName);
		if (decl == null) {
			return null;
		}
		return getNameAttributeRange(decl);
	}

	/**
	 * Searches the entire XSD document for the declaration of {@code stepName} and
	 * returns the value range of its {@code name} attribute.
	 *
	 * @param xsdDoc      the XSD document to search
	 * @param stepName    the element or attribute name to look up
	 * @param isAttribute {@code true} to look up an {@code xs:attribute}
	 * @return the range of the {@code name} attribute value, or {@code null}
	 */
	public static org.eclipse.lemminx.dom.DOMRange findDefinitionRangeAnywhere(DOMDocument xsdDoc, String stepName,
			boolean isAttribute) {
		if (xsdDoc == null || stepName == null) {
			return null;
		}
		String kind = isAttribute ? "attribute" : "element";
		DOMElement decl = findDeclAnywhere(xsdDoc.getDocumentElement(), kind, stepName);
		if (decl == null) {
			return null;
		}
		return getNameAttributeRange(decl);
	}

	/**
	 * Collects all element names (global and local) from the XSD document.
	 *
	 * @param xsdDoc    the XSD document to scan
	 * @param collector receives each distinct element name
	 */
	public static void collectAllElementNames(DOMDocument xsdDoc, java.util.function.Consumer<String> collector) {
		if (xsdDoc == null) {
			return;
		}
		DOMElement schema = xsdDoc.getDocumentElement();
		if (schema == null) {
			return;
		}

		Set<String> seen = new HashSet<>();
		Set<DOMNode> visited = new HashSet<>();

		for (DOMNode child : schema.children()) {
			if (child.isElement()) {
				DOMElement elem = (DOMElement) child;
				String localName = elem.getLocalName();
				if ("element".equals(localName)) {
					String name = elem.getAttribute("name");
					if (name != null && !name.isEmpty() && seen.add(name)) {
						collector.accept(name);
					}
					DOMElement typeDecl = resolveElementType(elem, xsdDoc);
					if (typeDecl != null) {
						collectAllElementNamesFromRecursive(typeDecl, collector, seen, visited, xsdDoc);
					}
				} else if ("complexType".equals(localName)) {
					collectAllElementNamesFromRecursive(elem, collector, seen, visited, xsdDoc);
				}
			}
		}
	}

	/**
	 * Recursively collects element names from a type and all nested types.
	 */
	private static void collectAllElementNamesFromRecursive(DOMElement typeNode,
			java.util.function.Consumer<String> collector, Set<String> seen, Set<DOMNode> visited, DOMDocument xsdDoc) {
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

				DOMElement elementType = resolveElementType(elem, xsdDoc);
				if (elementType != null) {
					collectAllElementNamesFromRecursive(elementType, collector, seen, visited, xsdDoc);
				}

				String ref = elem.getAttribute("ref");
				if (ref != null && !ref.isEmpty()) {
					DOMElement refDecl = resolveElementRef(elem, ref);
					if (refDecl != null) {
						collectAllElementNamesFromRecursive(refDecl, collector, seen, visited, xsdDoc);
					}
				}
			} else if ("sequence".equals(local) || "choice".equals(local) || "all".equals(local)) {
				collectAllElementNamesFromRecursive(elem, collector, seen, visited, xsdDoc);
			} else if ("group".equals(local)) {
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = findGroupByName(xsdDoc, stripNamespacePrefix(groupRef));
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
	 * Collects element names from a node's subtree, recursing into compositors.
	 */
	private static void collectDeclaredElementNames(DOMNode node, java.util.function.Consumer<String> collector,
			Set<DOMNode> visited) {
		if (!visited.add(node)) {
			return;
		}
		for (DOMNode child : node.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			String local = elem.getLocalName();
			if ("element".equals(local)) {
				String name = elem.getAttribute("name");
				if (name != null && !name.isEmpty()) {
					collector.accept(name);
				}
				String ref = elem.getAttribute("ref");
				if (ref != null && !ref.isEmpty()) {
					DOMElement refDecl = resolveElementRef(elem, ref);
					if (refDecl != null) {
						collectDeclaredElementNames(refDecl, collector, visited);
					}
				}
			} else if ("sequence".equals(local) || "choice".equals(local) || "all".equals(local)) {
				collectDeclaredElementNames(elem, collector, visited);
			} else if ("group".equals(local)) {
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = findGroupByName(elem.getOwnerDocument(), stripNamespacePrefix(groupRef));
					if (groupDecl != null) {
						collectDeclaredElementNames(groupDecl, collector, visited);
					}
				} else {
					collectDeclaredElementNames(elem, collector, visited);
				}
			}
		}
	}

	/**
	 * Collects attribute names from a node, resolving references and
	 * attributeGroups.
	 */
	private static void collectDeclaredAttributeNames(DOMNode node, java.util.function.Consumer<String> collector) {
		collectDeclaredAttributeNamesInto(node, collector, new HashSet<>());
	}

	private static void collectDeclaredAttributeNamesInto(DOMNode node, java.util.function.Consumer<String> collector,
			Set<DOMNode> visited) {
		if (!visited.add(node)) {
			return;
		}
		for (DOMNode child : node.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			String local = elem.getLocalName();
			if ("attribute".equals(local)) {
				String name = elem.getAttribute("name");
				if (name != null && !name.isEmpty()) {
					collector.accept(name);
				}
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
				String groupRef = elem.getAttribute("ref");
				if (groupRef != null && !groupRef.isEmpty()) {
					DOMElement groupDecl = findAttributeGroupByName(elem.getOwnerDocument(),
							stripNamespacePrefix(groupRef));
					if (groupDecl != null) {
						collectDeclaredAttributeNamesInto(groupDecl, collector, visited);
					}
				} else {
					collectDeclaredAttributeNamesInto(elem, collector, visited);
				}
			}
		}
	}
}
