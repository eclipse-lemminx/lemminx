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
package org.eclipse.lemminx.extensions.contentmodel.settings;

import com.google.gson.annotations.SerializedName;

/**
 * Version of XML Schema used to process the XML Schemas.
 */
public enum SchemaVersion {

	/**
	 * XML Schema 1.1 for the XML Schemas whose root element declares
	 * <code>vc:minVersion="1.1"</code>, XML Schema 1.0 for the others.
	 */
	auto,

	@SerializedName("1.0")
	v1_0,

	@SerializedName("1.1")
	v1_1;
}
