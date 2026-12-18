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

import static org.eclipse.lemminx.XMLAssert.getFileUri;
import static org.eclipse.lemminx.XMLAssert.ll;
import static org.eclipse.lemminx.XMLAssert.r;
import static org.eclipse.lemminx.XMLAssert.testDefinitionFor;

import org.apache.xerces.util.URI.MalformedURIException;
import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * XSLT version-specific XPath definition tests (1.0, 2.0, 3.0).
 */
public class XSLTVersionDefinitionTest {

	// XSLT 1.0 tests

	@Test
	public void xslt10_element_definition_in_value_of() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"1.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <html>\r\n" + //
				"      <body>\r\n" + //
				"        <h1>Order: <xsl:value-of select=\"num|ber\"/></h1>\r\n" + //
				"      </body>\r\n" + //
				"    </html>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-1.0.xsl", //
				ll(orderXsd, r(6, 41, 47), r(5, 25, 33)));
	}

	@Test
	public void xslt10_attribute_definition_in_match() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"1.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order/@stat|us\">\r\n" + //
				"    <p>Status: <xsl:value-of select=\".\"/></p>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-1.0.xsl", //
				ll(orderXsd, r(3, 30, 36), r(54, 25, 33)));
	}

	@Test
	public void xslt10_nested_element_definition() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"1.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"tot|als/total\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-1.0.xsl", //
				ll(orderXsd, r(4, 26, 32), r(42, 25, 33)));
	}

	// XSLT 2.0 tests

	@Test
	public void xslt20_element_definition_in_value_of() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:local=\"http://example.com/local\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <h1>Order: <xsl:value-of select=\"num|ber\"/></h1>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-2.0.xsl", //
				ll(orderXsd, r(6, 37, 43), r(5, 25, 33)));
	}

	@Test
	public void xslt20_element_definition_in_for_each_group() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:local=\"http://example.com/local\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <h2>Lines by Reference</h2>\r\n" + //
				"    <xsl:for-each-group select=\"lines/lin|e\" group-by=\"reference\">\r\n" + //
				"      <p><xsl:value-of select=\"current-grouping-key()\"/></p>\r\n" + //
				"    </xsl:for-each-group>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-2.0.xsl", //
				ll(orderXsd, r(7, 38, 42), r(28, 31, 37)));
	}

	@Test
	public void xslt20_element_definition_in_variable() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"lines\" select=\"lines/lin|e\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-2.0.xsl", //
				ll(orderXsd, r(5, 45, 49), r(28, 31, 37)));
	}

	// XSLT 3.0 tests

	@Test
	@Disabled("Text value templates XPath context not yet supported")
	public void xslt30_element_definition_in_text_value_templates() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:map=\"http://www.w3.org/2005/xpath-functions/map\"\r\n" + //
				"    expand-text=\"yes\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\" mode=\"summary\">\r\n" + //
				"    <h1>Order {num|ber}</h1>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-3.0.xsl", //
				ll(orderXsd, r(7, 20, 26), r(6, 51, 57)));
	}

	@Test
	public void xslt30_element_definition_in_iterate() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <h2>Detailed Lines</h2>\r\n" + //
				"    <xsl:iterate select=\"lines/lin|e\">\r\n" + //
				"      <xsl:param name=\"runningTotal\" select=\"0\" as=\"xs:decimal\"/>\r\n" + //
				"      <p><xsl:value-of select=\"reference\"/></p>\r\n" + //
				"    </xsl:iterate>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-3.0.xsl", //
				ll(orderXsd, r(6, 31, 35), r(28, 31, 37)));
	}

	@Test
	public void xslt30_element_definition_in_arrow_operator() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"items\" select=\"lines/lin|e ! string(reference)\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-3.0.xsl", //
				ll(orderXsd, r(5, 45, 49), r(28, 31, 37)));
	}

	@Test
	public void xslt30_element_definition_in_higher_order_function() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"expensive\" select=\"filter(lines/lin|e, function($l) { $l/unitPrice gt 100 })\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testDefinitionFor(xsl, "order-3.0.xsl", //
				ll(orderXsd, r(5, 56, 60), r(28, 31, 37)));
	}
}
