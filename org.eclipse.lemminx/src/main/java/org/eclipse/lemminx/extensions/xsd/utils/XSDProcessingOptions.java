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
package org.eclipse.lemminx.extensions.xsd.utils;

import java.util.Arrays;
import java.util.function.BooleanSupplier;

import org.apache.xerces.impl.Constants;
import org.apache.xerces.impl.xs.XMLSchemaLoader;
import org.apache.xerces.impl.xs.XMLSchemaValidator;
import org.apache.xerces.xni.parser.XMLParserConfiguration;
import org.eclipse.lemminx.extensions.contentmodel.settings.SchemaVersion;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLSchemaSettings;

/**
 * Options used to process the XML Schemas, like the version of XML Schema.
 *
 * <p>
 * The XML Schemas compiled with different options differ, so the instances of
 * this class are used as the key of the compiled grammars in the grammar pool.
 * </p>
 */
public final class XSDProcessingOptions {

	/**
	 * Property of the parser configurations which holds the options, for the XML
	 * Schema validators that they create.
	 */
	public static final String PROPERTY = Constants.XERCES_PROPERTY_PREFIX + "lemminx/xsd-processing-options";

	// Constants.XML_SCHEMA_VERSION_PROPERTY with XML Schema 1.1 support
	private static final String SCHEMA_VERSION_PROPERTY = Constants.XERCES_PROPERTY_PREFIX
			+ "validation/schema/version";

	// Constants.CTA_FULL_XPATH_CHECKING_FEATURE with XML Schema 1.1 support
	private static final String CTA_FULL_XPATH_FEATURE = Constants.XERCES_FEATURE_PREFIX
			+ "validation/cta-full-xpath-checking";

	// Constants.W3C_XML_SCHEMA10_NS_URI with XML Schema 1.1 support
	private static final String XML_SCHEMA_10 = "http://www.w3.org/XML/XMLSchema/v1.0";

	// Constants.W3C_XML_SCHEMA11_NS_URI with XML Schema 1.1 support
	private static final String XML_SCHEMA_11 = "http://www.w3.org/XML/XMLSchema/v1.1";

	private static final boolean XSD11_SUPPORTED = Arrays.asList(new XMLSchemaLoader().getRecognizedProperties())
			.contains(SCHEMA_VERSION_PROPERTY);

	private final boolean xsd11;

	private final boolean fullXPathForTypeAlternatives;

	private XSDProcessingOptions(boolean xsd11, boolean fullXPathForTypeAlternatives) {
		this.xsd11 = xsd11;
		this.fullXPathForTypeAlternatives = fullXPathForTypeAlternatives;
	}

	/**
	 * Returns true if the XML Schema processor supports XML Schema 1.1, like
	 * xmlschema11-parser, and false if it supports only XML Schema 1.0, like
	 * Xerces-J 2.12.2.
	 */
	public static boolean isXSD11Supported() {
		return XSD11_SUPPORTED;
	}

	/**
	 * Returns the options to use according to the given settings: without
	 * support for XML Schema 1.1, XML Schema 1.0 is always used.
	 *
	 * @param settings      the XML Schema settings, or null for the default ones.
	 * @param declaresXSD11 tells if the XML Schemas declare that they need XML
	 *                      Schema 1.1, used with the "auto" version.
	 * @return the options to use according to the given settings.
	 */
	public static XSDProcessingOptions create(XMLSchemaSettings settings, BooleanSupplier declaresXSD11) {
		SchemaVersion version = settings != null ? settings.getVersion() : null;
		boolean xsd11 = XSD11_SUPPORTED && (version == SchemaVersion.v1_1
				|| (version != SchemaVersion.v1_0 && declaresXSD11.getAsBoolean()));
		boolean fullXPathForTypeAlternatives = settings != null && settings.isFullXPathForTypeAlternatives();
		return new XSDProcessingOptions(xsd11, fullXPathForTypeAlternatives);
	}

	/**
	 * Returns true if XML Schema 1.1 is used and false for XML Schema 1.0.
	 */
	public boolean isXSD11() {
		return xsd11;
	}

	/**
	 * Returns true if the test of the type alternatives can use the full XPath 2.0
	 * language and false if it must use the subset defined by XML Schema 1.1.
	 */
	public boolean isFullXPathForTypeAlternatives() {
		return fullXPathForTypeAlternatives;
	}

	/**
	 * Applies the options to the given XML Schema loader.
	 *
	 * @param loader the XML Schema loader.
	 */
	public void applyTo(XMLSchemaLoader loader) {
		if (XSD11_SUPPORTED) {
			loader.setProperty(SCHEMA_VERSION_PROPERTY, getSchemaVersion());
			loader.setFeature(CTA_FULL_XPATH_FEATURE, fullXPathForTypeAlternatives);
		}
	}

	/**
	 * Applies to the given parser configuration the options that its XML Schema
	 * validators read from it: the others must be applied to the validators with
	 * {@link #applyTo(XMLSchemaValidator)}.
	 *
	 * @param configuration the parser configuration.
	 */
	public void applyTo(XMLParserConfiguration configuration) {
		if (XSD11_SUPPORTED) {
			configuration.setFeature(CTA_FULL_XPATH_FEATURE, fullXPathForTypeAlternatives);
		}
	}

	/**
	 * Applies to the given XML Schema validator the options that it doesn't read
	 * from its parser configuration (see
	 * {@link #applyTo(XMLParserConfiguration)}).
	 *
	 * @param validator the XML Schema validator.
	 */
	public void applyTo(XMLSchemaValidator validator) {
		if (XSD11_SUPPORTED) {
			validator.setProperty(SCHEMA_VERSION_PROPERTY, getSchemaVersion());
		}
	}

	private String getSchemaVersion() {
		return xsd11 ? XML_SCHEMA_11 : XML_SCHEMA_10;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + (xsd11 ? 1231 : 1237);
		result = prime * result + (fullXPathForTypeAlternatives ? 1231 : 1237);
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj == null || getClass() != obj.getClass()) {
			return false;
		}
		XSDProcessingOptions other = (XSDProcessingOptions) obj;
		return xsd11 == other.xsd11 && fullXPathForTypeAlternatives == other.fullXPathForTypeAlternatives;
	}

	@Override
	public String toString() {
		return "XSDProcessingOptions [xsd11=" + xsd11 + ", fullXPathForTypeAlternatives="
				+ fullXPathForTypeAlternatives + "]";
	}
}
