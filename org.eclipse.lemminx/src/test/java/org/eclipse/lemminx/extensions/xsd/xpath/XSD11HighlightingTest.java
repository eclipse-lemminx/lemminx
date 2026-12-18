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

import static org.eclipse.lemminx.XMLAssert.hl;
import static org.eclipse.lemminx.XMLAssert.r;
import static org.eclipse.lemminx.XMLAssert.testHighlightsFor;
import static org.eclipse.lsp4j.DocumentHighlightKind.Read;
import static org.eclipse.lsp4j.DocumentHighlightKind.Write;

import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Test;

/**
 * XSD 1.1 XPath highlighting tests.
 */
public class XSD11HighlightingTest {

	// XSD 1.1 xs:assert highlighting tests

	@Test
	public void element_highlighting_in_xsd_assert() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"customer\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"cust|omer\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 21, 7, 29), Read), hl(r(5, 23, 5, 33), Write));
	}

	@Test
	public void attribute_highlighting_in_xsd_assert() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:attribute name=\"id\" type=\"xs:string\"/>\r\n" + //
				"    <xs:assert test=\"@i|d\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(5, 21, 5, 24), Read), hl(r(4, 23, 4, 27), Write));
	}

	@Test
	public void first_element_highlighting_in_nested_path() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"it|ems/item\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 21, 7, 26), Read), hl(r(5, 23, 5, 30), Write));
	}

	@Test
	public void nested_element_highlighting_in_xsd_assert() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"items/it|em\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 27, 7, 31), Read), hl(r(11, 23, 11, 29), Write));
	}

	@Test
	public void element_highlighting_inside_count_function() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(it|ems)\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 27, 7, 32), Read), hl(r(5, 23, 5, 30), Write));
	}

	@Test
	public void nested_attribute_highlighting() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"items/item/@i|d\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:attribute name=\"id\" type=\"xs:string\" use=\"required\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 32, 7, 35), Read), hl(r(15, 23, 15, 27), Write));
	}

	@Test
	public void element_highlighting_with_predicate() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"items[1]/it|em\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 30, 7, 34), Read), hl(r(11, 23, 11, 29), Write));
	}

	@Test
	public void element_highlighting_in_boolean_expression() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(items) > 0 and items/it|em\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 48, 7, 52), Read), hl(r(11, 23, 11, 29), Write));
	}

	@Test
	public void element_highlighting_with_inline_complex_type() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:element name=\"order\">\r\n" + //
				"    <xs:complexType>\r\n" + //
				"      <xs:sequence>\r\n" + //
				"        <xs:element name=\"customer\" type=\"xs:string\"/>\r\n" + //
				"      </xs:sequence>\r\n" + //
				"      <xs:assert test=\"cust|omer\"/>\r\n" + //
				"    </xs:complexType>\r\n" + //
				"  </xs:element>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(8, 23, 8, 31), Read), hl(r(6, 25, 6, 35), Write));
	}

	@Test
	public void first_element_highlighting_in_three_level_path() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"lignes\" type=\"Lignes\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"li|gnes/ligne/reference\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Lignes\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"ligne\" type=\"Ligne\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Ligne\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"reference\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 21, 7, 27), Read), hl(r(5, 23, 5, 31), Write));
	}

	// ======================================================================
	// Edge cases: String literals with slashes
	// ======================================================================

	@Test
	public void testHighlightingAfterStringLiteralWithSlash() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"item[contains(name, 'test/path')]/pri|ce\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"name\" type=\"xs:string\"/>\r\n" + //
				"      <xs:element name=\"price\" type=\"xs:decimal\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 55, 7, 60), Read), hl(r(12, 23, 12, 30), Write));
	}

	// ======================================================================
	// Edge cases: Operators without spaces
	// ======================================================================

	@Test
	public void testHighlightingAfterOperatorWithoutSpace() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"item[price>5]/na|me\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"name\" type=\"xs:string\"/>\r\n" + //
				"      <xs:element name=\"price\" type=\"xs:decimal\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 35, 7, 39), Read), hl(r(11, 23, 11, 29), Write));
	}

	@Test
	public void testHighlightingAfterCompoundOperator() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"items/item/@id>=5 and items/item/@i|d\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:attribute name=\"id\" type=\"xs:string\" use=\"required\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 32, 7, 35), Read), //
				hl(r(7, 54, 7, 57), Read), //
				hl(r(15, 23, 15, 27), Write));
	}

	// ======================================================================
	// Multiple occurrences highlighting
	// ======================================================================

	@Test
	public void testMultipleOccurrencesHighlighting() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(items) > 0 and it|ems/item\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(7, 27, 7, 32), Read), //
				hl(r(7, 42, 7, 47), Read), //
				hl(r(5, 23, 5, 30), Write));
	}

	// ======================================================================
	// Highlighting from xs:element/@name to XPath references
	// ======================================================================

	@Test
	public void highlightingOnElementNameFromSchema() throws BadLocationException {
		// Cursor on xs:element/@name should highlight XPath references
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"cust|omer\" type=\"xs:string\"/>\r\n" + // <- cursor on xs:element/@name
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"customer\"/>\r\n" + // <- XPath reference highlighted
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(5, 24, 5, 32), Write), hl(r(7, 21, 7, 29), Read));
	}

	@Test
	public void highlightingOnElementNameWithMultipleXPathReferences() throws BadLocationException {
		// Cursor on xs:element/@name with multiple XPath references
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"it|ems\" type=\"Items\"/>\r\n" + // <- cursor on xs:element/@name
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(items) > 0 and items/item\"/>\r\n" + // <- both "items" highlighted
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(5, 24, 5, 29), Write), //
				hl(r(7, 27, 7, 32), Read), //
				hl(r(7, 42, 7, 47), Read));
	}

	@Test
	public void highlightingOnAttributeNameFromSchema() throws BadLocationException {
		// Cursor on xs:attribute/@name should highlight XPath @attribute references
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:attribute name=\"i|d\" type=\"xs:string\"/>\r\n" + // <- cursor on xs:attribute/@name
				"    <xs:assert test=\"@id\"/>\r\n" + // <- @id highlighted
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(4, 24, 4, 26), Write), hl(r(5, 21, 5, 24), Read));
	}

	@Test
	public void highlightingOnNestedElementNameFromSchema() throws BadLocationException {
		// Cursor on nested xs:element/@name should highlight XPath path references
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"items/item\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"it|em\" type=\"xs:string\"/>\r\n" + // <- cursor on nested element name
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		testHighlightsFor(xsd, hl(r(11, 24, 11, 28), Write), hl(r(7, 27, 7, 31), Read));
	}
}
