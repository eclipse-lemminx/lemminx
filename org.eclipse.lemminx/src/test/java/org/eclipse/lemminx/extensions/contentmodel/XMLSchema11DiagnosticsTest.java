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

import static org.eclipse.lemminx.XMLAssert.d;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.eclipse.lemminx.AbstractCacheBasedTest;
import org.eclipse.lemminx.XMLAssert;
import org.eclipse.lemminx.extensions.contentmodel.participants.XMLSchemaErrorCode;
import org.eclipse.lemminx.extensions.contentmodel.settings.ContentModelSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.SchemaVersion;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lemminx.extensions.xsd.participants.XSDErrorCode;
import org.eclipse.lemminx.services.XMLLanguageService;
import org.eclipse.lemminx.services.extensions.diagnostics.IXMLErrorCode;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.Diagnostic;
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

	private static final Diagnostic ASSERTION_FAILED = d(2, 19, 2, 19, code("cvc-assertion"));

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
				d(2, 19, 2, 19, code("src-cip.2")), //
				d(0, 1, 0, 6, XMLSchemaErrorCode.cvc_elt_1_a));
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
				d(2, 15, 2, 18, code("cvc-pattern-valid")), //
				d(0, 1, 0, 6, XMLSchemaErrorCode.cvc_complex_type_2_2));
	}

	@Test
	public void typeAlternativeWithFullXPath() throws Exception {
		testDiagnosticsFor(String.format(INVALID_NUMBER, "alternative-full-xpath.xsd"),
				settings(SchemaVersion.auto, true), //
				d(2, 15, 2, 18, code("cvc-pattern-valid")), //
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
	public void xsdWithVcMinVersion() throws Exception {
		testXSDDiagnosticsFor(readXSD("assert.xsd"), settings(SchemaVersion.auto, false));
	}

	@Test
	public void xsdWithoutVcMinVersion() throws Exception {
		testXSDDiagnosticsFor(readXSD("assert-without-vc.xsd"), settings(SchemaVersion.auto, false),
				d(6, 4, 6, 13, XSDErrorCode.s4s_elt_invalid_content_1));
	}

	@Test
	public void xsdWithVersion11() throws Exception {
		testXSDDiagnosticsFor(readXSD("assert-without-vc.xsd"), settings(SchemaVersion.v1_1, false));
	}

	@Test
	public void xsdTypeAlternativeWithXPathSubset() throws Exception {
		testXSDDiagnosticsFor(readXSD("alternative-full-xpath.xsd"), settings(SchemaVersion.auto, false),
				d(18, 71, 18, 71, code("c-cta-xpath")));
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

	private static void testDiagnosticsFor(String xml, ContentModelSettings settings, Diagnostic... expected) {
		XMLAssert.testDiagnosticsFor(xml, null, null, null, true, settings, expected);
	}

	private static void testXSDDiagnosticsFor(String xsd, ContentModelSettings settings, Diagnostic... expected) {
		XMLAssert.testDiagnosticsFor(xsd, null, null, "test.xsd", true, settings, expected);
	}

	private static IXMLErrorCode code(String code) {
		return () -> code;
	}
}
