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
package org.eclipse.lemminx.extensions.xsd;

import static org.eclipse.lemminx.XMLAssert.ca;
import static org.eclipse.lemminx.XMLAssert.d;
import static org.eclipse.lemminx.XMLAssert.te;
import static org.eclipse.lemminx.XMLAssert.testCodeActionsFor;
import static org.eclipse.lemminx.XMLAssert.testDiagnosticsFor;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.eclipse.lemminx.AbstractCacheBasedTest;
import org.eclipse.lemminx.XMLAssert.SettingsSaveContext;
import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.extensions.contentmodel.settings.ContentModelSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.SchemaVersion;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lemminx.extensions.xsd.participants.XSDErrorCode;
import org.eclipse.lemminx.services.XMLLanguageService;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lsp4j.CodeAction;
import org.eclipse.lsp4j.CodeActionContext;
import org.eclipse.lsp4j.Diagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

/**
 * Tests the code action which declares <code>vc:minVersion="1.1"</code> in the
 * XML Schemas that use XML Schema 1.1 constructs.
 */
@EnabledIf("org.eclipse.lemminx.extensions.xsd.utils.XSDProcessingOptions#isXSD11Supported")
public class XSD11CodeActionsTest extends AbstractCacheBasedTest {

	private static final String DECLARE_VC = " xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" vc:minVersion=\"1.1\"";

	@Test
	public void assertion() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:element name=\"range\">\r\n" + //
				"		<xs:complexType>\r\n" + //
				"			<xs:attribute name=\"min\" type=\"xs:int\" />\r\n" + //
				"			<xs:attribute name=\"max\" type=\"xs:int\" />\r\n" + //
				"			<xs:assert test=\"@min le @max\" />\r\n" + //
				"		</xs:complexType>\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(5, 4, 5, 13, XSDErrorCode.s4s_elt_invalid_content_1);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(5, 3, 5, 36, "")), ca(d, te(0, 54, 0, 54, DECLARE_VC)));
	}

	@Test
	public void typeAlternative() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" elementFormDefault=\"qualified\">\r\n" + //
				"	<xs:element name=\"value\" type=\"xs:string\">\r\n" + //
				"		<xs:alternative test=\"@kind = 'x'\" type=\"xs:string\" />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(2, 3, 2, 17, XSDErrorCode.s4s_elt_must_match_1);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(0, 85, 0, 85, DECLARE_VC)));
	}

	@Test
	public void identityConstraintReference() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" xmlns:my=\"urn:my\" targetNamespace=\"urn:my\">\r\n" + //
				"	<xs:element name=\"list\" type=\"xs:string\">\r\n" + //
				"		<xs:unique name=\"u\">\r\n" + //
				"			<xs:selector xpath=\".\" />\r\n" + //
				"			<xs:field xpath=\".\" />\r\n" + //
				"		</xs:unique>\r\n" + //
				"	</xs:element>\r\n" + //
				"	<xs:element name=\"other\" type=\"xs:string\">\r\n" + //
				"		<xs:unique ref=\"my:u\" />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(8, 13, 8, 16, XSDErrorCode.s4s_att_not_allowed);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(8, 12, 8, 23, "")), ca(d, te(0, 97, 0, 97, DECLARE_VC)));
	}

	@Test
	public void wildcardInAll() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:complexType name=\"T\">\r\n" + //
				"		<xs:all>\r\n" + //
				"			<xs:any />\r\n" + //
				"		</xs:all>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(3, 4, 3, 10, XSDErrorCode.s4s_elt_must_match_1);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(0, 54, 0, 54, DECLARE_VC)));
	}

	@Test
	public void maxOccursInAll() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:complexType name=\"T\">\r\n" + //
				"		<xs:all>\r\n" + //
				"			<xs:element name=\"e\" type=\"xs:string\" maxOccurs=\"2\" />\r\n" + //
				"		</xs:all>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(3, 51, 3, 54, XSDErrorCode.cos_all_limited_2);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(0, 54, 0, 54, DECLARE_VC)));
	}

	@Test
	public void versioningNamespaceAlreadyDeclared() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"	xmlns:v=\"http://www.w3.org/2007/XMLSchema-versioning\">\r\n" + //
				"	<xs:element name=\"value\" type=\"xs:string\">\r\n" + //
				"		<xs:alternative test=\"@kind = 'x'\" type=\"xs:string\" />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(3, 3, 3, 17, XSDErrorCode.s4s_elt_must_match_1);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(1, 54, 1, 54, " v:minVersion=\"1.1\"")));
	}

	@Test
	public void versioningNamespaceAsDefault() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"	xmlns=\"http://www.w3.org/2007/XMLSchema-versioning\">\r\n" + //
				"	<xs:element name=\"value\" type=\"xs:string\">\r\n" + //
				"		<xs:alternative test=\"@kind = 'x'\" type=\"xs:string\" />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(3, 3, 3, 17, XSDErrorCode.s4s_elt_must_match_1);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(1, 52, 1, 52, DECLARE_VC)));
	}

	@Test
	public void minVersion10() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"\r\n" + //
				"	xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" vc:minVersion=\"1.0\">\r\n" + //
				"	<xs:element name=\"value\" type=\"xs:string\">\r\n" + //
				"		<xs:alternative test=\"@kind = 'x'\" type=\"xs:string\" />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(3, 3, 3, 17, XSDErrorCode.s4s_elt_must_match_1);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(1, 70, 1, 75, "\"1.1\"")));
	}

	@Test
	public void attributeNotAllowedInXSD11() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:complexType name=\"T\" targetNamespace=\"urn:t\" />\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(1, 26, 1, 41, XSDErrorCode.s4s_att_not_allowed);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d, ca(d, te(1, 25, 1, 49, "")));
	}

	@Test
	public void xsd10Forced() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:element name=\"value\" type=\"xs:string\">\r\n" + //
				"		<xs:alternative test=\"@kind = 'x'\" type=\"xs:string\" />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(2, 3, 2, 17, XSDErrorCode.s4s_elt_must_match_1);
		XMLLanguageService xmlLanguageService = new XMLLanguageService();
		ContentModelSettings settings = new ContentModelSettings();
		settings.setUseCache(false);
		XMLValidationRootSettings validation = new XMLValidationRootSettings();
		validation.getSchema().setVersion(SchemaVersion.v1_0);
		settings.setValidation(validation);
		xmlLanguageService.doSave(new SettingsSaveContext(settings));
		DOMDocument document = DOMParser.getInstance().parse(xsd, "test.xml",
				xmlLanguageService.getResolverExtensionManager());
		CodeActionContext context = new CodeActionContext(Arrays.asList(d));
		List<CodeAction> actions = xmlLanguageService.doCodeActions(context, d.getRange(), document,
				new SharedSettings(), () -> {
				});
		assertEquals(Collections.emptyList(), actions);
		// Resetting the settings no longer forces XML Schema 1.0
		xmlLanguageService.doSave(new SettingsSaveContext((Object) null));
		actions = xmlLanguageService.doCodeActions(context, d.getRange(), document, new SharedSettings(), () -> {
		});
		assertEquals(1, actions.size());
	}

	@Test
	public void noXSD11Construct() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:element name=\"value\" type=\"xs:string\">\r\n" + //
				"		<xs:import />\r\n" + //
				"	</xs:element>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(2, 3, 2, 12, XSDErrorCode.s4s_elt_must_match_1);
		testDiagnosticsFor(xsd, d);
		testCodeActionsFor(xsd, d);
	}

	@Test
	public void builtInTypes() throws BadLocationException {
		for (String type : Arrays.asList("anyAtomicType", "dateTimeStamp", "dayTimeDuration", "error",
				"yearMonthDuration")) {
			String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
					"	<xs:element name=\"e\" type=\"xs:" + type + "\" />\r\n" + //
					"</xs:schema>";
			int end = 32 + type.length();
			Diagnostic d = d(1, 27, 1, end, XSDErrorCode.src_resolve_4_2);
			Diagnostic other = d(1, 27, 1, end, XSDErrorCode.src_resolve);
			testDiagnosticsFor(xsd, d, other);
			testCodeActionsFor(xsd, d, ca(d, te(0, 54, 0, 54, DECLARE_VC)));
			// Only once for the same type
			testCodeActionsFor(xsd, other);
		}
	}

	@Test
	public void builtInTypeNameAsElement() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:complexType name=\"T\">\r\n" + //
				"		<xs:sequence>\r\n" + //
				"			<xs:element ref=\"xs:error\" />\r\n" + //
				"		</xs:sequence>\r\n" + //
				"	</xs:complexType>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(3, 19, 3, 29, XSDErrorCode.src_resolve_4_2);
		testDiagnosticsFor(xsd, d, d(3, 19, 3, 29, XSDErrorCode.src_resolve));
		testCodeActionsFor(xsd, d);
	}

	@Test
	public void builtInTypeAsBase() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\r\n" + //
				"	<xs:simpleType name=\"s\">\r\n" + //
				"		<xs:restriction base=\"xs:dayTimeDuration\" />\r\n" + //
				"	</xs:simpleType>\r\n" + //
				"</xs:schema>";
		Diagnostic d = d(2, 23, 2, 43, XSDErrorCode.src_resolve_4_2);
		testDiagnosticsFor(xsd, d, d(2, 23, 2, 43, XSDErrorCode.src_resolve));
		testCodeActionsFor(xsd, d, ca(d, te(0, 54, 0, 54, DECLARE_VC)));
	}

	@Test
	public void unknownBuiltInType() throws BadLocationException {
		String xsd = "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\" xmlns:my=\"urn:my\" targetNamespace=\"urn:my\">\r\n" + //
				"	<xs:element name=\"a\" type=\"xs:foo\" />\r\n" + //
				"	<xs:element name=\"b\" type=\"my:error\" />\r\n" + //
				"</xs:schema>";
		Diagnostic unknown = d(1, 27, 1, 35, XSDErrorCode.src_resolve_4_2);
		Diagnostic otherNamespace = d(2, 27, 2, 37, XSDErrorCode.src_resolve);
		testDiagnosticsFor(xsd, unknown, d(1, 27, 1, 35, XSDErrorCode.src_resolve), otherNamespace);
		testCodeActionsFor(xsd, unknown);
		testCodeActionsFor(xsd, otherNamespace);
	}
}
