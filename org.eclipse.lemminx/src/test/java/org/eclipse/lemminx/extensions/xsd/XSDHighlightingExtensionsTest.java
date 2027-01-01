/*******************************************************************************
* Copyright (c) 2019 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.extensions.xsd;

import static org.eclipse.lemminx.XMLAssert.hl;
import static org.eclipse.lemminx.XMLAssert.r;
import static org.eclipse.lemminx.XMLAssert.testHighlightsFor;
import static org.eclipse.lsp4j.DocumentHighlightKind.Read;
import static org.eclipse.lsp4j.DocumentHighlightKind.Write;

import org.eclipse.lemminx.AbstractCacheBasedTest;
import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Test;

/**
 * XSD Highlighting tests.
 *
 * @author Angelo ZERR
 */
public class XSDHighlightingExtensionsTest extends AbstractCacheBasedTest {

	@Test
	public void highlightingOnElementType() throws BadLocationException {
		// highlighting on xs:element/@type
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" targetNamespace=\"http://www.w3.org/2001/XMLSchema\">\r\n"
				+ //
				"	<xs:element name=\"elt\" type=\"x|s:aComplexType\" />\r\n" + // <- set cursor at xs:element/@type
																					// attribute
				"	<xs:complexType name=\"aComplexType\">\r\n" + // <- xs:complexType/@name is highlighted
				"		<xs:simpleContent>\r\n" + //
				"			<xs:extension base=\"xs:aSimpleTypeA\"></xs:extension>\r\n" + //
				"		</xs:simpleContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"	\r\n" + //
				"	<xs:complexType name=\"aComplexType2\">\r\n" + //
				"		<xs:complexContent>\r\n" + //
				"			<xs:extension base=\"xs:aComplexType\"></xs:extension>\r\n" + //
				"		</xs:complexContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"\r\n" + //
				"	<xs:simpleType name=\"aSimpleTypeA\">\r\n" + //
				"		<xs:restriction base=\"xs:ENTITIES\">\r\n" + //
				"		</xs:restriction>\r\n" + //
				"	</xs:simpleType>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(2, 29, 2, 46), Read), hl(r(3, 22, 3, 36), Write));
	}

	@Test
	public void highlightingOnElementType2() throws BadLocationException {
		// highlighting on xs:element/@type
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" targetNamespace=\"http://www.w3.org/2001/XMLSchema\">\r\n"
				+ //
				"	<xs:element name=\"elt\" type=\"x|s:aComplexType\" />\r\n" + // <- set cursor at xs:element/@type
																					// attribute
				"	<xs:complexType name=\"aComplexType\">\r\n" + // <- xs:complexType/@name is highlighted
				"		<xs:simpleContent>\r\n" + //
				"			<xs:extension base=\"xs:aSimpleTypeA\"></xs:extension>\r\n" + //
				"		</xs:simpleContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"	\r\n" + //
				"	<xs:complexType name=\"aComplexType2\">\r\n" + //
				"		<xs:complexContent>\r\n" + //
				"			<xs:extension base=\"xs:aComplexType\"></xs:extension>\r\n" + //
				"		</xs:complexContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"\r\n" + //
				"	<xs:simpleType name=\"aSimpleTypeA\">\r\n" + //
				"		<xs:restriction base=\"xs:ENTITIES\">\r\n" + //
				"		</xs:restriction>\r\n" + //
				"	</xs:simpleType>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(2, 29, 2, 46), Read), hl(r(3, 22, 3, 36), Write));
	}

	@Test
	public void highlightingOnComplexTypeName() throws BadLocationException {
		// highlighting on xs:complexType/@name
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" targetNamespace=\"http://www.w3.org/2001/XMLSchema\">\r\n"
				+ //
				"	<xs:element name=\"elt\" type=\"xs:aComplexType\" />\r\n" + // <-
				"	<xs:complexType name=\"aC|omplexType\">\r\n" + // <- set cursor at xs:complexType/@name
				// attribute
				"		<xs:simpleContent>\r\n" + //
				"			<xs:extension base=\"xs:aSimpleTypeA\"></xs:extension>\r\n" + //
				"		</xs:simpleContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"	\r\n" + //
				"	<xs:complexType name=\"aComplexType2\">\r\n" + //
				"		<xs:complexContent>\r\n" + //
				"			<xs:extension base=\"xs:aComplexType\"></xs:extension>\r\n" + //
				"		</xs:complexContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"\r\n" + //
				"	<xs:simpleType name=\"aSimpleTypeA\">\r\n" + //
				"		<xs:restriction base=\"xs:ENTITIES\">\r\n" + //
				"		</xs:restriction>\r\n" + //
				"	</xs:simpleType>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(3, 23, 3, 35), Write), //
				hl(r(2, 29, 2, 46), Read), //
				hl(r(11, 22, 11, 39), Read));
	}

	@Test
	public void highlightingOnSimpleTypeName() throws BadLocationException {
		// highlighting on xs:simpleType/@name
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" targetNamespace=\"http://www.w3.org/2001/XMLSchema\">\r\n"
				+ //
				"	<xs:element name=\"elt\" type=\"xs:aComplexType\" />\r\n" + // <-
				"	<xs:complexType name=\"aComplexType\">\r\n" + //
				// attribute
				"		<xs:simpleContent>\r\n" + //
				"			<xs:extension base=\"xs:aSimpleTypeA\"></xs:extension>\r\n" + //
				"		</xs:simpleContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"	\r\n" + //
				"	<xs:complexType name=\"aComplexType2\">\r\n" + //
				"		<xs:complexContent>\r\n" + //
				"			<xs:extension base=\"xs:aComplexType\"></xs:extension>\r\n" + //
				"		</xs:complexContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"\r\n" + //
				"	<xs:simpleType name=\"a|SimpleTypeA\">\r\n" + // <- set cursor at xs:simpleType/@name
				"		<xs:restriction base=\"xs:ENTITIES\">\r\n" + //
				"		</xs:restriction>\r\n" + //
				"	</xs:simpleType>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(15, 22, 15, 34), Write), //
				hl(r(5, 22, 5, 39), Read));
	}

	@Test
	public void highlightingOnKeyName() throws BadLocationException {
		// highlighting on xs:key/@name
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:element name=\"root\">\r\n" + //
				"		<xs:key name=\"p|k\">\r\n" + //
				"			<xs:selector xpath=\"item\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:key>\r\n" + //
				"		<xs:keyref name=\"fk\" refer=\"pk\">\r\n" + //
				"			<xs:selector xpath=\"ref\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:keyref>\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(3, 16, 3, 18), Write), //
				hl(r(7, 29, 7, 33), Read));
	}

	@Test
	public void noHighlightOnKeyId() throws BadLocationException {
		// xs:key/@id is not the name of the identity constraint
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:element name=\"root\">\r\n" + //
				"		<xs:key name=\"pk\" id=\"o|ther\">\r\n" + //
				"			<xs:selector xpath=\"item\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:key>\r\n" + //
				"		<xs:keyref name=\"fk\" refer=\"other\">\r\n" + //
				"			<xs:selector xpath=\"ref\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:keyref>\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml);
	}

	@Test
	public void highlightingOnAttributeGroupName() throws BadLocationException {
		// highlighting on xs:attributeGroup/@name
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" defaultAttributes=\"common\">\r\n" + //
				"	<xs:attributeGroup name=\"com|mon\">\r\n" + //
				"		<xs:attribute name=\"id\" type=\"xs:ID\" />\r\n" + //
				"	</xs:attributeGroup>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(2, 26, 2, 32), Write), //
				hl(r(1, 73, 1, 81), Read));
	}

	@Test
	public void highlightingOnAttributeNameFromXSD() throws BadLocationException {
		// highlighting on xs:attribute/@name → highlights XPath usages including @
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"name\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:attribute name=\"pr|ice\" type=\"xs:decimal\"/>\r\n" + // <- cursor on xs:attribute/@name
				"    <xs:assert test=\"@price > 0\"/>\r\n" + // <- @price highlighted (full attribute step)
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(8, 24, 8, 29), Write), hl(r(9, 21, 9, 27), Read));
	}

	@Test
	public void highlightingOnAttributeNameFromXPath() throws BadLocationException {
		// highlighting on @price in XPath → highlights clicked usage +
		// xs:attribute/@name
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:complexType name=\"Item\">\r\n" + //
				"    <xs:sequence>\r\n" + //
				"      <xs:element name=\"name\" type=\"xs:string\"/>\r\n" + //
				"    </xs:sequence>\r\n" + //
				"    <xs:attribute name=\"price\" type=\"xs:decimal\"/>\r\n" + // <- xs:attribute/@name highlighted
																				// (Read)
				"    <xs:assert test=\"@pri|ce > 0\"/>\r\n" + // <- cursor on @price in XPath (Write, includes @)
				"  </xs:complexType>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(9, 21, 9, 27), Read), hl(r(8, 23, 8, 30), Write));
	}

	@Test
	public void highlightingOnElementInComplexXPath() throws BadLocationException {
		// highlighting on element name in complex XPath expression like
		// count(lignes/ligne)
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"    xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\"\r\n" + //
				"    vc:minVersion=\"1.1\">\r\n" + //
				"  <xs:element name=\"root\">\r\n" + //
				"    <xs:complexType>\r\n" + //
				"      <xs:sequence>\r\n" + //
				"        <xs:element name=\"lignes\">\r\n" + // <- xs:element/@name highlighted (Read)
				"          <xs:complexType>\r\n" + //
				"            <xs:sequence>\r\n" + //
				"              <xs:element name=\"ligne\" type=\"xs:string\" maxOccurs=\"unbounded\"/>\r\n" + //
				"            </xs:sequence>\r\n" + //
				"          </xs:complexType>\r\n" + //
				"        </xs:element>\r\n" + //
				"      </xs:sequence>\r\n" + //
				"      <xs:assert test=\"count(lig|nes/ligne) ge 1\"/>\r\n" + // <- cursor on "lignes" in XPath (Write)
				"    </xs:complexType>\r\n" + //
				"  </xs:element>\r\n" + //
				"</xs:schema>";
		testHighlightsFor(xml, hl(r(15, 29, 15, 35), Read), hl(r(7, 25, 7, 33), Write));
	}

	@Test
	public void noHighlightOnRefWithoutValue() throws BadLocationException {
		// highlighting on xs:simpleType/@name
		String xml = "<?xml version=\"1.0\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"\r\n" + //
				"	<xs:element name=\"resources\">\r\n" + //
				"		<xs:complexType>\r\n" + //
				"			<xs:sequence>\r\n" + //
				"				<xs:element re|f"; //
		testHighlightsFor(xml);
	}

	@Test
	public void highlightWithXSInclude() throws BadLocationException {
		// - SchemaA includes SchemaB (which defines 'TypeFromB' xs:element)
		// - SchemaB includes SchemaC (which defines 'TypeFromC' xs:element)

		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema id=\"tns\" xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" elementFormDefault=\"qualified\" attributeFormDefault=\"unqualified\">\r\n"
				+ //
				"	<xs:include schemaLocation=\"src/test/resources/xsd/SchemaB.xsd\" />\r\n" + //
				"  \r\n" + //
				"	<xs:complexType name=\"Bar\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"TypeFr|omB\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>";
		// TypeFromB is defined in the SchemaB, don't highlight it
		testHighlightsFor(xml, hl(r(6, 19, 6, 30), Read));

	}
}
