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

import static org.eclipse.lemminx.XMLAssert.ll;
import static org.eclipse.lemminx.XMLAssert.r;

import java.nio.file.Paths;

import org.eclipse.lemminx.AbstractCacheBasedTest;
import org.eclipse.lemminx.XMLAssert;
import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lsp4j.LocationLink;
import org.junit.jupiter.api.Test;

/**
 * XSD definition tests.
 *
 * @author Angelo ZERR
 */
public class XSDDefinitionExtensionsTest extends AbstractCacheBasedTest {

	@Test
	public void noXSDefinition() throws BadLocationException {
		// definition on |
		String xml = "<?xml version='1.0'?>\r\n" + //
				"<xs:sche|ma xmlns:xs='http://www.w3.org/2001/XMLSchema'>\r\n" + //
				"</xs:schema>"; //
		testDefinitionFor(xml, ll("test.xsd", r(1, 1, 1, 10), r(2, 2, 2, 11)));
	}

	@Test
	public void definitionOnElementType() throws BadLocationException {
		// definition on |
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" elementFormDefault=\"qualified\" attributeFormDefault=\"unqualified\">\r\n"
				+ //
				"	\r\n" + //
				"	<xs:element name=\"employee\" type=\"|fullpersoninfo\" />\r\n" + // here the definition is declared
																						// in complexType/@name =
																						// 'fullpersoninfo'
				"	\r\n" + //
				"	<xs:complexType name=\"fullpersoninfo\">	\r\n" + //
				"	</xs:complexType>\r\n" + //
				"	\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(3, 34, 3, 50), r(5, 22, 5, 38)));
	}

	@Test
	public void definitionOnExtensionBase() throws BadLocationException {
		// definition on |
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" elementFormDefault=\"qualified\" attributeFormDefault=\"unqualified\">\r\n"
				+ //
				"	\r\n" + //
				"	<xs:complexType name=\"personinfo\">\r\n" + //
				"		\r\n" + //
				"	</xs:complexType>\r\n" + //
				"	\r\n" + //
				"	<xs:complexType name=\"fullpersoninfo\">\r\n" + //
				"		<xs:complexContent>\r\n" + //
				"			<xs:extension base=\"|personinfo\">\r\n" + // // here the definition is declared in
																		// complexType/@name ='personinfo'
				"		\r\n" + //
				"			</xs:extension>\r\n" + //
				"		</xs:complexContent>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"	\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(9, 22, 9, 34), r(3, 22, 3, 34)));
	}

	@Test
	public void definitionWithTargetNamespace() throws BadLocationException {
		// completion on |
		String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\" ?>\r\n"
				+ "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" xmlns:tns=\"http://camel.apache.org/schema/spring\" elementFormDefault=\"qualified\" targetNamespace=\"http://camel.apache.org/schema/spring\" version=\"1.0\">\r\n"
				+ //
				"	\r\n" + //
				"	<xs:element name=\"aggregate\" type=\"|tns:aggregateDefinition\">\r\n" + // here the definition is
																								// declared in
																								// complexType/@name
																								// ='aggregateDefinition'
				"	</xs:element>\r\n" + //
				"	\r\n" + //
				"	<xs:complexType name=\"aggregateDefinition\">\r\n" + //
				"	</xs:complexType>\r\n" + //
				"	\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(3, 35, 3, 60), r(6, 22, 6, 43)));
	}

	@Test
	public void definitionOnElementRef() throws BadLocationException {
		// definition on | xs:element/@ref -> xs:element/@name
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" targetNamespace=\"http://www.w3.org/2001/XMLSchema\" version=\"1.0\">\r\n"
				+ //
				"	\r\n" + //
				"	<xs:group name=\"schemaTop\">\r\n" + //
				"		<xs:choice>\r\n" + //
				"			<xs:group ref=\"xs:redefinable\" />\r\n" + //
				"			<xs:element ref=\"xs:element\" />\r\n" + //
				"			<xs:element ref=\"xs:attribute\" />\r\n" + //
				"			<xs:element ref=\"|xs:notation\" />\r\n" + // here definition go to the
																		// elmeent/@name='notation'
				"		</xs:choice>\r\n" + //
				"	</xs:group>\r\n" + //
				"	\r\n" + //
				"	<xs:group name=\"redefinable\">\r\n" + //
				"		<xs:choice></xs:choice>\r\n" + //
				"	</xs:group>\r\n" + //
				"	\r\n" + //
				"	<xs:element name=\"element\" />\r\n" + //
				"	<xs:element name=\"attribute\" />\r\n" + //
				"	<xs:element name=\"notation\" />\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(8, 19, 8, 32), r(18, 18, 18, 28)));
	}

	@Test
	public void definitionOnGroupRef() throws BadLocationException {
		// definition on | xs:groupt/@ref -> xs:group/@name
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" targetNamespace=\"http://www.w3.org/2001/XMLSchema\" version=\"1.0\">\r\n"
				+ //
				"	\r\n" + //
				"	<xs:group name=\"schemaTop\">\r\n" + //
				"		<xs:choice>\r\n" + //
				"			<xs:group ref=\"|xs:redefinable\" />\r\n" + // here definition go to the
																		// group/@name='redefinable'
				"			<xs:element ref=\"xs:element\" />\r\n" + //
				"			<xs:element ref=\"xs:attribute\" />\r\n" + //
				"			<xs:element ref=\"xs:notation\" />\r\n" + //
				"		</xs:choice>\r\n" + //
				"	</xs:group>\r\n" + //
				"	\r\n" + //
				"	<xs:group name=\"redefinable\">\r\n" + //
				"		<xs:choice></xs:choice>\r\n" + //
				"	</xs:group>\r\n" + //
				"	\r\n" + //
				"	<xs:element name=\"element\" />\r\n" + //
				"	<xs:element name=\"attribute\" />\r\n" + //
				"	<xs:element name=\"notation\" />\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(5, 17, 5, 33), r(12, 16, 12, 29)));
	}

	@Test
	public void definitionWithXSInclude() throws BadLocationException {
		// - SchemaA includes SchemaB (which defines 'TypeFromB' xs:element)
		// - SchemaB includes SchemaC (which defines 'TypeFromC' xs:element)

		// defintion from Schema A -> Schema B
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
		String schemaBPath = getSchemaURI("src/test/resources/xsd/SchemaB.xsd");
		testDefinitionFor(xml, ll(schemaBPath, r(6, 19, 6, 30), r(4, 18, 4, 29)));

		// defintion from Schema A -> Schema C
		xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema id=\"tns\" xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" elementFormDefault=\"qualified\" attributeFormDefault=\"unqualified\">\r\n"
				+ //
				"	<xs:include schemaLocation=\"src/test/resources/xsd/SchemaB.xsd\" />\r\n" + //
				"  \r\n" + //
				"	<xs:complexType name=\"Bar\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"TypeFr|omC\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>";
		String schemaCPath = getSchemaURI("src/test/resources/xsd/SchemaC.xsd");
		testDefinitionFor(xml, ll(schemaCPath, r(6, 19, 6, 30), r(3, 18, 3, 29)));

	}

	@Test
	public void definitionWithXSImport() throws BadLocationException {
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\r\n" + //
				"<xs:schema targetNamespace=\"SomeNamespace\"\r\n" + //
				"           xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"           xmlns:ct=\"ChildTypes\"\r\n" + //
				"           xmlns=\"SomeNamespace\"\r\n" + //
				"           elementFormDefault=\"unqualified\">\r\n" + //
				"  <xs:import schemaLocation=\"src/test/resources/xsd/Child.xsd\" namespace=\"ChildTypes\"/>\r\n"
				+ " \r\n" + //
				"  <xs:complexType name=\"SpecialType\">\r\n" + "    <xs:complexContent>\r\n" + //
				"      <xs:extension base=\"ct:Som|eGenericType\">\r\n" + "        <xs:sequence>\r\n" + //
				"          <xs:element name=\"AdditionalField\" type=\"xs:string\" />\r\n" + //
				"        </xs:sequence>\r\n" + "      </xs:extension>\r\n" + "    </xs:complexContent>\r\n" + //
				"  </xs:complexType>\r\n" + "</xs:schema>";
		String childPath = getSchemaURI("src/test/resources/xsd/Child.xsd");
		testDefinitionFor(xml, ll(childPath, r(10, 25, 10, 45), r(5, 23, 5, 40)));
	}

	@Test
	public void definitionWithXSImportOnType() throws BadLocationException {
		// definition on type="imp:Impor|tedType" should navigate to ImportedSchema.xsd
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"           xmlns:imp=\"http://import\"\r\n" + //
				"           targetNamespace=\"http://test\"\r\n" + //
				"           xmlns:tns=\"http://test\">\r\n" + //
				"	<xs:import schemaLocation=\"src/test/resources/xsd/ImportedSchema.xsd\" namespace=\"http://import\" />\r\n"
				+ //
				"	<xs:element name=\"elt\" type=\"imp:Impor|tedType\" />\r\n" + //
				"</xs:schema>";
		String importedPath = getSchemaURI("src/test/resources/xsd/ImportedSchema.xsd");
		testDefinitionFor(xml, ll(importedPath, r(6, 29, 6, 47), r(5, 22, 5, 36)));
	}

	@Test
	public void definitionWithXSImportOnRef() throws BadLocationException {
		// definition on ref="imp:Imported|Element" should navigate to ImportedSchema.xsd
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"           xmlns:imp=\"http://import\"\r\n" + //
				"           targetNamespace=\"http://test\"\r\n" + //
				"           xmlns:tns=\"http://test\">\r\n" + //
				"	<xs:import schemaLocation=\"src/test/resources/xsd/ImportedSchema.xsd\" namespace=\"http://import\" />\r\n"
				+ //
				"	<xs:complexType name=\"MyType\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"imp:Imported|Element\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"</xs:schema>";
		String importedPath = getSchemaURI("src/test/resources/xsd/ImportedSchema.xsd");
		testDefinitionFor(xml, ll(importedPath, r(8, 19, 8, 40), r(11, 18, 11, 35)));
	}

	@Test
	public void definitionWithXSRedefine() throws BadLocationException {
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema id=\"tns\" xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" elementFormDefault=\"qualified\" attributeFormDefault=\"unqualified\">\r\n"
				+ //
				"	<xs:redefine schemaLocation=\"src/test/resources/xsd/SchemaB.xsd\" />\r\n" + //
				"  \r\n" + //
				"	<xs:complexType name=\"Bar\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"TypeFr|omB\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>";
		String schemaBPath = getSchemaURI("src/test/resources/xsd/SchemaB.xsd");
		testDefinitionFor(xml, ll(schemaBPath, r(6, 19, 6, 30), r(4, 18, 4, 29)));
	}

	@Test
	public void definitionWithXSOverride() throws BadLocationException {
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema id=\"tns\" xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" elementFormDefault=\"qualified\" attributeFormDefault=\"unqualified\">\r\n"
				+ //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/SchemaB.xsd\" />\r\n" + //
				"  \r\n" + //
				"	<xs:complexType name=\"Bar\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"TypeFr|omB\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>";
		String schemaBPath = getSchemaURI("src/test/resources/xsd/SchemaB.xsd");
		testDefinitionFor(xml, ll(schemaBPath, r(6, 19, 6, 30), r(4, 18, 4, 29)));
	}

	@Test
	public void definitionWithXSRedefineOnRedefinedType() throws BadLocationException {
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:redefine schemaLocation=\"src/test/resources/xsd/extendedComplexType.xsd\">\r\n" + //
				"		<xs:complexType name=\"baseType\">\r\n" + //
				"			<xs:complexContent>\r\n" + //
				"				<xs:extension base=\"baseType\" />\r\n" + //
				"			</xs:complexContent>\r\n" + //
				"		</xs:complexType>\r\n" + //
				"	</xs:redefine>\r\n" + //
				"	<xs:element name=\"elt\" type=\"base|Type\" />\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(9, 29, 9, 39), r(3, 23, 3, 33)));
	}

	@Test
	public void definitionWithXSRedefineOnSelfReference() throws BadLocationException {
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:redefine schemaLocation=\"src/test/resources/xsd/extendedComplexType.xsd\">\r\n" + //
				"		<xs:complexType name=\"baseType\">\r\n" + //
				"			<xs:complexContent>\r\n" + //
				"				<xs:extension base=\"base|Type\" />\r\n" + //
				"			</xs:complexContent>\r\n" + //
				"		</xs:complexType>\r\n" + //
				"	</xs:redefine>\r\n" + //
				"</xs:schema>";
		String schemaPath = getSchemaURI("src/test/resources/xsd/extendedComplexType.xsd");
		testDefinitionFor(xml, ll(schemaPath, r(5, 23, 5, 33), r(2, 25, 2, 35)));
	}

	@Test
	public void definitionWithXSRedefineOnNestedReference() throws BadLocationException {
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:redefine schemaLocation=\"src/test/resources/xsd/extendedComplexType.xsd\">\r\n" + //
				"		<xs:complexType name=\"baseType\">\r\n" + //
				"			<xs:complexContent>\r\n" + //
				"				<xs:extension base=\"baseType\">\r\n" + //
				"					<xs:sequence>\r\n" + //
				"						<xs:element name=\"child\" type=\"base|Type\" />\r\n" + //
				"					</xs:sequence>\r\n" + //
				"				</xs:extension>\r\n" + //
				"			</xs:complexContent>\r\n" + //
				"		</xs:complexType>\r\n" + //
				"	</xs:redefine>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(7, 36, 7, 46), r(3, 23, 3, 33)));
	}

	@Test
	public void definitionWithXSOverrideOnOverriddenElement() throws BadLocationException {
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/SchemaB.xsd\">\r\n" + //
				"		<xs:element name=\"TypeFromB\" />\r\n" + //
				"	</xs:override>\r\n" + //
				"	<xs:complexType name=\"Bar\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"TypeFr|omB\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(7, 19, 7, 30), r(3, 19, 3, 30)));
	}

	@Test
	public void definitionWithXSOverrideWithoutOverriddenElement() throws BadLocationException {
		// SchemaB.xsd doesn't declare 'Other': xs:override ignores its declaration
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/SchemaB.xsd\">\r\n" + //
				"		<xs:element name=\"Other\" />\r\n" + //
				"	</xs:override>\r\n" + //
				"	<xs:element name=\"Other\" />\r\n" + //
				"	<xs:complexType name=\"Bar\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"Oth|er\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(8, 19, 8, 26), r(5, 18, 5, 25)));
	}

	@Test
	public void definitionWithXSOverrideOfAnotherKind() throws BadLocationException {
		// xs:override doesn't replace the xs:complexType of extendedComplexType.xsd with a xs:simpleType
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/extendedComplexType.xsd\">\r\n" + //
				"		<xs:simpleType name=\"baseType\">\r\n" + //
				"			<xs:restriction base=\"xs:string\" />\r\n" + //
				"		</xs:simpleType>\r\n" + //
				"	</xs:override>\r\n" + //
				"	<xs:element name=\"elt\" type=\"base|Type\" />\r\n" + //
				"</xs:schema>";
		String extendedComplexTypePath = getSchemaURI("src/test/resources/xsd/extendedComplexType.xsd");
		testDefinitionFor(xml, ll(extendedComplexTypePath, r(7, 29, 7, 39), r(2, 25, 2, 35)));
	}

	@Test
	public void definitionWithXSOverrideOfSchemaWithoutRoot() throws BadLocationException {
		// empty.xsd has no root element: the overridden declarations can't be checked
		String xml = "<?xml version=\"1.0\" encoding=\"utf-8\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/empty.xsd\">\r\n" + //
				"		<xs:element name=\"Other\" />\r\n" + //
				"	</xs:override>\r\n" + //
				"	<xs:complexType name=\"Bar\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"Oth|er\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(7, 19, 7, 26), r(3, 19, 3, 26)));
	}

	@Test
	public void definitionOnDefaultAttributes() throws BadLocationException {
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" defaultAttributes=\"com|mon\">\r\n" + //
				"	<xs:attributeGroup name=\"common\">\r\n" + //
				"		<xs:attribute name=\"id\" type=\"xs:ID\" />\r\n" + //
				"	</xs:attributeGroup>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(1, 73, 1, 81), r(2, 25, 2, 33)));
	}

	@Test
	public void definitionOnKeyrefRefer() throws BadLocationException {
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:element name=\"root\">\r\n" + //
				"		<xs:key name=\"pk\">\r\n" + //
				"			<xs:selector xpath=\"item\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:key>\r\n" + //
				"		<xs:keyref name=\"fk\" refer=\"p|k\">\r\n" + //
				"			<xs:selector xpath=\"ref\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:keyref>\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(7, 29, 7, 33), r(3, 15, 3, 19)));
	}

	@Test
	public void definitionOnKeyrefReferWithAnnotation() throws BadLocationException {
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:element name=\"root\">\r\n" + //
				"		<xs:annotation>\r\n" + //
				"			<xs:documentation>\r\n" + //
				"				<xs:key name=\"pk\" />\r\n" + //
				"			</xs:documentation>\r\n" + //
				"		</xs:annotation>\r\n" + //
				"		<xs:key name=\"pk\">\r\n" + //
				"			<xs:selector xpath=\"item\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:key>\r\n" + //
				"		<xs:keyref name=\"fk\" refer=\"p|k\">\r\n" + //
				"			<xs:selector xpath=\"ref\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:keyref>\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(12, 29, 12, 33), r(8, 15, 8, 19)));
	}

	@Test
	public void definitionOnKeyrefReferWithXSOverride() throws BadLocationException {
		// The key of identity-constraints.xsd is replaced by the overriding declaration
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/identity-constraints.xsd\">\r\n" + //
				"		<xs:element name=\"root\">\r\n" + //
				"			<xs:key name=\"pk\">\r\n" + //
				"				<xs:selector xpath=\"item\" />\r\n" + //
				"				<xs:field xpath=\"@id\" />\r\n" + //
				"			</xs:key>\r\n" + //
				"			<xs:keyref name=\"fk\" refer=\"p|k\">\r\n" + //
				"				<xs:selector xpath=\"ref\" />\r\n" + //
				"				<xs:field xpath=\"@id\" />\r\n" + //
				"			</xs:keyref>\r\n" + //
				"		</xs:element>\r\n" + //
				"	</xs:override>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(8, 30, 8, 34), r(4, 16, 4, 20)));
	}

	@Test
	public void definitionOnKeyrefReferWithXSOverrideWithoutOverriddenElement() throws BadLocationException {
		// SchemaB.xsd doesn't declare 'Other': xs:override ignores its declaration
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/SchemaB.xsd\">\r\n" + //
				"		<xs:element name=\"Other\">\r\n" + //
				"			<xs:key name=\"pk\">\r\n" + //
				"				<xs:selector xpath=\"item\" />\r\n" + //
				"				<xs:field xpath=\"@id\" />\r\n" + //
				"			</xs:key>\r\n" + //
				"		</xs:element>\r\n" + //
				"	</xs:override>\r\n" + //
				"	<xs:element name=\"root\">\r\n" + //
				"		<xs:key name=\"pk\">\r\n" + //
				"			<xs:selector xpath=\"item\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:key>\r\n" + //
				"		<xs:keyref name=\"fk\" refer=\"p|k\">\r\n" + //
				"			<xs:selector xpath=\"ref\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:keyref>\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(15, 29, 15, 33), r(11, 15, 11, 19)));
	}

	@Test
	public void definitionOnKeyrefReferWithXSOverrideOfXSRedefine() throws BadLocationException {
		// xs:override doesn't replace the declarations of the redefined schemas
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/identity-constraints-redefine.xsd\">\r\n" + //
				"		<xs:element name=\"root\">\r\n" + //
				"			<xs:keyref name=\"fk\" refer=\"p|k\">\r\n" + //
				"				<xs:selector xpath=\"ref\" />\r\n" + //
				"				<xs:field xpath=\"@id\" />\r\n" + //
				"			</xs:keyref>\r\n" + //
				"		</xs:element>\r\n" + //
				"	</xs:override>\r\n" + //
				"</xs:schema>";
		String identityConstraintsPath = getSchemaURI("src/test/resources/xsd/identity-constraints.xsd");
		testDefinitionFor(xml, ll(identityConstraintsPath, r(4, 30, 4, 34), r(3, 15, 3, 19)));
	}

	@Test
	public void definitionOnKeyrefReferWithXSOverrideOfXSRedefineDeclaration() throws BadLocationException {
		// xs:override replaces the declarations of xs:redefine too
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/identity-constraints-redefine.xsd\">\r\n" + //
				"		<xs:complexType name=\"itemsType\">\r\n" + //
				"			<xs:sequence>\r\n" + //
				"				<xs:element name=\"item\">\r\n" + //
				"					<xs:key name=\"itemKey\">\r\n" + //
				"						<xs:selector xpath=\"value\" />\r\n" + //
				"						<xs:field xpath=\"@id\" />\r\n" + //
				"					</xs:key>\r\n" + //
				"					<xs:keyref name=\"itemRef\" refer=\"item|Key\">\r\n" + //
				"						<xs:selector xpath=\"ref\" />\r\n" + //
				"						<xs:field xpath=\"@id\" />\r\n" + //
				"					</xs:keyref>\r\n" + //
				"				</xs:element>\r\n" + //
				"			</xs:sequence>\r\n" + //
				"		</xs:complexType>\r\n" + //
				"	</xs:override>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(10, 37, 10, 46), r(6, 18, 6, 27)));
	}

	@Test
	public void definitionOnKeyrefReferWithNestedXSOverride() throws BadLocationException {
		// The overriding declaration replaces the one of the nested xs:override, whose schema is missing
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:override schemaLocation=\"src/test/resources/xsd/identity-constraints-override.xsd\">\r\n" + //
				"		<xs:element name=\"root\">\r\n" + //
				"			<xs:key name=\"pk\">\r\n" + //
				"				<xs:selector xpath=\"item\" />\r\n" + //
				"				<xs:field xpath=\"@id\" />\r\n" + //
				"			</xs:key>\r\n" + //
				"			<xs:keyref name=\"fk\" refer=\"p|k\">\r\n" + //
				"				<xs:selector xpath=\"ref\" />\r\n" + //
				"				<xs:field xpath=\"@id\" />\r\n" + //
				"			</xs:keyref>\r\n" + //
				"		</xs:element>\r\n" + //
				"	</xs:override>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(8, 30, 8, 34), r(4, 16, 4, 20)));
	}

	@Test
	public void definitionOnIdentityConstraintRef() throws BadLocationException {
		String xml = "<?xml version=\"1.1\" ?>\r\n" + //
				"<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:element name=\"a\">\r\n" + //
				"		<xs:unique name=\"u\">\r\n" + //
				"			<xs:selector xpath=\"item\" />\r\n" + //
				"			<xs:field xpath=\"@id\" />\r\n" + //
				"		</xs:unique>\r\n" + //
				"	</xs:element>\r\n" + //
				"	<xs:element name=\"b\">\r\n" + //
				"		<xs:unique ref=\"|u\" />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		testDefinitionFor(xml, ll("test.xsd", r(9, 17, 9, 20), r(3, 18, 3, 21)));
	}

	private static String getSchemaURI(String path) {
		return Paths.get(path).toUri().toString();
	}

	private static void testDefinitionFor(String xml, LocationLink... expectedItems) throws BadLocationException {
		XMLAssert.testDefinitionFor(xml, "test.xsd", expectedItems);
	}
}
