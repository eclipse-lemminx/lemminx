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

import static org.eclipse.lemminx.XMLAssert.assertHover;
import static org.eclipse.lemminx.XMLAssert.r;

import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Test;

/**
 * XSD 11 XPath hover tests.
 */
public class XSD11HoverTest {

	// XSD 1.1 xs:assert hover tests

	@Test
	public void element_hover_in_xsd_assert() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**customer** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 21, 29));
	}

	@Test
	public void attribute_hover_in_xsd_assert() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:attribute name=\"id\" type=\"xs:string\"/>\r\n" + //
				"    <xs:assert test=\"@i|d\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**@id** (xs:attribute)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(5, 22, 24));
	}

	@Test
	public void first_element_hover_in_nested_path() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**items** (xs:element)\n" + //
						"\n" + //
						"**Type:** `Items`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 21, 26));
	}

	@Test
	public void nested_element_hover_in_xsd_assert() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**item** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Items (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 27, 31));
	}

	@Test
	public void element_hover_inside_count_function() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**items** (xs:element)\n" + //
						"\n" + //
						"**Type:** `Items`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 27, 32));
	}

	@Test
	public void first_element_hover_inside_count_function() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(it|ems/item)\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**items** (xs:element)\n" + //
						"\n" + //
						"**Type:** `Items`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 27, 32));
	}

	@Test
	public void nested_element_hover_inside_count_function() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(items/it|em)\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**item** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Items (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 33, 37));
	}

	@Test
	public void nested_element_hover_inside_nested_functions() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(string-length(items/it|em))\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**item** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Items (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 47, 51));
	}

	@Test
	public void nested_attribute_hover() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**@id** (xs:attribute)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Use:** required  \n" + //
						"**Parent:** `Item (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 33, 35));
	}

	@Test
	public void element_hover_with_predicate() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**item** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Items (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 30, 34));
	}

	@Test
	public void element_hover_in_boolean_expression() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**item** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Items (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 48, 52));
	}

	@Test
	public void element_hover_with_inline_complex_type() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**customer** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `order`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(8, 23, 31));
	}

	@Test
	public void function_hover_in_xsd_assert() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"cou|nt(items)\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**count**(`$sequence as item()*`) as `xs:integer`\n" + //
						"\n" + //
						"Returns the number of items in the sequence.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-count)", //
				r(7, 21, 26));
	}

	@Test
	public void first_element_hover_in_three_level_path_with_count() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"lignes\" type=\"Lignes\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(lignes/ligne/reference) or li|gnes/ligne/reference\"/>\r\n" + //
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

		assertHover(xsd, //
				"order.xsd", //
				"**lignes** (xs:element)\n" + //
						"\n" + //
						"**Type:** `Lignes`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 54, 60));
	}

	@Test
	public void first_element_hover_in_three_level_path_with_count_v2() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"lignes\" type=\"Lignes\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(lignes/ligne) or li|gnes/ligne\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Lignes\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"ligne\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**lignes** (xs:element)\n" + //
						"\n" + //
						"**Type:** `Lignes`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 44, 50));
	}

	// ======================================================================
	// Edge cases: String literals with slashes
	// ======================================================================

	@Test
	public void testHoverAfterStringLiteralWithSlash() throws BadLocationException {
		// Test: //item[contains(name, "test/path")]/price
		// The slash inside the string should be ignored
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

		assertHover(xsd, //
				"order.xsd", //
				"**price** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:decimal`  \n" + //
						"**Parent:** `Item (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 55, 60));
	}

	// ======================================================================
	// Edge cases: Operators without spaces
	// ======================================================================

	@Test
	public void testHoverAfterOperatorWithoutSpace() throws BadLocationException {
		// Test: //item[price>5]/name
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

		assertHover(xsd, //
				"order.xsd", //
				"**name** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Item (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 35, 39));
	}

	@Test
	public void testHoverAfterAndOperatorWithoutSpace() throws BadLocationException {
		// Test: //item[count>0and active]/name
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"item[count>0and active]/na|me\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"name\" type=\"xs:string\"/>\r\n" + //
				"      <xs:element name=\"count\" type=\"xs:integer\"/>\r\n" + //
				"      <xs:element name=\"active\" type=\"xs:boolean\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**name** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Item (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
				"**Schema:** [order.xsd](order.xsd)", //
				r(7, 45, 49));
	}

	// ======================================================================
	// Edge cases: Arithmetic operators (-, *)
	// ======================================================================

	@Test
	public void testHoverAfterMinusOperator() throws BadLocationException {
		// Test: //item[price - 5]/name
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"item[price - 5] and item/na|me\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"name\" type=\"xs:string\"/>\r\n" + //
				"      <xs:element name=\"price\" type=\"xs:decimal\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**name** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Item (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 46, 50));
	}

	@Test
	public void testHoverAfterMultiplyOperator() throws BadLocationException {
		// Test: //item[price * 2]/name
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"item[price * 2] and item/na|me\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"name\" type=\"xs:string\"/>\r\n" + //
				"      <xs:element name=\"price\" type=\"xs:decimal\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**name** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Item (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 46, 50));
	}

	// ======================================================================
	// Edge cases: Compound operators (!=, <=, >=)
	// ======================================================================

	@Test
	public void testHoverAfterNotEqualsOperator() throws BadLocationException {
		// Test: //item[@price != 5]/name
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"item[@price != 5]/na|me\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"name\" type=\"xs:string\"/>\r\n" + //
				"      <xs:attribute name=\"price\" type=\"xs:decimal\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**name** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Item (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 39, 43));
	}

	// ======================================================================
	// Edge cases for attribute_hover_in_xsd_assert
	// ======================================================================

	@Test
	public void testAttributeHoverWithStringLiteral() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:attribute name=\"id\" type=\"xs:string\"/>\r\n" + //
				"    <xs:attribute name=\"status\" type=\"xs:string\"/>\r\n" + //
				"    <xs:assert test=\"contains(@id, 'test/path') and @stat|us\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**@status** (xs:attribute)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(6, 53, 59));
	}

	// ======================================================================
	// Edge cases for first_element_hover_in_nested_path
	// ======================================================================

	@Test
	public void testFirstElementInNestedPathWithOperator() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(items)>0 and it|ems/item\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**items** (xs:element)\n" + //
						"\n" + //
						"**Type:** `Items`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 40, 45));
	}

	// ======================================================================
	// Edge cases for nested_element_hover_in_xsd_assert
	// ======================================================================

	@Test
	public void testNestedElementHoverWithArithmetic() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(items)*2 and items/it|em\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**item** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Items (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 46, 50));
	}

	// ======================================================================
	// Edge cases for element_hover_inside_count_function
	// ======================================================================

	@Test
	public void testElementInsideCountWithStringLiteral() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"contains('test/path', 'test') and count(it|ems)\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**items** (xs:element)\n" + //
						"\n" + //
						"**Type:** `Items`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 61, 66));
	}

	// ======================================================================
	// Edge cases for nested_attribute_hover
	// ======================================================================

	@Test
	public void testNestedAttributeHoverWithCompoundOperator() throws BadLocationException {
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

		assertHover(xsd, //
				"order.xsd", //
				"**@id** (xs:attribute)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Use:** required  \n" + //
						"**Parent:** `Item (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 55, 57));
	}

	// ======================================================================
	// Edge cases for element_hover_with_predicate
	// ======================================================================

	@Test
	public void testElementWithPredicateAndOperator() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"items[1]!=null and items[1]/it|em\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**item** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `Items (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 49, 53));
	}

	// ======================================================================
	// Edge cases for element_hover_with_inline_complex_type
	// ======================================================================

	@Test
	public void testInlineComplexTypeWithStringLiteral() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:element name=\"order\">\r\n" + //
				"    <xs:complexType>\r\n" + //
				"      <xs:sequence>\r\n" + //
				"        <xs:element name=\"customer\" type=\"xs:string\"/>\r\n" + //
				"      </xs:sequence>\r\n" + //
				"      <xs:assert test=\"contains(customer, 'test/path') and cust|omer\"/>\r\n" + //
				"    </xs:complexType>\r\n" + //
				"  </xs:element>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**customer** (xs:element)\n" + //
						"\n" + //
						"**Type:** `xs:string`  \n" + //
						"**Parent:** `order`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(8, 59, 67));
	}

	// ======================================================================
	// Edge cases for function_hover_in_xsd_assert
	// ======================================================================

	@Test
	public void testFunctionHoverWithArithmeticOperator() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"cou|nt(items)*2>5\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xsd, //
				"order.xsd", //
				"**count**(`$sequence as item()*`) as `xs:integer`\n" + //
						"\n" + //
						"Returns the number of items in the sequence.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-count)", //
				r(7, 21, 26));
	}

	// ======================================================================
	// Edge cases for three_level_path tests
	// ======================================================================

	@Test
	public void testThreeLevelPathWithCompoundOperator() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"lignes\" type=\"Lignes\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"count(lignes/ligne/reference)<=10 or li|gnes/ligne/reference\"/>\r\n" + //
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

		assertHover(xsd, //
				"order.xsd", //
				"**lignes** (xs:element)\n" + //
						"\n" + //
						"**Type:** `Lignes`  \n" + //
						"**Parent:** `Order (type)`\n" + //
						"\n" + //
						"---\n" + //
						"\n" + //
						"**Schema:** [order.xsd](order.xsd)", //
				r(7, 58, 64));
	}
}
