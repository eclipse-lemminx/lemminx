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
package org.eclipse.lemminx.extensions.xsl.xpath;

import static org.eclipse.lemminx.XMLAssert.assertHover;
import static org.eclipse.lemminx.XMLAssert.getFileUri;
import static org.eclipse.lemminx.XMLAssert.r;

import org.apache.xerces.util.URI.MalformedURIException;
import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Test;

/**
 * XSL hover tests.
 */
public class XSLTHoverTest {

	// "xsl:import-schema schema-location" strategy to define order.xsd as source for order.xsl
	
	@Test
	public void element_hover_with_import_schema_strategy() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"1.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"ord|er/@status\">";

		assertHover(xsl, "order.xsl", //
				"**order** (xs:element)\n" + //
						"\n" + //
						"**Type:** (inline complexType)\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](" + orderXsd + ")", //
				r(3, 23, 28));
	}

	@Test
	public void attr_hover_with_import_schema_strategy() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"1.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order/@stat|us\">";

		assertHover(xsl, "order.xsl", //
				"**@status** (xs:attribute)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Use:** required  \n" + //
						"**Parent:** `order`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](" + orderXsd + ")", //
				r(3, 30, 36));
	}
}
