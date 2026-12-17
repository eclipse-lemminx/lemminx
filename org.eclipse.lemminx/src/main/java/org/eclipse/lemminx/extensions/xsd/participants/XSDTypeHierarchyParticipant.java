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
package org.eclipse.lemminx.extensions.xsd.participants;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.extensions.index.WorkspaceIndex;
import org.eclipse.lemminx.extensions.xsd.utils.XSDUtils;
import org.eclipse.lemminx.extensions.xsd.utils.XSDUtils.BindingType;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.services.extensions.AbstractTypeHierarchyParticipant;
import org.eclipse.lemminx.services.extensions.ITypeHierarchyRequest;
import org.eclipse.lemminx.services.extensions.XMLExtensionsRegistry;
import org.eclipse.lemminx.utils.DOMUtils;
import org.eclipse.lemminx.utils.FilesUtils;
import org.eclipse.lemminx.utils.StringUtils;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lsp4j.SymbolKind;
import org.eclipse.lsp4j.TypeHierarchyItem;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * XSD type hierarchy which manages the following derivations:
 * 
 * <ul>
 * <li>xs:complexContent/xs:extension/@base</li>
 * <li>xs:complexContent/xs:restriction/@base</li>
 * <li>xs:simpleContent/xs:extension/@base</li>
 * <li>xs:simpleContent/xs:restriction/@base</li>
 * <li>xs:simpleType/xs:restriction/@base</li>
 * </ul>
 * 
 * The types redefined by xs:redefine derive from the types they redefine.
 * 
 * The types declared in xs:override replace the types they override.
 * 
 * Subtypes declared in other XML Schemas are found with the workspace index.
 *
 */
public class XSDTypeHierarchyParticipant extends AbstractTypeHierarchyParticipant {

	private final XMLExtensionsRegistry registry;

	public XSDTypeHierarchyParticipant(XMLExtensionsRegistry registry) {
		this.registry = registry;
	}

	@Override
	protected boolean match(DOMDocument document) {
		return DOMUtils.isXSD(document);
	}

	@Override
	protected void doPrepareTypeHierarchy(ITypeHierarchyRequest request, List<TypeHierarchyItem> items,
			CancelChecker cancelChecker) {
		// - xs:complexType/@name
		// - xs:simpleType/@name
		DOMNode node = request.getNode();
		if (!node.isAttribute()) {
			return;
		}
		DOMAttr attr = (DOMAttr) node;
		DOMElement element = attr.getOwnerElement();
		if ("name".equals(attr.getName()) && isGlobalType(element) && !StringUtils.isEmpty(attr.getValue())) {
			items.add(createItem(attr));
		}
	}

	@Override
	protected void doFindSupertypes(DOMDocument document, TypeHierarchyItem item, List<TypeHierarchyItem> supertypes,
			CancelChecker cancelChecker) {
		DOMAttr baseAttr = XSDUtils.getBaseAttr(findGlobalType(document, item.getName()));
		if (baseAttr != null) {
			// A base from xs:simpleContent can target a xs:simpleType or a xs:complexType.
			XSDUtils.searchXSTargetAttributes(baseAttr, BindingType.COMPLEX_AND_SIMPLE, true, true,
					(targetNamespacePrefix, targetAttr) -> supertypes.add(createItem(targetAttr)));
		}
	}

	@Override
	protected void doFindSubtypes(DOMDocument document, TypeHierarchyItem item, List<TypeHierarchyItem> subtypes,
			CancelChecker cancelChecker) {
		DOMElement type = findGlobalType(document, item.getName());
		if (type == null) {
			return;
		}
		// Subtypes declared in the same XML Schema
		collectSubtypes(document, type, false, subtypes, cancelChecker);

		// Subtypes declared in the XML Schemas which include / import this XML Schema,
		// directly or through other XML Schemas
		WorkspaceIndex workspaceIndex = registry.getComponent(WorkspaceIndex.class);
		Path path = FilesUtils.getPathOrNull(document.getDocumentURI());
		if (workspaceIndex == null || path == null) {
			return;
		}
		Set<Path> visited = new HashSet<>();
		visited.add(path);
		Deque<Path> toVisit = new ArrayDeque<>();
		toVisit.add(path);
		while (!toVisit.isEmpty()) {
			for (String uri : workspaceIndex.getReferencesTo(toVisit.poll()).keySet()) {
				cancelChecker.checkCanceled();
				Path referencingPath = FilesUtils.getPathOrNull(uri);
				if (DOMUtils.isXSD(uri) && referencingPath != null && visited.add(referencingPath)) {
					DOMDocument referencingDocument = getDocument(uri);
					if (referencingDocument != null) {
						collectSubtypes(referencingDocument, type, true, subtypes, cancelChecker);
					}
					toVisit.add(referencingPath);
				}
			}
		}
	}

	private static void collectSubtypes(DOMDocument document, DOMElement type, boolean searchInExternalSchema,
			List<TypeHierarchyItem> subtypes, CancelChecker cancelChecker) {
		for (DOMElement subtype : getGlobalTypes(document)) {
			cancelChecker.checkCanceled();
			DOMAttr baseAttr = XSDUtils.getBaseAttr(subtype);
			if (baseAttr != null && hasLocalName(baseAttr, type.getAttribute("name"))) {
				XSDUtils.searchXSTargetAttributes(baseAttr, BindingType.COMPLEX_AND_SIMPLE, true,
						searchInExternalSchema, (targetNamespacePrefix, targetAttr) -> {
							if (isSameType(targetAttr.getOwnerElement(), type)) {
								DOMAttr nameAttr = subtype.getAttributeNode("name");
								if (nameAttr != null && !StringUtils.isEmpty(nameAttr.getValue())) {
									subtypes.add(createItem(nameAttr));
								}
							}
						});
			}
		}
	}

	private static boolean hasLocalName(DOMAttr baseAttr, String name) {
		// ex : base="tns:Shape" has the local name "Shape"
		String value = baseAttr.getValue();
		return value != null && value.substring(value.indexOf(':') + 1).equals(name);
	}

	private static boolean isSameType(DOMElement element, DOMElement type) {
		if (element == type) {
			return true;
		}
		// The external XML Schema is loaded in a new DOM document, compare the file and
		// the type name.
		return Objects.equals(element.getAttribute("name"), type.getAttribute("name"))
				&& Objects.equals(FilesUtils.getPathOrNull(element.getOwnerDocument().getDocumentURI()),
						FilesUtils.getPathOrNull(type.getOwnerDocument().getDocumentURI()));
	}

	private DOMDocument getDocument(String uri) {
		IXMLDocumentProvider documentProvider = registry.getDocumentProvider();
		DOMDocument document = documentProvider != null ? documentProvider.getDocument(uri) : null;
		if (document != null) {
			return document;
		}
		return DOMUtils.loadDocument(uri, registry.getResolverExtensionManager());
	}

	private static DOMElement findGlobalType(DOMDocument document, String name) {
		for (DOMElement type : getGlobalTypes(document)) {
			if (name.equals(type.getAttribute("name"))) {
				return type;
			}
		}
		return null;
	}

	private static List<DOMElement> getGlobalTypes(DOMDocument document) {
		List<DOMElement> types = new ArrayList<>();
		DOMElement documentElement = document.getDocumentElement();
		if (documentElement != null) {
			for (DOMNode child : documentElement.getChildren()) {
				if (isGlobalType(child)) {
					types.add((DOMElement) child);
				} else if (child.isElement() && isRedefineOrOverride((DOMElement) child)) {
					// Types declared in xs:redefine or xs:override
					for (DOMNode declaredType : child.getChildren()) {
						if (isGlobalType(declaredType)) {
							types.add((DOMElement) declaredType);
						}
					}
				}
			}
		}
		return types;
	}

	private static boolean isGlobalType(DOMNode node) {
		if (!node.isElement()) {
			return false;
		}
		DOMElement element = (DOMElement) node;
		if (!XSDUtils.isXSComplexType(element) && !XSDUtils.isXSSimpleType(element)) {
			return false;
		}
		DOMElement parent = element.getParentElement();
		if (isRedefineOrOverride(parent)) {
			// xs:schema/xs:redefine/xs:complexType, xs:schema/xs:override/xs:complexType
			parent = parent.getParentElement();
		}
		return XSDUtils.isXSSchema(parent);
	}

	private static boolean isRedefineOrOverride(DOMElement element) {
		return XSDUtils.isXSRedefine(element) || XSDUtils.isXSOverride(element);
	}

	private static TypeHierarchyItem createItem(DOMAttr nameAttr) {
		DOMElement type = nameAttr.getOwnerElement();
		return new TypeHierarchyItem(nameAttr.getValue(), getKind(type), type.getOwnerDocument().getDocumentURI(),
				XMLPositionUtility.createRange(type), XMLPositionUtility.createRange(nameAttr.getNodeAttrValue()),
				getDetail(type));
	}

	private static SymbolKind getKind(DOMElement type) {
		if (XSDUtils.isXSComplexType(type)) {
			return SymbolKind.Class;
		}
		for (DOMNode child : type.getChildren()) {
			// <xs:simpleType><xs:restriction> can have a base attribute or an anonymous
			// xs:simpleType
			if (child.isElement() && "restriction".equals(child.getLocalName())) {
				for (DOMNode facet : child.getChildren()) {
					if (facet.isElement() && "enumeration".equals(facet.getLocalName())) {
						return SymbolKind.Enum;
					}
				}
			}
		}
		return SymbolKind.TypeParameter;
	}

	private static String getDetail(DOMElement type) {
		DOMAttr baseAttr = XSDUtils.getBaseAttr(type);
		if (baseAttr == null || StringUtils.isEmpty(baseAttr.getValue())) {
			return null;
		}
		boolean extension = "extension".equals(baseAttr.getOwnerElement().getLocalName());
		return (extension ? "extends " : "restricts ") + baseAttr.getValue();
	}

}
