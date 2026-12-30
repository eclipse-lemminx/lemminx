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
package org.eclipse.lemminx.extensions.xpath.commands;

import static org.apache.commons.lang3.StringEscapeUtils.unescapeXml;
import static org.apache.commons.lang3.StringUtils.containsAny;

import java.util.Objects;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.utils.StringUtils;

/**
 * XPath utilities.
 */
public class XPathUtils {

	/**
	 * XPath kind.
	 */
	public enum XPathKind {

		GENERIC("generic", "incl. XMLNS"), //
		INDEX("index", "by index"), //
		VALUES("values", "by values"), //
		NO_NAMESPACE("noNamespace", "excl. XMLNS"), //
		NO_NAMESPACE_XPATH2("noNamespaceXPath2", "excl. XMLNS (XPath 2.0+)"), //
		GENERIC_XPATH3("genericXPath3", "incl. XMLNS (XPath 3.0+)");

		private final String kind;
		private final String label;

		XPathKind(String kind, String label) {
			this.kind = kind;
			this.label = label;
		}

		public String getKind() {
			return kind;
		}

		public String getLabel() {
			return label;
		}
	}

	/**
	 * Returns the XPath of the given node.
	 *
	 * @param node the DOM node
	 * @param kind the XPath kind
	 * @return the XPath of the given node.
	 */
	public static String getXPath(DOMNode node, XPathKind kind) {
		StringBuilder xpath = new StringBuilder();
		if (node.isAttribute()) {
			DOMAttr attr = (DOMAttr) node;
			if (kind == XPathKind.NO_NAMESPACE) {
				// - <book id="" /> --> @*[local-name()='id']
				xpath.append("/@*[local-name()='" + attr.getLocalName() + "']");
			} else if (kind == XPathKind.NO_NAMESPACE_XPATH2) {
				// - <book id="" /> --> @*:id
				xpath.append("/@*:" + attr.getLocalName());
			} else if (kind == XPathKind.GENERIC_XPATH3) {
				// - <book lib:id="" /> --> @Q{http://example.com}id
				xpath.append("/@" + getQualifiedName(attr));
			} else {
				// - <book id="" /> --> @id
				xpath.append("/@" + attr.getNodeName());
			}
			node = attr.getOwnerElement();
		}
		while (node != null) {
			if (node.isElement()) {
				String step;
				if (kind == XPathKind.NO_NAMESPACE_XPATH2) {
					// - <lib:book /> --> *:book
					step = "/*:" + node.getLocalName();
				} else if (kind == XPathKind.GENERIC_XPATH3) {
					// - <lib:book /> --> Q{http://example.com}book
					step = "/" + getQualifiedName(node);
				} else if (kind == XPathKind.NO_NAMESPACE || isInDefaultNamespace(node)) {
					// - <lib:book /> --> *[local-name()='book']
					// - <book xmlns="http://example.com" /> --> *[local-name()='book']
					step = "/*[local-name()='" + node.getLocalName() + "']";
				} else {
					// - <lib:book /> --> lib:book
					step = "/" + node.getNodeName();
				}
				switch (kind) {
				case INDEX:
					step += getIndex(node);
					break;
				case VALUES:
					step += getValues(node);
					break;
				default:
					break;
				}
				xpath.insert(0, step);
			}
			node = node.getParentNode();
		}
		return xpath.toString();
	}

	private static String getQualifiedName(DOMNode node) {
		// The default namespace doesn't apply to attributes
		if ((node.isAttribute() && node.getPrefix() == null) || StringUtils.isEmpty(node.getNamespaceURI())) {
			// - <book id="" /> --> book, id
			return node.getNodeName();
		}
		// - <lib:book /> --> Q{http://example.com}book
		return "Q{" + unescapeXml(node.getNamespaceURI()) + "}" + node.getLocalName();
	}

	private static String getIndex(DOMNode element) {
		int index = 0;
		int count = 0;
		for (DOMNode sibling : element.getParentNode().getChildren()) {
			if (sibling.isElement() && hasSameName(element, sibling)) {
				count++;
				if (sibling == element) {
					index = count;
				}
			}
		}
		if (count > 1) {
			// - <book /><book /> --> book[1], book[2]
			return "[" + index + "]";
		}
		// - <book /> --> book
		return "";
	}

	private static boolean hasSameName(DOMNode element, DOMNode sibling) {
		if (isInDefaultNamespace(element)) {
			// *[local-name()='book'] matches <book /> and <p:book />
			return Objects.equals(element.getLocalName(), sibling.getLocalName());
		}
		// book doesn't match <book xmlns="http://example.com" />
		return Objects.equals(element.getNodeName(), sibling.getNodeName()) && !isInDefaultNamespace(sibling);
	}

	private static String getValues(DOMNode element) {
		if (element.hasAttributes()) {
			for (DOMAttr attr : element.getAttributeNodes()) {
				// - title="Tom &amp; Jerry" --> Tom & Jerry
				String value = unescapeXml(attr.getValue());
				if (isNamespaceDeclaration(attr) || value == null || containsAny(attr.getValue(), "\r\n\t")
						|| (value.contains("'") && value.contains("\""))) {
					continue;
				}
				// - <book id="matilda" /> --> book[@id='matilda']
				String quote = value.contains("'") ? "\"" : "'";
				return "[@" + attr.getName() + "=" + quote + value + quote + "]";
			}
		}
		// - <book /><book /> --> book[1], book[2]
		return getIndex(element);
	}

	private static boolean isInDefaultNamespace(DOMNode element) {
		return element.getPrefix() == null && !StringUtils.isEmpty(element.getNamespaceURI());
	}

	static boolean isNamespaceDeclaration(DOMAttr attr) {
		// - xmlns="http://example.com", xmlns:lib="http://example.com"
		return attr.isDefaultXmlns() || attr.isNoDefaultXmlns();
	}
}