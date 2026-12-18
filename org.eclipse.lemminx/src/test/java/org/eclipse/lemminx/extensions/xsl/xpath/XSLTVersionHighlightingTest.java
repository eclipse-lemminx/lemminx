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
import static org.eclipse.lemminx.XMLAssert.hl;
import static org.eclipse.lemminx.XMLAssert.r;
import static org.eclipse.lemminx.XMLAssert.testHighlightsFor;
import static org.eclipse.lsp4j.DocumentHighlightKind.Read;

import org.apache.xerces.util.URI.MalformedURIException;
import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * XSLT version-specific XPath highlighting tests (1.0, 2.0, 3.0).
 */
public class XSLTVersionHighlightingTest {

	// XSLT 1.0 tests

	@Test
	public void xslt10_element_highlighting_in_value_of() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"1.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"num|ber\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(4, 26, 32), Read));
	}

	@Test
	public void xslt10_attribute_highlighting_in_match() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"1.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order/@stat|us\">\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(3, 29, 36), Read));
	}

	@Test
	public void xslt10_nested_element_highlighting() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"1.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"tot|als/total\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(4, 26, 32), Read));
	}

	// XSLT 2.0 tests

	@Test
	public void xslt20_element_highlighting_in_value_of() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"num|ber\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(5, 26, 32), Read));
	}

	@Test
	public void xslt20_attribute_highlighting_in_for_each_group() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:for-each-group select=\"lines/lin|e\" group-by=\"reference\">\r\n" + //
				"    </xsl:for-each-group>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(5, 38, 42), Read));
	}

	@Test
	public void xslt20_multiple_references_highlighting() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"lines\" select=\"lines/lin|e\"/>\r\n" + //
				"    <xsl:variable name=\"bulkLines\" select=\"$lines[quantity gt 1]\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(5, 45, 49), Read));
	}

	// XSLT 3.0 tests

	@Disabled("Text value templates require scanner support")
	@Test
	public void xslt30_element_highlighting_in_text_value_templates() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    expand-text=\"yes\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <p>{num|ber}</p>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(6, 11, 17), Read));
	}

	@Test
	public void xslt30_element_highlighting_in_iterate() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:iterate select=\"lines/lin|e\">\r\n" + //
				"      <p><xsl:value-of select=\"reference\"/></p>\r\n" + //
				"    </xsl:iterate>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(5, 31, 35), Read));
	}

	@Test
	public void xslt30_nested_highlighting_in_arrow_operator() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"items\" select=\"lines/lin|e ! string(reference)\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, hl(r(5, 45, 49), Read));
	}
}
