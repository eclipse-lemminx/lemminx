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

import static org.eclipse.lemminx.XMLAssert.ca;
import static org.eclipse.lemminx.XMLAssert.d;
import static org.eclipse.lemminx.XMLAssert.te;
import static org.eclipse.lemminx.XMLAssert.testCodeActionsFor;
import static org.eclipse.lemminx.XMLAssert.testDiagnosticsFor;

import org.eclipse.lemminx.AbstractCacheBasedTest;
import org.eclipse.lemminx.XMLAssert;
import org.eclipse.lemminx.extensions.contentmodel.settings.ContentModelSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.SchemaVersion;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lemminx.extensions.xsd.participants.XSDErrorCode;
import org.eclipse.lemminx.services.extensions.diagnostics.IXMLErrorCode;
import org.eclipse.lsp4j.Diagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;

/**
 * XML Schema processing when XML Schema 1.1 is not supported, like with
 * Xerces-J 2.12.2.
 */
@DisabledIf("org.eclipse.lemminx.extensions.xsd.utils.XSDProcessingOptions#isXSD11Supported")
public class XMLSchema11UnsupportedTest extends AbstractCacheBasedTest {

	@Test
	public void version11UsesXSD10() throws Exception {
		// xs:assert is invalid in XML Schema 1.0
		String xml = "<range xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\r\n" + //
				"	xsi:noNamespaceSchemaLocation=\"src/test/resources/xsd/xsd11/assert-without-vc.xsd\"\r\n" + //
				"	min=\"5\" max=\"1\" />";
		ContentModelSettings settings = new ContentModelSettings();
		settings.setUseCache(false);
		XMLValidationRootSettings validation = new XMLValidationRootSettings();
		validation.setNoGrammar("ignore");
		validation.getSchema().setVersion(SchemaVersion.v1_1);
		settings.setValidation(validation);
		XMLAssert.testDiagnosticsFor(xml, null, null, null, true, settings, d(1, 31, 1, 83, (IXMLErrorCode) null));
	}

	@Test
	public void noQuickFixToDeclareXSD11() throws Exception {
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
		testCodeActionsFor(xsd, d, ca(d, te(5, 3, 5, 36, "")));
	}
}
