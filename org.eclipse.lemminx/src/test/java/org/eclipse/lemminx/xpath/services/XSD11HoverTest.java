/*******************************************************************************
* Copyright (c) 2026 IBM Corporation and< others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     IBM Corporation - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.xpath.services;

import static org.eclipse.lemminx.XMLAssert.r;
import static org.eclipse.lemminx.xpath.XPathAssert.assertHover;

import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for XSD 1.1 hover on element/attribute declarations in XPath
 * expressions.
 * 
 * <p>
 * These tests verify that hovering over element or attribute names within
 * xs:assert XPath expressions displays the correct declaration information from
 * the XSD schema.
 * </p>
 */
public class XSD11HoverTest {

	private static final String XS_NS = "http://www.w3.org/2001/XMLSchema";

	@Test
	public void testHoverOnSimpleElement() throws BadLocationException {
		// Hover on "customer" in xs:assert test expression
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"customer\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"cust|omer\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xml, "**customer** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:string`  \n" + //
				"**Parent:** `Order (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(5, 21, 29));
	}

	@Test
	public void testHoverOnAttribute() throws BadLocationException {
		// Hover on "@id" in xs:assert test expression
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:attribute name=\"id\" type=\"xs:string\"/>\r\n" + //
				"    <xs:assert test=\"@i|d\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xml,
				"**@id** (xs:attribute)\n" + //
				"\n" + //
				"**Type:** `xs:string`  \n" + //
				"**Parent:** `Order (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(3, 22, 24));
	}

	@Test
	public void testHoverOnNestedElement() throws BadLocationException {
		// Hover on "price" in path expression "items/item/price"
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Order\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"items\" type=\"Items\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:assert test=\"items/item/pri|ce\"/>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Items\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"item\" type=\"Item\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"price\" type=\"xs:decimal\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";

		assertHover(xml,
				"**price** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:decimal`  \n" + //
				"**Parent:** `Item (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(5, 32, 37));
	}

	// ======================================================================
	// Edge cases: String literals with slashes
	// ======================================================================

	@Test
	public void testHoverAfterStringLiteralWithSlash() throws BadLocationException {
		// Test: //item[contains(name, "test/path")]/price
		// The slash inside the string should be ignored
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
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
		assertHover(xml,
				"**price** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:decimal`  \n" + //
				"**Parent:** `Item (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(5, 55, 60));
	}

	// ======================================================================
	// Edge cases: XPath comments - DISABLED (XPath comments not yet fully
	// supported)
	// ======================================================================

	// @Test
	// public void testHoverAfterXPathComment() throws BadLocationException {
	// // Test: //item (: comment with / :) /price
	// // Note: XPath comment handling is implemented but may need scanner support
	// String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\"
	// xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" "
	// + "vc:minVersion=\"1.1\">"
	// + " <xs:complexType name=\"Order\">"
	// + " <xs:sequence>"
	// + " <xs:element name=\"item\" type=\"Item\"/>"
	// + " </xs:sequence>"
	// + " <xs:assert test=\"item (: comment with / :) /pri|ce\"/>"
	// + " </xs:complexType>"
	// + " <xs:complexType name=\"Item\">"
	// + " <xs:sequence>"
	// + " <xs:element name=\"price\" type=\"xs:decimal\"/>"
	// + " </xs:sequence>"
	// + " </xs:complexType>"
	// + "</xs:schema>";
	// assertHover(xml, "**price** (xs:element)\n" +
	// "\n" +
	// "**Parent:** Item (type)\n" +
	// "\n" +
	// "**Type:** `xs:decimal`\n" +
	// "\n" +
	// "---\n" +
	// "\n" +
	// "**Schema:** [test.xsd](test.xsd)",
	// r(0, 280, 285));
	// }

	// ======================================================================
	// Edge cases: Operators without spaces
	// ======================================================================

	@Test
	public void testHoverAfterOperatorWithoutSpace() throws BadLocationException {
		// Test: //item[price>5]/name
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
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
		assertHover(xml,
				"**name** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:string`  \n" + //
				"**Parent:** `Item (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(5, 35, 39));
	}

	@Test
	public void testHoverAfterAndOperatorWithoutSpace() throws BadLocationException {
		// Test: //item[count>0and active]/name
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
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
		assertHover(xml,
				"**name** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:string`  \n" + //
				"**Parent:** `Item (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(5, 45, 49));
	}

	// ======================================================================
	// Edge cases: Arithmetic operators (-, *)
	// ======================================================================

	@Test
	public void testHoverAfterMinusOperator() throws BadLocationException {
		// Test: //item[price - 5]/name
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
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
		assertHover(xml, "**name** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:string`  \n" + //
				"**Parent:** `Item (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + "**Schema:** [test.xsd](test.xsd)");
	}

	@Test
	public void testHoverAfterMultiplyOperator() throws BadLocationException {
		// Test: //item[price * 2]/name
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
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
		assertHover(xml,
				"**name** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:string`  \n" + //
				"**Parent:** `Item (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(5, 46, 50));
	}

	// ======================================================================
	// Edge cases: Compound operators (!=, <=, >=)
	// ======================================================================

	@Test
	public void testHoverAfterNotEqualsOperator() throws BadLocationException {
		// Test: //item[@price != 5]/name
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" " + //
				"vc:minVersion=\"1.1\">\r\n" + //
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
		assertHover(xml,
				"**name** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:string`  \n" + //
				"**Parent:** `Item (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(5, 39, 43));
	}
}
