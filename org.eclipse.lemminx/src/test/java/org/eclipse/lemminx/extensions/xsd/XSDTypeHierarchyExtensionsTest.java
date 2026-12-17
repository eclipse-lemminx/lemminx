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
package org.eclipse.lemminx.extensions.xsd;

import static org.eclipse.lemminx.XMLAssert.assertTypeHierarchyItems;
import static org.eclipse.lemminx.XMLAssert.r;
import static org.eclipse.lemminx.XMLAssert.testPrepareTypeHierarchyFor;
import static org.eclipse.lemminx.XMLAssert.testSubtypesFor;
import static org.eclipse.lemminx.XMLAssert.testSupertypesFor;
import static org.eclipse.lemminx.XMLAssert.thi;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Paths;
import java.util.function.Consumer;

import org.eclipse.lemminx.AbstractCacheBasedTest;
import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.extensions.index.WorkspaceIndex;
import org.eclipse.lemminx.services.XMLLanguageService;
import org.eclipse.lsp4j.SymbolKind;
import org.eclipse.lsp4j.TypeHierarchyItem;
import org.junit.jupiter.api.Test;

/**
 * XSD type hierarchy tests.
 *
 */
public class XSDTypeHierarchyExtensionsTest extends AbstractCacheBasedTest {

	@Test
	public void prepareOnComplexTypeName() throws BadLocationException {
		// prepare on |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Sha|pe\"/>\r\n" + //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd",
				thi("Shape", SymbolKind.Class, null, "test.xsd", r(1, 0, 1, 30), r(1, 21, 1, 28)));
	}

	@Test
	public void prepareOnSimpleTypeName() throws BadLocationException {
		// prepare on |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:simpleType name=\"Str|ingId\"><xs:restriction base=\"xs:string\"/></xs:simpleType>\r\n" + //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd", thi("StringId", SymbolKind.TypeParameter, "restricts xs:string",
				"test.xsd", r(1, 0, 1, 81), r(1, 20, 1, 30)));
	}

	@Test
	public void prepareOnEnumeration() throws BadLocationException {
		// prepare on |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:simpleType name=\"Col|or\"><xs:restriction base=\"xs:string\"><xs:enumeration value=\"red\"/></xs:restriction></xs:simpleType>\r\n"
				+ //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd", thi("Color", SymbolKind.Enum, "restricts xs:string", "test.xsd",
				r(1, 0, 1, 123), r(1, 20, 1, 27)));
	}

	@Test
	public void prepareOnEnumerationWithoutBase() throws BadLocationException {
		// prepare on |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:simpleType name=\"Si|ze\"><xs:restriction><xs:simpleType><xs:restriction base=\"xs:string\"/></xs:simpleType><xs:enumeration value=\"S\"/></xs:restriction></xs:simpleType>\r\n"
				+ //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd",
				thi("Size", SymbolKind.Enum, null, "test.xsd", r(1, 0, 1, 168), r(1, 20, 1, 26)));
	}

	@Test
	public void prepareWithEmptyBase() throws BadLocationException {
		// prepare on |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Sha|pe\"><xs:complexContent><xs:extension base=\"\"/></xs:complexContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd",
				thi("Shape", SymbolKind.Class, null, "test.xsd", r(1, 0, 1, 108), r(1, 21, 1, 28)));
	}

	@Test
	public void prepareOnRedefinedType() throws BadLocationException {
		// prepare on |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:redefine schemaLocation=\"src/test/resources/xsd/typeHierarchy/Root.xsd\"><xs:complexType name=\"Ro|ot\"><xs:complexContent><xs:extension base=\"Root\"/></xs:complexContent></xs:complexType></xs:redefine>\r\n"
				+ //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd",
				thi("Root", SymbolKind.Class, "extends Root", "test.xsd", r(1, 76, 1, 187), r(1, 97, 1, 103)));
	}

	@Test
	public void prepareOnOverridingType() throws BadLocationException {
		// prepare on |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:override schemaLocation=\"src/test/resources/xsd/typeHierarchy/Base.xsd\"><xs:complexType name=\"Sha|pe\"><xs:complexContent><xs:extension base=\"Root\"/></xs:complexContent></xs:complexType></xs:override>\r\n"
				+ //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd",
				thi("Shape", SymbolKind.Class, "extends Root", "test.xsd", r(1, 76, 1, 188), r(1, 97, 1, 104)));
	}

	@Test
	public void noPrepareOutsideTypeName() throws BadLocationException {
		// element name
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:element name=\"Sha|pe\"/>\r\n" + //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd");

		// name without value
		xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType na|me />\r\n" + //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd");

		// empty name
		xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"|\" />\r\n" + //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd");

		// local type is not referenceable
		xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:element name=\"a\"><xs:complexType name=\"Sha|pe\"/></xs:element>\r\n" + //
				"</xs:schema>";
		testPrepareTypeHierarchyFor(xml, "test.xsd");

		// not a XSD file
		xml = "<schema>\r\n" + //
				"<complexType name=\"Sha|pe\"/>\r\n" + //
				"</schema>";
		testPrepareTypeHierarchyFor(xml, "test.xml");
	}

	@Test
	public void supertypesWithExtension() throws BadLocationException {
		// supertypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Shape\"/>\r\n" + //
				"<xs:complexType name=\"Rectan|gle\">\r\n" + //
				"<xs:complexContent>\r\n" + //
				"<xs:extension base=\"Shape\"/>\r\n" + //
				"</xs:complexContent>\r\n" + //
				"</xs:complexType>\r\n" + //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd",
				thi("Shape", SymbolKind.Class, null, "test.xsd", r(1, 0, 1, 30), r(1, 21, 1, 28)));
	}

	@Test
	public void supertypesWithRestriction() throws BadLocationException {
		// supertypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Shape\"/>\r\n" + //
				"<xs:complexType name=\"Rectangle\">\r\n" + //
				"<xs:complexContent>\r\n" + //
				"<xs:extension base=\"Shape\"/>\r\n" + //
				"</xs:complexContent>\r\n" + //
				"</xs:complexType>\r\n" + //
				"<xs:complexType name=\"Squ|are\">\r\n" + //
				"<xs:complexContent>\r\n" + //
				"<xs:restriction base=\"Rectangle\"/>\r\n" + //
				"</xs:complexContent>\r\n" + //
				"</xs:complexType>\r\n" + //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd",
				thi("Rectangle", SymbolKind.Class, "extends Shape", "test.xsd", r(2, 0, 6, 17), r(2, 21, 2, 32)));
	}

	@Test
	public void supertypesWithSimpleContent() throws BadLocationException {
		// xs:simpleContent/xs:extension targets a xs:simpleType
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:simpleType name=\"Id\"><xs:restriction base=\"xs:string\"/></xs:simpleType>\r\n" + //
				"<xs:complexType name=\"Pri|ce\"><xs:simpleContent><xs:extension base=\"Id\"/></xs:simpleContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd", thi("Id", SymbolKind.TypeParameter, "restricts xs:string", "test.xsd",
				r(1, 0, 1, 75), r(1, 20, 1, 24)));

		// xs:simpleContent/xs:restriction targets a xs:complexType
		xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Price\"><xs:simpleContent><xs:extension base=\"xs:string\"/></xs:simpleContent></xs:complexType>\r\n"
				+ //
				"<xs:complexType name=\"Sho|rt\"><xs:simpleContent><xs:restriction base=\"Price\"/></xs:simpleContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd", thi("Price", SymbolKind.Class, "extends xs:string", "test.xsd",
				r(1, 0, 1, 115), r(1, 21, 1, 28)));
	}

	@Test
	public void noSupertypesWithBuiltInBase() throws BadLocationException {
		// supertypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:simpleType name=\"Str|ingId\"><xs:restriction base=\"xs:string\"/></xs:simpleType>\r\n" + //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd");
	}

	@Test
	public void supertypesWithTargetNamespacePrefix() throws BadLocationException {
		// supertypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" xmlns:tns=\"http://a\" targetNamespace=\"http://a\">\r\n"
				+ //
				"<xs:complexType name=\"Shape\"/>\r\n" + //
				"<xs:complexType name=\"Rectan|gle\">\r\n" + //
				"<xs:complexContent>\r\n" + //
				"<xs:extension base=\"tns:Shape\"/>\r\n" + //
				"</xs:complexContent>\r\n" + //
				"</xs:complexType>\r\n" + //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd",
				thi("Shape", SymbolKind.Class, null, "test.xsd", r(1, 0, 1, 30), r(1, 21, 1, 28)));
	}

	@Test
	public void supertypesInIncludedSchemas() throws BadLocationException {
		// supertypes of |
		String baseURI = Paths.get("src/test/resources/xsd/typeHierarchy/Base.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:include schemaLocation=\"src/test/resources/xsd/typeHierarchy/Base.xsd\"/>\r\n" + //
				"<xs:complexType name=\"Rectan|gle\"><xs:complexContent><xs:extension base=\"Shape\"/></xs:complexContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd",
				thi("Shape", SymbolKind.Class, "extends Root", baseURI, r(3, 1, 7, 18), r(3, 22, 3, 29)));
	}

	@Test
	public void supertypesInImportedSchemas() throws BadLocationException {
		// supertypes of |
		String importedURI = Paths.get("src/test/resources/xsd/typeHierarchy/Imported.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" xmlns:imp=\"http://imported\">\r\n" + //
				"<xs:import namespace=\"http://imported\" schemaLocation=\"src/test/resources/xsd/typeHierarchy/Imported.xsd\"/>\r\n"
				+ //
				"<xs:complexType name=\"Rectan|gle\"><xs:complexContent><xs:extension base=\"imp:Imported\"/></xs:complexContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd",
				thi("Imported", SymbolKind.Class, null, importedURI, r(2, 1, 2, 35), r(2, 22, 2, 32)));
	}

	@Test
	public void supertypesOfRedefinedType() throws BadLocationException {
		// supertypes of |
		String rootURI = Paths.get("src/test/resources/xsd/typeHierarchy/Root.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:redefine schemaLocation=\"src/test/resources/xsd/typeHierarchy/Root.xsd\"><xs:complexType name=\"Ro|ot\"><xs:complexContent><xs:extension base=\"Root\"/></xs:complexContent></xs:complexType></xs:redefine>\r\n"
				+ //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd",
				thi("Root", SymbolKind.Class, null, rootURI, r(2, 1, 2, 31), r(2, 22, 2, 28)));
	}

	@Test
	public void supertypesOfOverridingType() throws BadLocationException {
		// supertypes of |
		String rootURI = Paths.get("src/test/resources/xsd/typeHierarchy/Root.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:override schemaLocation=\"src/test/resources/xsd/typeHierarchy/Base.xsd\"><xs:complexType name=\"Sha|pe\"><xs:complexContent><xs:extension base=\"Root\"/></xs:complexContent></xs:complexType></xs:override>\r\n"
				+ //
				"</xs:schema>";
		testSupertypesFor(xml, "test.xsd",
				thi("Root", SymbolKind.Class, null, rootURI, r(2, 1, 2, 31), r(2, 22, 2, 28)));
	}

	@Test
	public void supertypesWithoutDocumentProvider() {
		// supertypes of Shape in Base.xsd, without a document provider
		String rootURI = Paths.get("src/test/resources/xsd/typeHierarchy/Root.xsd").toUri().toString();
		String baseURI = Paths.get("src/test/resources/xsd/typeHierarchy/Base.xsd").toUri().toString();
		TypeHierarchyItem item = thi("Shape", SymbolKind.Class, "extends Root", baseURI, r(3, 1, 7, 18),
				r(3, 22, 3, 29));
		assertTypeHierarchyItems(new XMLLanguageService().findSupertypes(item, () -> {
		}), thi("Root", SymbolKind.Class, null, rootURI, r(2, 1, 2, 31), r(2, 22, 2, 28)));
	}

	@Test
	public void subtypes() throws BadLocationException {
		// subtypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Sha|pe\"/>\r\n" + //
				"<xs:complexType name=\"Rectangle\">\r\n" + //
				"<xs:complexContent>\r\n" + //
				"<xs:extension base=\"Shape\"/>\r\n" + //
				"</xs:complexContent>\r\n" + //
				"</xs:complexType>\r\n" + //
				"<xs:complexType name=\"Square\">\r\n" + //
				"<xs:complexContent>\r\n" + //
				"<xs:restriction base=\"Rectangle\"/>\r\n" + //
				"</xs:complexContent>\r\n" + //
				"</xs:complexType>\r\n" + //
				"<xs:complexType name=\"Circle\"><xs:complexContent><xs:extension base=\"Shape\"/></xs:complexContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSubtypesFor(xml, "test.xsd",
				thi("Rectangle", SymbolKind.Class, "extends Shape", "test.xsd", r(2, 0, 6, 17), r(2, 21, 2, 32)),
				thi("Circle", SymbolKind.Class, "extends Shape", "test.xsd", r(12, 0, 12, 114), r(12, 21, 12, 29)));
	}

	@Test
	public void subtypesOfSimpleType() throws BadLocationException {
		// subtypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:simpleType name=\"Str|ingId\"><xs:restriction base=\"xs:string\"/></xs:simpleType>\r\n" + //
				"<xs:simpleType name=\"ShortId\"><xs:restriction base=\"StringId\"/></xs:simpleType>\r\n" + //
				"</xs:schema>";
		testSubtypesFor(xml, "test.xsd", thi("ShortId", SymbolKind.TypeParameter, "restricts StringId", "test.xsd",
				r(2, 0, 2, 79), r(2, 20, 2, 29)));
	}

	@Test
	public void subtypesWithSimpleContentRestriction() throws BadLocationException {
		// subtypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Pri|ce\"><xs:simpleContent><xs:extension base=\"xs:string\"/></xs:simpleContent></xs:complexType>\r\n"
				+ //
				"<xs:complexType name=\"Short\"><xs:simpleContent><xs:restriction base=\"Price\"/></xs:simpleContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSubtypesFor(xml, "test.xsd", thi("Short", SymbolKind.Class, "restricts Price", "test.xsd",
				r(2, 0, 2, 113), r(2, 21, 2, 28)));
	}

	@Test
	public void subtypesOfRedefinedType() throws BadLocationException {
		// subtypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:redefine schemaLocation=\"src/test/resources/xsd/typeHierarchy/Root.xsd\"><xs:complexType name=\"Ro|ot\"><xs:complexContent><xs:extension base=\"Root\"/></xs:complexContent></xs:complexType></xs:redefine>\r\n"
				+ //
				"<xs:complexType name=\"Square\"><xs:complexContent><xs:extension base=\"Root\"/></xs:complexContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSubtypesFor(xml, "test.xsd",
				thi("Square", SymbolKind.Class, "extends Root", "test.xsd", r(2, 0, 2, 113), r(2, 21, 2, 29)));
	}

	@Test
	public void subtypesOfOverridingType() throws BadLocationException {
		// subtypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:override schemaLocation=\"src/test/resources/xsd/typeHierarchy/Base.xsd\"><xs:complexType name=\"Sha|pe\"><xs:complexContent><xs:extension base=\"Root\"/></xs:complexContent></xs:complexType></xs:override>\r\n"
				+ //
				"<xs:complexType name=\"Circle\"><xs:complexContent><xs:extension base=\"Shape\"/></xs:complexContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSubtypesFor(xml, "test.xsd",
				thi("Circle", SymbolKind.Class, "extends Shape", "test.xsd", r(2, 0, 2, 114), r(2, 21, 2, 29)));
	}

	@Test
	public void subtypesIgnoreTypeWithoutName() throws BadLocationException {
		// subtypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Sha|pe\"/>\r\n" + //
				"<xs:complexType name><xs:complexContent><xs:extension base=\"Shape\"/></xs:complexContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSubtypesFor(xml, "test.xsd");
	}

	@Test
	public void noSubtypes() throws BadLocationException {
		// subtypes of |
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Sha|pe\"/>\r\n" + //
				"</xs:schema>";
		testSubtypesFor(xml, "test.xsd");
	}

	@Test
	public void subtypesInIncludingSchemas() throws BadLocationException {
		// subtypes of | with Base.xsd which includes Root.xsd
		String rootURI = Paths.get("src/test/resources/xsd/typeHierarchy/Root.xsd").toUri().toString();
		String baseURI = Paths.get("src/test/resources/xsd/typeHierarchy/Base.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Ro|ot\"/>\r\n" + //
				"</xs:schema>";
		testSubtypesFor(xml, rootURI, indexFiles("Base.xsd"),
				thi("Shape", SymbolKind.Class, "extends Root", baseURI, r(3, 1, 7, 18), r(3, 22, 3, 29)));
	}

	@Test
	public void subtypesInImportingSchemas() throws BadLocationException {
		// subtypes of | with Importing.xsd which imports Imported.xsd
		String importedURI = Paths.get("src/test/resources/xsd/typeHierarchy/Imported.xsd").toUri().toString();
		String importingURI = Paths.get("src/test/resources/xsd/typeHierarchy/Importing.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" targetNamespace=\"http://imported\">\r\n"
				+ //
				"<xs:complexType name=\"Impor|ted\"/>\r\n" + //
				"</xs:schema>";
		testSubtypesFor(xml, importedURI, indexFiles("Importing.xsd"),
				thi("Car", SymbolKind.Class, "extends imp:Imported", importingURI, r(3, 1, 7, 18), r(3, 22, 3, 27)));
	}

	@Test
	public void subtypesInIndirectIncludingSchemas() throws BadLocationException {
		// subtypes of | with Top.xsd which includes Base.xsd which includes Root.xsd
		String rootURI = Paths.get("src/test/resources/xsd/typeHierarchy/Root.xsd").toUri().toString();
		String baseURI = Paths.get("src/test/resources/xsd/typeHierarchy/Base.xsd").toUri().toString();
		String topURI = Paths.get("src/test/resources/xsd/typeHierarchy/Top.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Ro|ot\"/>\r\n" + //
				"</xs:schema>";
		testSubtypesFor(xml, rootURI, indexFiles("Base.xsd", "Top.xsd"),
				thi("Shape", SymbolKind.Class, "extends Root", baseURI, r(3, 1, 7, 18), r(3, 22, 3, 29)),
				thi("Top", SymbolKind.Class, "extends Root", topURI, r(3, 1, 7, 18), r(3, 22, 3, 27)));
	}

	@Test
	public void subtypesInRedefiningSchemas() throws BadLocationException {
		// subtypes of | with Redefining.xsd which redefines Root.xsd
		String rootURI = Paths.get("src/test/resources/xsd/typeHierarchy/Root.xsd").toUri().toString();
		String redefiningURI = Paths.get("src/test/resources/xsd/typeHierarchy/Redefining.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Ro|ot\"/>\r\n" + //
				"</xs:schema>";
		testSubtypesFor(xml, rootURI, indexFiles("Redefining.xsd"),
				thi("Root", SymbolKind.Class, "extends Root", redefiningURI, r(3, 2, 7, 19), r(3, 23, 3, 29)));
	}

	@Test
	public void subtypesInOverridingSchemas() throws BadLocationException {
		// subtypes of | with Overriding.xsd which overrides Base.xsd which includes
		// Root.xsd
		String rootURI = Paths.get("src/test/resources/xsd/typeHierarchy/Root.xsd").toUri().toString();
		String baseURI = Paths.get("src/test/resources/xsd/typeHierarchy/Base.xsd").toUri().toString();
		String overridingURI = Paths.get("src/test/resources/xsd/typeHierarchy/Overriding.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Ro|ot\"/>\r\n" + //
				"</xs:schema>";
		testSubtypesFor(xml, rootURI, indexFiles("Base.xsd", "Overriding.xsd"),
				thi("Shape", SymbolKind.Class, "extends Root", baseURI, r(3, 1, 7, 18), r(3, 22, 3, 29)),
				thi("Shape", SymbolKind.Class, "extends Root", overridingURI, r(3, 2, 7, 19), r(3, 23, 3, 30)));
	}

	@Test
	public void noSubtypesOfOverriddenType() throws BadLocationException {
		// subtypes of | with Overriding.xsd which overrides Base.xsd: Circle extends
		// the Shape of Overriding.xsd, which replaces this one
		String baseURI = Paths.get("src/test/resources/xsd/typeHierarchy/Base.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:include schemaLocation=\"Root.xsd\"/>\r\n" + //
				"<xs:complexType name=\"Sha|pe\"><xs:complexContent><xs:extension base=\"Root\"/></xs:complexContent></xs:complexType>\r\n"
				+ //
				"</xs:schema>";
		testSubtypesFor(xml, baseURI, indexFiles("Overriding.xsd"));
	}

	@Test
	public void noSubtypesInNotIndexedSchemas() throws BadLocationException {
		// subtypes of | without indexing Base.xsd
		String rootURI = Paths.get("src/test/resources/xsd/typeHierarchy/Root.xsd").toUri().toString();
		String xml = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"<xs:complexType name=\"Ro|ot\"/>\r\n" + //
				"</xs:schema>";
		testSubtypesFor(xml, rootURI);
	}

	private static Consumer<XMLLanguageService> indexFiles(String... fileNames) {
		return service -> {
			WorkspaceIndex index = service.getComponent(WorkspaceIndex.class);
			for (String fileName : fileNames) {
				try {
					index.indexFile(Paths.get("src/test/resources/xsd/typeHierarchy", fileName));
				} catch (IOException e) {
					throw new UncheckedIOException(e);
				}
			}
		};
	}

}
