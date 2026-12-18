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
import static org.eclipse.lsp4j.DocumentHighlightKind.Write;

import org.apache.xerces.util.URI.MalformedURIException;
import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Test;

/**
 * XPath highlighting tests for XSLT variables and parameters.
 */
public class XSLVariableHighlightingTest {

	@Test
	public void variable_declaration_highlight() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"tot|al\" select=\"lines/total\"/>\r\n" + //
				"    <xsl:value-of select=\"$total\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(5, 24, 29), Write), // declaration name="total" (with quotes) - cursor here
				hl(r(6, 26, 32), Read)); // reference $total (with quotes)
	}

	@Test
	public void variable_reference_single_usage() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"total\" select=\"lines/total\"/>\r\n" + //
				"    <xsl:value-of select=\"$tot|al\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 26, 32), Read), // reference $total (with quotes) - cursor here
				hl(r(5, 23, 30), Write)); // declaration name="total" (with quotes)
	}

	@Test
	public void variable_declaration_multiple_references() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"lin|es\" select=\"lines\"/>\r\n" + //
				"    <xsl:value-of select=\"$lines[1]\"/>\r\n" + //
				"    <xsl:value-of select=\"$lines[2]\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(5, 24, 29), Write), // declaration (with quotes) - cursor here
				hl(r(6, 26, 32), Read), // first reference (with $)
				hl(r(7, 26, 32), Read)); // second reference (with $)
	}

	@Test
	public void variable_multiple_references() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"lines\" select=\"lines\"/>\r\n" + //
				"    <xsl:value-of select=\"$lin|es[1]\"/>\r\n" + //
				"    <xsl:value-of select=\"$lines[2]\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 26, 32), Read), // first reference (with $) - cursor here
				hl(r(5, 23, 30), Write), // declaration (with quotes)
				hl(r(7, 26, 32), Read)); // second reference (with $)
	}

	@Test
	public void parameter_declaration_highlight() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:param name=\"minAm|ount\" select=\"0\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"$minAmount\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(4, 19, 28), Write), // parameter declaration (with quotes) - cursor here
				hl(r(6, 26, 36), Read)); // parameter reference (with $)
	}

	@Test
	public void parameter_global_reference() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:param name=\"minAmount\" select=\"0\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"$minAm|ount\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 26, 36), Read), // parameter reference (with $) - cursor here
				hl(r(4, 18, 29), Write)); // parameter declaration (with quotes)
	}

	@Test
	public void parameter_declaration_multiple_references() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:param name=\"thres|hold\" select=\"100\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:if test=\"quantity gt $threshold\">\r\n" + //
				"      <xsl:value-of select=\"$threshold * 2\"/>\r\n" + //
				"    </xsl:if>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(4, 19, 28), Write), // parameter declaration (with quotes) - cursor here
				hl(r(6, 30, 40), Read), // first reference in test
				hl(r(7, 28, 38), Read)); // second reference in select
	}

	@Test
	public void variable_in_nested_for_each() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"threshold\" select=\"100\"/>\r\n" + //
				"    <xsl:for-each select=\"lines/line\">\r\n" + //
				"      <xsl:if test=\"quantity gt $thresh|old\">\r\n" + //
				"        <p><xsl:value-of select=\"$threshold\"/></p>\r\n" + //
				"      </xsl:if>\r\n" + //
				"    </xsl:for-each>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(7, 32, 42), Read), // reference in test (with $)
				hl(r(5, 23, 34), Write), // declaration (with quotes)
				hl(r(8, 33, 43), Read)); // reference in select (with $)
	}

	@Test
	public void variable_in_conditional() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"hasLines\" select=\"count(lines) gt 0\"/>\r\n" + //
				"    <xsl:if test=\"$has|Lines\">\r\n" + //
				"      <xsl:value-of select=\"$hasLines\"/>\r\n" + //
				"    </xsl:if>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 18, 27), Read), // reference in test (with $)
				hl(r(5, 23, 33), Write), // declaration (with quotes)
				hl(r(7, 28, 37), Read)); // reference in select (with $)
	}

	@Test
	public void variable_in_function_call() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"total\" select=\"number(100)\"/>\r\n" + //
				"    <xsl:value-of select=\"concat('Total: ', $tot|al)\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 44, 50), Read), // reference in function argument (with $)
				hl(r(5, 23, 30), Write)); // declaration (with quotes)
	}

	@Test
	public void variable_in_comparison() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"minQty\" select=\"5\"/>\r\n" + //
				"    <xsl:if test=\"quantity eq $minQ|ty\">\r\n" + //
				"      <p>Minimum quantity</p>\r\n" + //
				"    </xsl:if>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 30, 37), Read), // reference in comparison (with $)
				hl(r(5, 23, 31), Write)); // declaration (with quotes)
	}

	@Test
	public void variable_in_arithmetic() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"basePrice\" select=\"100\"/>\r\n" + //
				"    <xsl:value-of select=\"$baseP|rice * 1.2\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 26, 36), Read), // reference in arithmetic (with $)
				hl(r(5, 23, 34), Write)); // declaration (with quotes)
	}

	@Test
	public void variable_in_union() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"items\" select=\"lines/line\"/>\r\n" + //
				"    <xsl:value-of select=\"$it|ems | total\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 26, 32), Read), // reference in union (with $)
				hl(r(5, 23, 30), Write)); // declaration (with quotes)
	}

	@Test
	public void variable_in_predicate() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"pos\" select=\"2\"/>\r\n" + //
				"    <xsl:value-of select=\"lines/line[$p|os]\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 37, 41), Read), // reference in predicate (with $)
				hl(r(5, 23, 28), Write)); // declaration (with quotes)
	}

	@Test
	public void variable_shadowing() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"2.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:variable name=\"value\" select=\"10\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"value\" select=\"20\"/>\r\n" + //
				"    <xsl:value-of select=\"$val|ue\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(7, 26, 32), Read), // reference
				hl(r(6, 23, 30), Write)); // local variable declaration (shadows global)
	}

	@Test
	public void variable_xslt_30_arrow_operator() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"items\" select=\"lines/line\"/>\r\n" + //
				"    <xsl:value-of select=\"$it|ems ! string(reference)\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 26, 32), Read), // reference in arrow operator (with $)
				hl(r(5, 23, 30), Write)); // declaration (with quotes)
	}

	@Test
	public void function_declaration_highlight() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:function name=\"cal|cTotal\" as=\"xs:decimal\">\r\n" + //
				"    <xsl:param name=\"items\" as=\"node()*\"/>\r\n" + //
				"    <xsl:sequence select=\"sum($items/@price)\"/>\r\n" + //
				"  </xsl:function>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"calcTotal(lines/line)\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(4, 22, 31), Write), // declaration name="calcTotal" (with quotes) - cursor here
				hl(r(9, 26, 35), Read)); // function call calcTotal(...)
	}

	@Test
	public void function_multiple_calls() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:function name=\"for|mat\" as=\"xs:string\">\r\n" + //
				"    <xsl:param name=\"value\" as=\"xs:string\"/>\r\n" + //
				"    <xsl:sequence select=\"upper-case($value)\"/>\r\n" + //
				"  </xsl:function>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:variable name=\"name\" select=\"format(name)\"/>\r\n" + //
				"    <xsl:variable name=\"desc\" select=\"format(description)\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(4, 22, 28), Write), // declaration name="format" (with quotes) - cursor here
				hl(r(9, 38, 44), Read), // first function call format(...)
				hl(r(10, 38, 44), Read)); // second function call format(...)
	}

	@Test
	public void function_call_highlight() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:function name=\"double\" as=\"xs:integer\">\r\n" + //
				"    <xsl:param name=\"value\" as=\"xs:integer\"/>\r\n" + //
				"    <xsl:sequence select=\"$value * 2\"/>\r\n" + //
				"  </xsl:function>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"dou|ble(quantity)\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(9, 26, 32), Read), // function call double(...) - cursor here
				hl(r(4, 21, 29), Write)); // declaration name="double" (with quotes)
	}

	@Test
	public void function_in_nested_expression() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:function name=\"max\" as=\"xs:decimal\">\r\n" + //
				"    <xsl:param name=\"values\" as=\"xs:decimal*\"/>\r\n" + //
				"    <xsl:sequence select=\"$values[last()]\"/>\r\n" + //
				"  </xsl:function>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:if test=\"quantity gt ma|x(prices)\">\r\n" + //
				"      <p>High value</p>\r\n" + //
				"    </xsl:if>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(9, 30, 33), Read), // function call max(...) - cursor here
				hl(r(4, 21, 26), Write)); // declaration name="max" (with quotes)
	}

	@Test
	public void variable_in_function_body() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:function name=\"double\" as=\"xs:integer\">\r\n" + //
				"    <xsl:param name=\"value\" as=\"xs:integer\"/>\r\n" + //
				"    <xsl:sequence select=\"$val|ue * 2\"/>\r\n" + //
				"  </xsl:function>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(6, 26, 32), Read), // param reference $value in select - cursor here
				hl(r(5, 20, 27), Write)); // param declaration name="value" (with quotes)
	}

	@Test
	public void nested_function_calls() throws BadLocationException, MalformedURIException {
		String orderXsd = getFileUri("xsl/order.xsd");
		String xsl = "<xsl:stylesheet version=\"3.0\"\r\n" + //
				"    xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\"\r\n" + //
				"    xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"  <xsl:import-schema schema-location=\"" + orderXsd + "\"/>\r\n" + //
				"  <xsl:function name=\"add\" as=\"xs:integer\">\r\n" + //
				"    <xsl:param name=\"a\" as=\"xs:integer\"/>\r\n" + //
				"    <xsl:param name=\"b\" as=\"xs:integer\"/>\r\n" + //
				"    <xsl:sequence select=\"$a + $b\"/>\r\n" + //
				"  </xsl:function>\r\n" + //
				"  <xsl:function name=\"addDouble\" as=\"xs:integer\">\r\n" + //
				"    <xsl:param name=\"n\" as=\"xs:integer\"/>\r\n" + //
				"    <xsl:sequence select=\"add($n, $n)\"/>\r\n" + //
				"  </xsl:function>\r\n" + //
				"  <xsl:template match=\"order\">\r\n" + //
				"    <xsl:value-of select=\"addDouble(qua|ntity)\"/>\r\n" + //
				"  </xsl:template>\r\n" + //
				"</xsl:stylesheet>";

		testHighlightsFor(xsl, //
				hl(r(14, 36, 44), Read)); // element reference quantity in select
	}
}
