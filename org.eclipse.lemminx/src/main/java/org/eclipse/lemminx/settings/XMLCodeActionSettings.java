/*******************************************************************************
* Copyright (c) 2022 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.settings;

import org.eclipse.lsp4j.CodeActionCapabilities;

/**
 * A wrapper around LSP {@link CodeActionCapabilities}.
 *
 */
public class XMLCodeActionSettings {

	private CodeActionCapabilities capabilities;

	public void setCapabilities(CodeActionCapabilities capabilities) {
		this.capabilities = capabilities;
	}

	public CodeActionCapabilities getCapabilities() {
		return capabilities;
	}

	public boolean canSupportResolve() {
		return capabilities != null && capabilities.getResolveSupport() != null;
	}

	/**
	 * Merge the given code action settings in the settings.
	 *
	 * The code action capability is only merged when the given settings defines
	 * one, so that merging settings coming from a configuration change (which
	 * never carries client capabilities) doesn't erase the capability previously
	 * registered from the client's {@code initialize} request.
	 *
	 * @param newSettings the new settings to merge.
	 */
	public void merge(XMLCodeActionSettings newSettings) {
		if (newSettings.capabilities != null) {
			this.capabilities = newSettings.capabilities;
		}
	}

}
