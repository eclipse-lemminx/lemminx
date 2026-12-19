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

import org.eclipse.lemminx.settings.PathPatternMatcher;

/**
 * Maps an XSLT file glob pattern to its source XML document path.
 *
 * <p>Used by {@code xml.xslt.sourceDocuments} setting to associate an XSLT
 * stylesheet with the XML document it transforms, enabling XPath
 * completion and hover based on the source document's schema.</p>
 *
 * <p>Example setting entry: {@code {"pattern":"**&#47;order.xsl","xml":"order.xml"}}.</p>
 */
public class XSLTSourceDocumentAssociation extends PathPatternMatcher {

	private String xml;

	/**
	 * Returns the path to the source XML document (absolute or relative to the
	 * XSLT file).
	 */
	public String getXml() {
		return xml;
	}

	public void setXml(String xml) {
		this.xml = xml;
	}
}
