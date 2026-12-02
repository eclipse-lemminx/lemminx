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
package org.eclipse.lemminx.extensions.xsd.utils;

import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URL;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.utils.URIUtils;

/**
 * Utilities to know if an XML Schema declares that it needs XML Schema 1.1.
 */
public class XSDVersionUtils {

	private static final String XSD_NS = "http://www.w3.org/2001/XMLSchema";

	private static final String VC_NS = "http://www.w3.org/2007/XMLSchema-versioning";

	private static final String SCHEMA_ELT = "schema";

	private static final String MIN_VERSION_ATTR = "minVersion";

	private static final BigDecimal VERSION_1_1 = new BigDecimal("1.1");

	private XSDVersionUtils() {
	}

	/**
	 * Returns true if the root element of the given XML Schema declares
	 * <code>vc:minVersion</code> with 1.1 or higher, and false otherwise.
	 *
	 * @param document the XML Schema document.
	 * @return true if the given XML Schema declares that it needs XML Schema 1.1.
	 */
	public static boolean declaresXSD11(DOMDocument document) {
		DOMElement root = document.getDocumentElement();
		if (root == null || !SCHEMA_ELT.equals(root.getLocalName()) || !XSD_NS.equals(root.getNamespaceURI())) {
			return false;
		}
		for (DOMAttr attr : root.getAttributeNodes()) {
			if (attr.getPrefix() != null && MIN_VERSION_ATTR.equals(attr.getLocalName())
					&& VC_NS.equals(attr.getNamespaceURI())) {
				return isXSD11(attr.getValue());
			}
		}
		return false;
	}

	/**
	 * Returns true if the root element of the XML Schema at the given file URI
	 * declares <code>vc:minVersion</code> with 1.1 or higher, and false otherwise.
	 *
	 * @param uri the URI of the XML Schema. Only file URIs are read, to never
	 *            download a remote XML Schema.
	 * @return true if the given XML Schema declares that it needs XML Schema 1.1.
	 */
	public static boolean declaresXSD11(String uri) {
		if (!URIUtils.isFileResource(uri)) {
			return false;
		}
		XMLInputFactory factory = XMLInputFactory.newFactory();
		factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
		factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
		try (InputStream input = new URL(uri).openStream()) {
			XMLStreamReader reader = factory.createXMLStreamReader(input);
			try {
				while (reader.hasNext()) {
					if (reader.next() == XMLStreamConstants.START_ELEMENT) {
						return SCHEMA_ELT.equals(reader.getLocalName()) && XSD_NS.equals(reader.getNamespaceURI())
								&& isXSD11(reader.getAttributeValue(VC_NS, MIN_VERSION_ATTR));
					}
				}
			} finally {
				reader.close();
			}
		} catch (Exception e) {
			// The file can't be read or is not XML: it doesn't declare XML Schema 1.1
		}
		return false;
	}

	private static boolean isXSD11(String minVersion) {
		if (minVersion == null) {
			return false;
		}
		try {
			return new BigDecimal(minVersion.trim()).compareTo(VERSION_1_1) >= 0;
		} catch (NumberFormatException e) {
			return false;
		}
	}
}
