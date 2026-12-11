/**
 *  Copyright (c) 2018 Angelo ZERR.
 *  All rights reserved. This program and the accompanying materials
 *  are made available under the terms of the Eclipse Public License v2.0
 *  which accompanies this distribution, and is available at
 *  http://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 *  Contributors:
 *  Angelo Zerr <angelo.zerr@gmail.com> - initial API and implementation
 */
package org.eclipse.lemminx.extensions.xsl;

import static org.eclipse.lemminx.XMLAssert.d;

import org.eclipse.lemminx.AbstractCacheBasedTest;
import org.eclipse.lemminx.XMLAssert;
import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.extensions.contentmodel.model.ContentModelManager;
import org.eclipse.lemminx.extensions.contentmodel.participants.XMLSchemaErrorCode;
import org.eclipse.lemminx.extensions.contentmodel.settings.ContentModelSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lsp4j.Diagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

/**
 * XSL completion tests which test the {@link XSLURIResolverExtension}.
 *
 */
public class XSLValidationExtensionsTest extends AbstractCacheBasedTest {

	@Test
	public void xslValid() throws BadLocationException {
		String xml = "<?xml version=\"1.0\"?>\r\n" + //
				"<xsl:stylesheet version=\"1.0\" xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"</xsl:stylesheet>";
		testDiagnosticsFor(xml);
	}

	@Test
	public void xslInvalid() throws BadLocationException {
		String xml = "<?xml version=\"1.0\"?>\r\n" + //
				"<xsl:stylesheet version=\"1.0\" xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"<xsl:bad-element />\r\n" + //
				"</xsl:stylesheet>";
		testDiagnosticsFor(xml, d(2, 1, 2, 16, XMLSchemaErrorCode.cvc_complex_type_2_4_a));
	}

	@Test
	@EnabledIf("org.eclipse.lemminx.extensions.xsd.utils.XSDProcessingOptions#isXSD11Supported")
	public void xsl30Valid() throws BadLocationException {
		// See https://github.com/redhat-developer/vscode-xml/issues/253
		String xml = "<?xml version=\"1.0\"?>\r\n" + //
				"<xsl:stylesheet version=\"3.0\" xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"<xsl:mode on-no-match=\"fail\" />\r\n" + //
				"<xsl:template match=\"/\">\r\n" + //
				"<xsl:assert test=\"true()\" />\r\n" + //
				"</xsl:template>\r\n" + //
				"</xsl:stylesheet>";
		testDiagnosticsFor(xml);
	}

	@Test
	@EnabledIf("org.eclipse.lemminx.extensions.xsd.utils.XSDProcessingOptions#isXSD11Supported")
	public void xsl30Invalid() throws BadLocationException {
		// The XML Schema of XSLT 3.0 declares vc:minVersion="1.1": with XML Schema
		// 1.0 it would be ignored, and no error would be reported
		String xml = "<?xml version=\"1.0\"?>\r\n" + //
				"<xsl:stylesheet version=\"3.0\" xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"<xsl:bad-element />\r\n" + //
				"</xsl:stylesheet>";
		testDiagnosticsFor(xml, d(2, 1, 2, 16, XMLSchemaErrorCode.cvc_complex_type_2_4_a));
	}

	@Test
	@EnabledIf("org.eclipse.lemminx.extensions.xsd.utils.XSDProcessingOptions#isXSD11Supported")
	public void xsl30DownloadDisabled() throws BadLocationException {
		// The schema for schemas imported by the XML Schema of XSLT 3.0 is embedded
		String xml = "<?xml version=\"1.0\"?>\r\n" + //
				"<xsl:stylesheet version=\"3.0\" xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\r\n" + //
				"<xsl:bad-element />\r\n" + //
				"</xsl:stylesheet>";
		ContentModelSettings settings = new ContentModelSettings();
		settings.setUseCache(true);
		XMLValidationRootSettings validation = new XMLValidationRootSettings();
		validation.setNoGrammar("ignore");
		settings.setValidation(validation);
		XMLAssert.testDiagnosticsFor(xml, null, ls -> {
			ContentModelManager contentModelManager = ls.getComponent(ContentModelManager.class);
			contentModelManager.setDownloadExternalResources(false);
		}, null, true, settings, d(2, 1, 2, 16, XMLSchemaErrorCode.cvc_complex_type_2_4_a));
	}

	private void testDiagnosticsFor(String xml, Diagnostic... expected) throws BadLocationException {
		XMLAssert.testDiagnosticsFor(xml, expected);
	}
}
