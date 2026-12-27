/*******************************************************************************
* Copyright (c) 2026 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.extensions.contentmodel;

import static org.eclipse.lemminx.XMLAssert.c;
import static org.eclipse.lemminx.XMLAssert.d;
import static org.eclipse.lemminx.XMLAssert.te;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.eclipse.lemminx.AbstractCacheBasedTest;
import org.eclipse.lemminx.XMLAssert;
import org.eclipse.lemminx.XMLAssert.SettingsSaveContext;
import org.eclipse.lemminx.extensions.contentmodel.participants.XMLSchemaErrorCode;
import org.eclipse.lemminx.extensions.contentmodel.settings.ContentModelSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.SchemaVersion;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lemminx.extensions.xsd.participants.XSDErrorCode;
import org.eclipse.lemminx.services.XMLLanguageService;
import org.eclipse.lemminx.services.extensions.diagnostics.IXMLErrorCode;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.CompletionList;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.MarkupKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

/**
 * Validation with XML Schema 1.1.
 */
@EnabledIf("org.eclipse.lemminx.extensions.xsd.utils.XSDProcessingOptions#isXSD11Supported")
public class XMLSchema11DiagnosticsTest extends AbstractCacheBasedTest {

	private static final String INVALID_RANGE = "<range xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
			"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/%s\"\r\n" + //
			"	min=\"5\" max=\"1\" />";

	private static final String INVALID_NUMBER = "<value xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
			"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/%s\"\r\n" + //
			"	kind=\"number\">abc</value>";

	private static final Diagnostic ASSERTION_FAILED = d(0, 1, 0, 6, XMLSchemaErrorCode.cvc_assertion);

	// xs:assert is invalid in XML Schema 1.0
	private static final Diagnostic ERROR_IN_SCHEMA = d(1, 31, 1, 83, (IXMLErrorCode) null);

	@Test
	public void assertWithVcMinVersion() throws Exception {
		// See https://github.com/eclipse-lemminx/lemminx/issues/1746
		// See https://github.com/redhat-developer/vscode-xml/issues/1092
		testDiagnosticsFor(String.format(INVALID_RANGE, "assert.xsd"), settings(SchemaVersion.auto, false),
				ASSERTION_FAILED);
	}

	@Test
	public void assertWithoutVcMinVersion() throws Exception {
		testDiagnosticsFor(String.format(INVALID_RANGE, "assert-without-vc.xsd"), settings(SchemaVersion.auto, false),
				ERROR_IN_SCHEMA);
	}

	@Test
	public void assertWithVersion11() throws Exception {
		testDiagnosticsFor(String.format(INVALID_RANGE, "assert-without-vc.xsd"), settings(SchemaVersion.v1_1, false),
				ASSERTION_FAILED);
	}

	@Test
	public void assertWithVersion10() throws Exception {
		// XML Schema 1.0 ignores a schema whose root element has vc:minVersion="1.1"
		testDiagnosticsFor(String.format(INVALID_RANGE, "assert.xsd"), settings(SchemaVersion.v1_0, false),
				d(1, 31, 1, 72, XSDErrorCode.src_cip_2), //
				d(0, 1, 0, 6, XMLSchemaErrorCode.cvc_elt_1_a));
	}

	@Test
	public void assertOnElementWithEndTag() throws Exception {
		String xml = "<range xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/assert.xsd\"\r\n" + //
				"	min=\"5\" max=\"1\"></range>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false), ASSERTION_FAILED);
	}

	@Test
	public void assertWithXMLModel() throws Exception {
		String xml = "<?xml-model href=\"src/test/resources/xsd/xsd11/assert.xsd\"?>\r\n" + //
				"<range min=\"5\" max=\"1\"></range>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false), d(1, 1, 1, 6, XMLSchemaErrorCode.cvc_assertion));
	}

	@Test
	public void assertionFacet() throws Exception {
		String xml = "<code xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/assertion-facet.xsd\"\r\n" + //
				"	value=\"abcd\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 7, 2, 13, XMLSchemaErrorCode.cvc_assertions_valid));
	}

	@Test
	public void assertionFacetAndAssert() throws Exception {
		// The error of xs:assert is kept, the one that repeats the xs:assertion is not
		String xml = "<code xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/assertion-facet.xsd\"\r\n" + //
				"	value=\"abcd\" other=\"none\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 7, 2, 13, XMLSchemaErrorCode.cvc_assertions_valid), //
				d(0, 1, 0, 5, XMLSchemaErrorCode.cvc_assertion));
	}

	@Test
	public void assertionFacetOnAttribute() throws Exception {
		// The value of the second attribute is the same, but it is valid
		String xml = "<code xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/assertion-facet.xsd\"\r\n" + //
				"	value=\"abcd\" other=\"abcd\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 7, 2, 13, XMLSchemaErrorCode.cvc_assertions_valid));
	}

	@Test
	public void assertionFacetOnElement() throws Exception {
		// The namespace declaration has the same value
		String xml = "<label xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/assertion-facet.xsd\"\r\n" + //
				"	xmlns:n=\"abcd\">abcd</label>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 16, 2, 20, XMLSchemaErrorCode.cvc_assertions_valid));
	}

	@Test
	public void assertionFacetOnQualifiedAttribute() throws Exception {
		// The unqualified attribute has the same local name, but it is valid
		String xml = "<t:code xmlns:t=\"urn:test\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:schemaLocation=\"urn:test src/test/resources/xsd/xsd11/assertion-qualified.xsd\"\r\n" + //
				"	value=\"xyz\" t:value=\"abcd\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 21, 2, 27, XMLSchemaErrorCode.cvc_assertions_valid));
	}

	@Test
	public void assertionFacetOnAttributesWithTheSameNameAndValue() throws Exception {
		// The unqualified attribute has the same local name and the same value, but it
		// is valid
		String xml = "<t:code xmlns:t=\"urn:test\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:schemaLocation=\"urn:test src/test/resources/xsd/xsd11/assertion-qualified.xsd\"\r\n" + //
				"	t:value=\"abcd\" value=\"abcd\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 9, 2, 15, XMLSchemaErrorCode.cvc_assertions_valid));
	}

	@Test
	public void assertionOnUnionAttributesWithTheSameNameAndValue() throws Exception {
		// The unqualified attribute has the same local name and the same value, but it
		// is valid
		String xml = "<t:code xmlns:t=\"urn:test\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:schemaLocation=\"urn:test src/test/resources/xsd/xsd11/assertion-qualified.xsd\"\r\n" + //
				"	t:size=\"20\" size=\"20\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 8, 2, 12, XMLSchemaErrorCode.cvc_assertions_valid_union_attr), //
				d(2, 8, 2, 12, XMLSchemaErrorCode.cvc_datatype_valid_1_2_3), //
				d(2, 8, 2, 12, XMLSchemaErrorCode.cvc_attribute_3));
	}

	@Test
	public void assertionWithMessageOnAttribute() throws Exception {
		// The value of the first attribute is the same, but it is valid
		String xml = "<code xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/assertion-message.xsd\"\r\n" + //
				"	other=\"abcd\" value=\"abcd\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 20, 2, 26, XMLSchemaErrorCode.cvc_assertion_failure_mesg));
	}

	@Test
	public void assertionWithMessageOnElement() throws Exception {
		String xml = "<label xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/assertion-message.xsd\">abcd</label>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(0, 1, 0, 6, XMLSchemaErrorCode.cvc_assertion_failure_mesg));
	}

	@Test
	public void facetOnAttributeWithTheValueOfOtherAttributes() throws Exception {
		// The parser tells the attribute: the other ones have the same value, but they
		// are valid
		String xml = "<items xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/simpleContentWithAttributes.xsd\">\r\n" + //
				"	<item code=\"A123\" note=\"A123\">a</item>\r\n" + //
				"	<item note=\"A123\" code=\"A123\">a</item>\r\n" + //
				"	<item kind=\"A123\" note=\"A123\">a</item>\r\n" + //
				"	<item note=\"A123\" kind=\"A123\">a</item>\r\n" + //
				"</items>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 12, 2, 18, XMLSchemaErrorCode.cvc_maxlength_valid), //
				d(2, 12, 2, 18, XMLSchemaErrorCode.cvc_attribute_3), //
				d(3, 24, 3, 30, XMLSchemaErrorCode.cvc_maxlength_valid), //
				d(3, 24, 3, 30, XMLSchemaErrorCode.cvc_attribute_3), //
				d(4, 12, 4, 18, XMLSchemaErrorCode.cvc_pattern_valid), //
				d(4, 12, 4, 18, XMLSchemaErrorCode.cvc_attribute_3), //
				d(5, 24, 5, 30, XMLSchemaErrorCode.cvc_pattern_valid), //
				d(5, 24, 5, 30, XMLSchemaErrorCode.cvc_attribute_3));
	}

	@Test
	public void facetOnContentOfSelfClosedElement() throws Exception {
		// The parser tells that it's the content: the attribute has the same value,
		// but it is valid
		String xml = "<items xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/simpleContentWithAttributes.xsd\">\r\n" + //
				"	<item note=\"\" />\r\n" + //
				"</items>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 2, 2, 6, XMLSchemaErrorCode.cvc_minlength_valid), //
				d(2, 2, 2, 6, XMLSchemaErrorCode.cvc_complex_type_2_2));
	}

	@Test
	public void facetOnAttributeInExternalEntity() throws Exception {
		// The error of the entity is at an offset which, in the document, is inside
		// the start tag of the root element
		String xml = "<!DOCTYPE items [\r\n" + //
				"	<!ENTITY item SYSTEM \"src/test/resources/xsd/simpleContentWithAttributes.ent\">\r\n" + //
				"]>\r\n" + //
				"<items xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/simpleContentWithAttributes.xsd\">\r\n" + //
				"	&item;\r\n" + //
				"	<item kind=\"B456\">a</item>\r\n" + //
				"</items>";
		ContentModelSettings settings = settings(SchemaVersion.auto, false);
		settings.getValidation().setResolveExternalEntities(true);
		testDiagnosticsFor(xml, settings, //
				d(6, 12, 6, 18, XMLSchemaErrorCode.cvc_pattern_valid), //
				d(6, 12, 6, 18, XMLSchemaErrorCode.cvc_attribute_3));
	}

	@Test
	public void assertionOnUnionAttribute() throws Exception {
		// The value of the second attribute is the same, but it is valid
		String xml = "<pair xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/union-assertion.xsd\"\r\n" + //
				"	first=\"20\" second=\"20\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 7, 2, 11, XMLSchemaErrorCode.cvc_assertions_valid_union_attr), //
				d(2, 7, 2, 11, XMLSchemaErrorCode.cvc_datatype_valid_1_2_3), //
				d(2, 7, 2, 11, XMLSchemaErrorCode.cvc_attribute_3));
	}

	@Test
	public void assertionOnQualifiedUnionAttribute() throws Exception {
		// The unqualified attribute has the same local name, but it is valid
		String xml = "<t:code xmlns:t=\"urn:test\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:schemaLocation=\"urn:test src/test/resources/xsd/xsd11/assertion-qualified.xsd\"\r\n" + //
				"	size=\"5\" t:size=\"20\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 17, 2, 21, XMLSchemaErrorCode.cvc_assertions_valid_union_attr), //
				d(2, 17, 2, 21, XMLSchemaErrorCode.cvc_datatype_valid_1_2_3), //
				d(2, 17, 2, 21, XMLSchemaErrorCode.cvc_attribute_3));
	}

	@Test
	public void assertionOnUnionElement() throws Exception {
		// The namespace declaration has the same value
		String xml = "<number xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/union-assertion.xsd\"\r\n" + //
				"	xmlns:n=\"20\">20</number>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 14, 2, 16, XMLSchemaErrorCode.cvc_assertions_valid_union_elem), //
				d(2, 14, 2, 16, XMLSchemaErrorCode.cvc_datatype_valid_1_2_3), //
				d(2, 14, 2, 16, XMLSchemaErrorCode.cvc_type_3_1_3));
	}

	@Test
	public void simpleTypesOfVersion11() throws Exception {
		// "+INF" is a valid xs:double only with XML Schema 1.1, in the documents and
		// in the schemas
		String xml = "<numbers xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/simple-types.xsd\">\r\n" + //
				"	<any>+INF</any>\r\n" + //
				"	<infinite>+INF</infinite>\r\n" + //
				"</numbers>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false));
	}

	@Test
	public void notationWithoutEnumerationOnAttribute() throws Exception {
		String xml = "<image xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/notation.xsd\"\r\n" + //
				"	format=\"png\" />";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(2, 8, 2, 13, XMLSchemaErrorCode.cvc_datatype_valid_1_2_4), //
				d(2, 8, 2, 13, XMLSchemaErrorCode.cvc_attribute_3));
	}

	@Test
	public void notationWithoutEnumerationOnElement() throws Exception {
		String xml = "<format xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/notation.xsd\">png</format>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(1, 75, 1, 78, XMLSchemaErrorCode.cvc_datatype_valid_1_2_4), //
				d(1, 75, 1, 78, XMLSchemaErrorCode.cvc_type_3_1_3));
	}

	@Test
	public void cachedGrammarsDependOnVersion() throws Exception {
		XMLLanguageService xmlLanguageService = new XMLLanguageService();
		String xml = String.format(INVALID_RANGE, "assert-without-vc.xsd");
		ContentModelSettings settings10 = settings(SchemaVersion.v1_0, false);
		settings10.setUseCache(true);
		ContentModelSettings settings11 = settings(SchemaVersion.v1_1, false);
		settings11.setUseCache(true);
		XMLAssert.testDiagnosticsFor(xmlLanguageService, xml, null, null, null, true, settings10, ERROR_IN_SCHEMA);
		XMLAssert.testDiagnosticsFor(xmlLanguageService, xml, null, null, null, true, settings11, ASSERTION_FAILED);
		XMLAssert.testDiagnosticsFor(xmlLanguageService, xml, null, null, null, true, settings10, ERROR_IN_SCHEMA);
	}

	@Test
	public void typeAlternative() throws Exception {
		// See https://github.com/redhat-developer/vscode-xml/issues/783
		// See https://github.com/redhat-developer/vscode-xml/issues/1092
		testDiagnosticsFor(String.format(INVALID_NUMBER, "alternative.xsd"), settings(SchemaVersion.auto, false),
				d(2, 15, 2, 18, XMLSchemaErrorCode.cvc_pattern_valid), //
				d(0, 1, 0, 6, XMLSchemaErrorCode.cvc_complex_type_2_2));
	}

	@Test
	public void typeAlternativeWithXPathSubset() throws Exception {
		testDiagnosticsFor(String.format(INVALID_NUMBER, "alternative-full-xpath.xsd"),
				settings(SchemaVersion.auto, false), //
				d(1, 31, 1, 88, (IXMLErrorCode) null));
	}

	@Test
	public void typeAlternativeWithFullXPath() throws Exception {
		testDiagnosticsFor(String.format(INVALID_NUMBER, "alternative-full-xpath.xsd"),
				settings(SchemaVersion.auto, true), //
				d(2, 15, 2, 18, XMLSchemaErrorCode.cvc_pattern_valid), //
				d(0, 1, 0, 6, XMLSchemaErrorCode.cvc_complex_type_2_2));
	}

	@Test
	public void allWithUnboundedElement() throws Exception {
		// See https://github.com/eclipse-lemminx/lemminx/issues/363
		testXSDDiagnosticsFor(readXSD("all-unbounded.xsd"), settings(SchemaVersion.auto, false));
		String xml = "<message xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/all-unbounded.xsd\">\r\n" + //
				"	<bcc>a</bcc>\r\n" + //
				"	<to>b</to>\r\n" + //
				"	<bcc>c</bcc>\r\n" + //
				"</message>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false));
	}

	@Test
	public void groupInAll() throws Exception {
		// See https://github.com/redhat-developer/vscode-xml/issues/222
		testXSDDiagnosticsFor(readXSD("all-group.xsd"), settings(SchemaVersion.auto, false));
		String xml = "<person xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/all-group.xsd\">\r\n" + //
				"	<email>a</email>\r\n" + //
				"	<name>b</name>\r\n" + //
				"	<phone>c</phone>\r\n" + //
				"</person>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false));
	}

	@Test
	public void identityConstraintReference() throws Exception {
		// See https://github.com/redhat-developer/vscode-xml/issues/1031
		testXSDDiagnosticsFor(readXSD("unique-ref.xsd"), settings(SchemaVersion.auto, false));
		// The constraint referenced in second applies to its items too
		String xml = "<lists xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/unique-ref.xsd\">\r\n" + //
				"	<first><item id=\"a\" /></first>\r\n" + //
				"	<second><item id=\"b\" /><item id=\"b\" /></second>\r\n" + //
				"</lists>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false),
				d(3, 33, 3, 36, XMLSchemaErrorCode.DuplicateUnique));
	}

	@Test
	public void completionWithVcMinVersion() throws Exception {
		String xml = "<range xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"xsd/xsd11/assert.xsd\"\r\n" + //
				"	| />";
		XMLAssert.testCompletionFor(xml, null, "src/test/resources/range.xml", null, new CompletionItem("min"),
				new CompletionItem("max"));
	}

	@Test
	public void completionInAllWithWildcard() throws Exception {
		String xml = "<person xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"xsd/xsd11/all-wildcard.xsd\">\r\n" + //
				"	<phone />\r\n" + //
				"	|\r\n" + //
				"</person>";
		XMLAssert.testCompletionFor(xml, null, "src/test/resources/person.xml", null, new CompletionItem("name"),
				new CompletionItem("phone"));
	}

	@Test
	public void completionOfElementsWithTypeAlternative() throws Exception {
		CompletionList list = testShapeCompletionFor("<shape kind=\"circle\">|</shape>", false,
				new CompletionItem("center"));
		assertNoCompletion(list, "side", "description");
		list = testShapeCompletionFor("<shape kind=\"square\">|</shape>", false, new CompletionItem("side"));
		assertNoCompletion(list, "center", "description");
	}

	@Test
	public void completionOfElementsWithDefaultTypeAlternative() throws Exception {
		CompletionList list = testShapeCompletionFor("<shape kind=\"triangle\">|</shape>", false,
				new CompletionItem("description"));
		assertNoCompletion(list, "center", "side");
		// An attribute that is being typed
		list = testShapeCompletionFor("<shape kind=>|</shape>", false, new CompletionItem("description"));
		assertNoCompletion(list, "center", "side");
	}

	@Test
	public void completionInsideChildOfTypeAlternative() throws Exception {
		testShapeCompletionFor("<shape kind=\"circle\"><center>|</center></shape>", false, new CompletionItem("x"));
	}

	@Test
	public void completionOfAttributesWithTypeAlternative() throws Exception {
		CompletionList list = testShapeCompletionFor("<shape kind=\"circle\" |/>", false,
				new CompletionItem("filled"));
		assertNoCompletion(list, "kind");
	}

	@Test
	public void completionOfAttributesThatSelectTypeAlternatives() throws Exception {
		// Without kind the type has only id, and kind is what selects another type
		CompletionList list = testShapeCompletionFor("<shape |/>", false, new CompletionItem("id"),
				new CompletionItem("kind"));
		assertNoCompletion(list, "filled");
		// The attributes that are valid only with another type are not proposed
		list = testShapeCompletionFor("<shape kind=\"square\" |/>", false);
		assertNoCompletion(list, "id", "kind", "filled");
	}

	@Test
	public void completionResolveOfQualifiedAttributes() throws Exception {
		// s:id and s:name are declared by the current type, s:kind and name are what
		// selects another type
		String xml = "<s:shapes xmlns:s=\"urn:shapes\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:schemaLocation=\"urn:shapes xsd/xsd11/alternative-qualified.xsd\">\r\n" + //
				"	<s:shape | />\r\n" + //
				"</s:shapes>";
		XMLAssert.testCompletionItemResolveFor(xml, null, "src/test/resources/shapes.xml", null, //
				c("s:id", te(2, 10, 2, 10, "s:id=\"\""), "s:id", //
						"The identifier of the shape" + System.lineSeparator() + System.lineSeparator()
								+ "Source: alternative-qualified.xsd",
						MarkupKind.PLAINTEXT), //
				c("s:kind", te(2, 10, 2, 10, "s:kind=\"\""), "s:kind", //
						"The kind of the shape" + System.lineSeparator() + System.lineSeparator()
								+ "Source: alternative-qualified.xsd",
						MarkupKind.PLAINTEXT), //
				c("s:name", te(2, 10, 2, 10, "s:name=\"\""), "s:name", //
						"The qualified name of the shape" + System.lineSeparator() + System.lineSeparator()
								+ "Source: alternative-qualified.xsd",
						MarkupKind.PLAINTEXT), //
				c("name", te(2, 10, 2, 10, "name=\"\""), "name", //
						"The name of the shape" + System.lineSeparator() + System.lineSeparator()
								+ "Source: alternative-qualified.xsd",
						MarkupKind.PLAINTEXT));
	}

	@Test
	public void completionWithTypeAlternativeWithFullXPath() throws Exception {
		CompletionList list = testShapeCompletionFor("<shape kind=\"circle\">|</shape>", true,
				new CompletionItem("center"));
		assertNoCompletion(list, "side", "description");
		list = testShapeCompletionFor("<shape kind=\"triangle\">|</shape>", true, new CompletionItem("description"));
		assertNoCompletion(list, "center", "side");
	}

	@Test
	public void xsdWithVcMinVersion() throws Exception {
		testXSDDiagnosticsFor(readXSD("assert.xsd"), settings(SchemaVersion.auto, false));
	}

	@Test
	public void xsdWithoutVcMinVersion() throws Exception {
		testXSDDiagnosticsFor(readXSD("assert-without-vc.xsd"), settings(SchemaVersion.auto, false),
				d(6, 4, 6, 13, XSDErrorCode.s4s_elt_invalid_content_1));
	}

	@Test
	public void xsdWithVersion10() throws Exception {
		testXSDDiagnosticsFor(readXSD("assert.xsd"), settings(SchemaVersion.v1_0, false),
				d(1, 1, 1, 10, XSDErrorCode.src_cip_2));
	}

	@Test
	public void xsdWithVersion11() throws Exception {
		testXSDDiagnosticsFor(readXSD("assert-without-vc.xsd"), settings(SchemaVersion.v1_1, false));
	}

	@Test
	public void xsdTypeAlternativeWithXPathSubset() throws Exception {
		testXSDDiagnosticsFor(readXSD("alternative-full-xpath.xsd"), settings(SchemaVersion.auto, false),
				d(18, 23, 18, 50, XSDErrorCode.c_cta_xpath));
	}

	@Test
	public void xsdTypeAlternativeWithoutTestNotLast() throws Exception {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"	xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" vc:minVersion=\"1.1\">\r\n" + //
				"	<xs:element name=\"value\">\r\n" + //
				"		<xs:alternative type=\"xs:string\" />\r\n" + //
				"		<xs:alternative test=\"@kind = 'number'\" type=\"xs:integer\" />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		testXSDDiagnosticsFor(xsd, settings(SchemaVersion.auto, false),
				d(2, 2, 2, 12, XSDErrorCode.src_element_5));
	}

	@Test
	public void xsdTypeAlternativeWithFullXPath() throws Exception {
		testXSDDiagnosticsFor(readXSD("alternative-full-xpath.xsd"), settings(SchemaVersion.auto, true));
	}

	private static String readXSD(String name) throws Exception {
		return new String(Files.readAllBytes(Paths.get("src/test/resources/xsd/xsd11", name)), StandardCharsets.UTF_8);
	}

	private static ContentModelSettings settings(SchemaVersion version, boolean fullXPathForTypeAlternatives) {
		ContentModelSettings settings = new ContentModelSettings();
		settings.setUseCache(false);
		XMLValidationRootSettings validation = new XMLValidationRootSettings();
		validation.setNoGrammar("ignore");
		validation.getSchema().setVersion(version);
		validation.getSchema().setFullXPathForTypeAlternatives(fullXPathForTypeAlternatives);
		settings.setValidation(validation);
		return settings;
	}

	@Test
	public void completionWithInheritedAttribute() throws Exception {
		CompletionList list = testDrawingCompletionFor("<drawing", "<group kind=\"circle\"><shape>|</shape></group>",
				new CompletionItem("center"));
		assertNoCompletion(list, "side", "description");
		list = testDrawingCompletionFor("<drawing kind=\"circle\"", "<group><shape>|</shape></group>",
				new CompletionItem("center"));
		assertNoCompletion(list, "side", "description");
	}

	@Test
	public void completionWithOverriddenInheritedAttribute() throws Exception {
		// The nearest ancestor wins
		CompletionList list = testDrawingCompletionFor("<drawing kind=\"circle\"",
				"<group kind=\"triangle\"><shape>|</shape></group>", new CompletionItem("description"));
		assertNoCompletion(list, "center", "side");
		// The attribute of the element wins
		list = testDrawingCompletionFor("<drawing", "<group kind=\"circle\"><shape kind=\"triangle\">|</shape></group>",
				new CompletionItem("description"));
		assertNoCompletion(list, "center", "side");
	}

	@Test
	public void completionWithInheritedDefaultAttribute() throws Exception {
		CompletionList list = testDrawingCompletionFor("<drawing", "<group><shape>|</shape></group>",
				new CompletionItem("side"));
		assertNoCompletion(list, "center", "description");
	}

	@Test
	public void validationWithInheritedAttribute() throws Exception {
		// The validator selects the same types
		String xml = DRAWING_START + ">\r\n" + //
				"	<group kind=\"circle\"><shape><center>a</center></shape></group>\r\n" + //
				"	<group kind=\"triangle\"><shape><description>a</description></shape></group>\r\n" + //
				"	<group kind=\"circle\"><shape kind=\"triangle\"><description>a</description></shape></group>\r\n" + //
				"	<group><shape><side>1</side></shape></group>\r\n" + //
				"</drawing>";
		testDiagnosticsFor(xml, settings(SchemaVersion.auto, false));
	}

	@Test
	public void completionWithAttributeInheritedFromOtherNamespace() throws Exception {
		for (String schemaLocation : NAMESPACED_DRAWING_SCHEMA_LOCATIONS) {
			CompletionList list = testNamespacedDrawingCompletionFor(schemaLocation, "",
					"<d:group kind=\"circle\"><s:shape>|</s:shape></d:group>", new CompletionItem("s:center"));
			assertNoCompletion(list, "s:side", "s:description");
			list = testNamespacedDrawingCompletionFor(schemaLocation, " kind=\"circle\"",
					"<d:group><s:shape>|</s:shape></d:group>", new CompletionItem("s:center"));
			assertNoCompletion(list, "s:side", "s:description");
			// The nearest ancestor wins
			list = testNamespacedDrawingCompletionFor(schemaLocation, " kind=\"circle\"",
					"<d:group kind=\"triangle\"><s:shape>|</s:shape></d:group>", new CompletionItem("s:description"));
			assertNoCompletion(list, "s:center", "s:side");
			// The default value of the attribute of the root
			list = testNamespacedDrawingCompletionFor(schemaLocation, "", "<d:group><s:shape>|</s:shape></d:group>",
					new CompletionItem("s:side"));
			assertNoCompletion(list, "s:center", "s:description");
		}
	}

	@Test
	public void validationWithAttributeInheritedFromOtherNamespace() throws Exception {
		// The validator selects the same types
		for (String schemaLocation : NAMESPACED_DRAWING_SCHEMA_LOCATIONS) {
			String xml = namespacedDrawing(schemaLocation, " kind=\"circle\"",
					"<d:group><s:shape><s:center>a</s:center></s:shape></d:group>\r\n" + //
							"	<d:group kind=\"triangle\"><s:shape><s:description>a</s:description></s:shape></d:group>");
			XMLAssert.testDiagnosticsFor(xml, null, null, "src/test/resources/drawing.xml", true,
					settings(SchemaVersion.auto, false));
			xml = namespacedDrawing(schemaLocation, "", "<d:group><s:shape><s:side>1</s:side></s:shape></d:group>");
			XMLAssert.testDiagnosticsFor(xml, null, null, "src/test/resources/drawing.xml", true,
					settings(SchemaVersion.auto, false));
		}
	}

	// The XML Schema of the drawing imports the one of the shapes
	private static final String[] NAMESPACED_DRAWING_SCHEMA_LOCATIONS = {
			"urn:test:drawing xsd/xsd11/alternative-inherited-drawing.xsd",
			"urn:test:drawing xsd/xsd11/alternative-inherited-drawing.xsd"
					+ " urn:test:shapes xsd/xsd11/alternative-inherited-shapes.xsd" };

	private static String namespacedDrawing(String schemaLocation, String drawingAttributes, String content) {
		return "<d:drawing xmlns:d=\"urn:test:drawing\" xmlns:s=\"urn:test:shapes\"" + drawingAttributes + "\r\n" + //
				"	xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:schemaLocation=\"" + schemaLocation + "\">\r\n" + //
				"	" + content + "\r\n" + //
				"</d:drawing>";
	}

	private static CompletionList testNamespacedDrawingCompletionFor(String schemaLocation, String drawingAttributes,
			String content, CompletionItem... expected) throws Exception {
		return XMLAssert.testCompletionFor(new XMLLanguageService(),
				namespacedDrawing(schemaLocation, drawingAttributes, content), null,
				ls -> ls.doSave(new SettingsSaveContext(settings(SchemaVersion.auto, false))),
				"src/test/resources/drawing.xml", null, true, expected);
	}

	private static final String DRAWING_START = "<drawing xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n"
			+ "	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/alternative-inherited.xsd\"";

	private static CompletionList testDrawingCompletionFor(String drawingStart, String group,
			CompletionItem... expected) throws Exception {
		String xml = drawingStart + " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"xsd/xsd11/alternative-inherited.xsd\">\r\n" + //
				"	" + group + "\r\n" + //
				"</drawing>";
		return XMLAssert.testCompletionFor(new XMLLanguageService(), xml, null,
				ls -> ls.doSave(new SettingsSaveContext(settings(SchemaVersion.auto, false))),
				"src/test/resources/drawing.xml", null, true, expected);
	}

	private static CompletionList testShapeCompletionFor(String shape, boolean fullXPathForTypeAlternatives,
			CompletionItem... expected) throws Exception {
		String xml = "<shapes xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"xsd/xsd11/alternative-children"
				+ (fullXPathForTypeAlternatives ? "-full-xpath" : "") + ".xsd\">\r\n" + //
				"	" + shape + "\r\n" + //
				"</shapes>";
		return XMLAssert.testCompletionFor(new XMLLanguageService(), xml, null,
				ls -> ls.doSave(new SettingsSaveContext(settings(SchemaVersion.auto, fullXPathForTypeAlternatives))),
				"src/test/resources/shapes.xml", null, true, expected);
	}

	private static void assertNoCompletion(CompletionList list, String... labels) {
		for (String label : labels) {
			assertFalse(list.getItems().stream().anyMatch(item -> label.equals(item.getLabel())),
					() -> "Unexpected completion item: " + label);
		}
	}

	private static void testDiagnosticsFor(String xml, ContentModelSettings settings, Diagnostic... expected) {
		XMLAssert.testDiagnosticsFor(xml, null, null, null, true, settings, expected);
	}

	private static void testXSDDiagnosticsFor(String xsd, ContentModelSettings settings, Diagnostic... expected) {
		XMLAssert.testDiagnosticsFor(xsd, null, null, "test.xsd", true, settings, expected);
	}
}
