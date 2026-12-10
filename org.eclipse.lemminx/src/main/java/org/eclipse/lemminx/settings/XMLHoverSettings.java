/*******************************************************************************
* Copyright (c) 2019 Red Hat Inc. and others.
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

import org.eclipse.lsp4j.HoverCapabilities;

/**
 * A wrapper around LSP {@link HoverCapabilities}.
 *
 */
public class XMLHoverSettings {

	private HoverCapabilities capabilities;

	public void setCapabilities(HoverCapabilities capabilities) {
		this.capabilities = capabilities;
	}

	public HoverCapabilities getCapabilities() {
		return capabilities;
	}

	/**
	 * Returns whether the client supports the given markup kind in
	 * hoverdocumentation.
	 *
	 * @param kind the markup kind (e.g. {@code MarkupKind.MARKDOWN}).
	 * @return {@code true} if the kind is supported, {@code false} otherwise.
	 */
	public boolean canSupportMarkupKind(String kind) {
		return capabilities != null && capabilities.getContentFormat() != null
				&& capabilities.getContentFormat().contains(kind);
	}

	/**
	 * Merge the given hover settings in the settings.
	 *
	 * The hover capability is only merged when the given settings defines one,
	 * so that merging settings coming from a configuration change (which never
	 * carries client capabilities) doesn't erase the capability previously
	 * registered from the client's {@code initialize} request.
	 *
	 * @param newSettings the new settings to merge.
	 */
	public void merge(XMLHoverSettings newSettings) {
		if (newSettings.capabilities != null) {
			this.capabilities = newSettings.capabilities;
		}
	}

}
