/**
 *  Copyright (c) 2021 Red Hat Inc. and others.
 *  All rights reserved. This program and the accompanying materials
 *  are made available under the terms of the Eclipse Public License v2.0
 *  which accompanies this distribution, and is available at
 *  http://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 *  Contributors:
 *  Red Hat Inc. - initial API and implementation
 */
package org.eclipse.lemminx.extensions.contentmodel.settings;

import org.eclipse.lemminx.commons.config.ConfigurationScope;
import org.eclipse.lemminx.commons.config.Scope;

/**
 * XML Schema settings.
 *
 */
public class XMLSchemaSettings {

	public XMLSchemaSettings() {
		setEnabled(SchemaEnabled.always);
		setVersion(SchemaVersion.auto);
	}

	public XMLSchemaSettings(XMLSchemaSettings other) {
		this.enabled = other.enabled;
		this.version = other.version;
		this.fullXPathForTypeAlternatives = other.fullXPathForTypeAlternatives;
	}

	@Scope(ConfigurationScope.RESOURCE)
	private SchemaEnabled enabled;

	@Scope(ConfigurationScope.RESOURCE)
	private SchemaVersion version;

	@Scope(ConfigurationScope.RESOURCE)
	private boolean fullXPathForTypeAlternatives;

	public void setEnabled(SchemaEnabled enabled) {
		this.enabled = enabled;
	}

	/**
	 * Returns the version of XML Schema used to process the XML Schemas.
	 */
	public SchemaVersion getVersion() {
		return version;
	}

	public void setVersion(SchemaVersion version) {
		this.version = version;
	}

	/**
	 * Returns true if the test of the XML Schema 1.1 type alternatives can use the
	 * full XPath 2.0 language, and false if it must use the subset defined by the
	 * XML Schema 1.1 specification.
	 */
	public boolean isFullXPathForTypeAlternatives() {
		return fullXPathForTypeAlternatives;
	}

	public void setFullXPathForTypeAlternatives(boolean fullXPathForTypeAlternatives) {
		this.fullXPathForTypeAlternatives = fullXPathForTypeAlternatives;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((enabled == null) ? 0 : enabled.hashCode());
		result = prime * result + ((version == null) ? 0 : version.hashCode());
		result = prime * result + (fullXPathForTypeAlternatives ? 1231 : 1237);
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj == null) {
			return false;
		}
		if (getClass() != obj.getClass()) {
			return false;
		}
		XMLSchemaSettings other = (XMLSchemaSettings) obj;
		if (enabled != other.enabled) {
			return false;
		}
		if (version != other.version) {
			return false;
		}
		if (fullXPathForTypeAlternatives != other.fullXPathForTypeAlternatives) {
			return false;
		}
		return true;
	}

	public SchemaEnabled getEnabled() {
		return enabled;
	}
}
