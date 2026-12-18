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
package org.eclipse.lemminx.extensions.xsl.settings;

import java.util.List;

import org.eclipse.lemminx.utils.JSONUtility;

/**
 * Settings under {@code xml.xslt.*}.
 *
 * <p>Deserialized from the {@code xml} section of the client settings object via
 * {@link #getXSLTSettings(Object)}. The JSON key {@code xslt} maps this class
 * to {@code xml.xslt.*}.</p>
 */
public class XSLTSettings {

	private List<XSLTSourceDocumentAssociation> sourceDocuments;

	public List<XSLTSourceDocumentAssociation> getSourceDocuments() {
		return sourceDocuments;
	}

	public void setSourceDocuments(List<XSLTSourceDocumentAssociation> sourceDocuments) {
		this.sourceDocuments = sourceDocuments;
	}

	/**
	 * Returns the source XML path for the given XSL URI, or {@code null} if no
	 * association matches.
	 *
	 * @param xslUri the URI of the XSLT file being edited
	 * @return the configured source XML path, or {@code null}
	 */
	public String findSourceXml(String xslUri) {
		if (sourceDocuments == null || xslUri == null) {
			return null;
		}
		for (XSLTSourceDocumentAssociation assoc : sourceDocuments) {
			if (assoc != null && assoc.matches(xslUri)) {
				return assoc.getXml();
			}
		}
		return null;
	}

	/**
	 * Deserializes XSLT settings from the raw {@code xml} settings object (the
	 * value of the {@code xml} key in the client's initialization options).
	 *
	 * @param initializationOptionsSettings the raw settings object
	 * @return the XSLT settings, or {@code null} if absent
	 */
	public static XSLTSettings getXSLTSettings(Object initializationOptionsSettings) {
		XSLTClientSettings wrapper = JSONUtility.toModel(initializationOptionsSettings, XSLTClientSettings.class);
		return wrapper != null ? wrapper.getXslt() : null;
	}

	/** Wrapper to extract {@code xml.xslt} from the full {@code xml.*} settings. */
	static class XSLTClientSettings {
		private XSLTSettings xslt;

		public XSLTSettings getXslt() {
			return xslt;
		}

		public void setXslt(XSLTSettings xslt) {
			this.xslt = xslt;
		}
	}
}
