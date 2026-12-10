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

import org.eclipse.lemminx.client.ExtendedCodeLensCapabilities;

/**
 * XML CodeLens settings
 * 
 * @author Angelo ZERR
 *
 */
public class XMLCodeLensSettings {

	private boolean enabled = false;

	// Not deserialized from JSON settings; set from client capabilities
	private transient boolean refreshSupport;

	private ExtendedCodeLensCapabilities codeLens;

	/**
	 * Returns true if codelens service is enabled and false otherwise.
	 * 
	 * @return true if codelens service is enabled and false otherwise.
	 */
	public boolean isEnabled() {
		return enabled;
	}

	/**
	 * Set true if codelens service is enabled and false otherwise.
	 * 
	 * @param enabled
	 */
	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	/**
	 * Returns true if the given code lens kind is supported by the client and false
	 * otherwise.
	 * 
	 * @param kind code lens kind
	 * @return true if the given code lens kind is supported by the client and false
	 *         otherwise.
	 */
	public boolean isSupportedByClient(String kind) {
		return codeLens != null && codeLens.getCodeLensKind() != null
				&& codeLens.getCodeLensKind().getValueSet() != null
				&& codeLens.getCodeLensKind().getValueSet().contains(kind);
	}

	/**
	 * Update the codelens client capabilities.
	 * 
	 * @param codelens client capabilities
	 */
	public void setCodeLens(ExtendedCodeLensCapabilities codeLens) {
		this.codeLens = codeLens;
	}

	/**
	 * Returns true if the client supports workspace/codeLens/refresh and false
	 * otherwise.
	 *
	 * @return true if the client supports workspace/codeLens/refresh and false
	 *         otherwise.
	 */
	public boolean isRefreshSupport() {
		return refreshSupport;
	}

	/**
	 * Set true if the client supports workspace/codeLens/refresh and false
	 * otherwise.
	 *
	 * @param refreshSupport
	 */
	public void setRefreshSupport(boolean refreshSupport) {
		this.refreshSupport = refreshSupport;
	}

	/**
	 * Merge the given code lens settings in the settings.
	 *
	 * The client capabilities (codeLens kind support, workspace/codeLens/refresh
	 * support) are only merged when the given settings actually carries them, so
	 * that merging settings coming from a configuration change (which never
	 * carries client capabilities) doesn't erase the capabilities previously
	 * registered from the client's {@code initialize} request.
	 *
	 * @param newSettings the new settings to merge.
	 */
	public void merge(XMLCodeLensSettings newSettings) {
		this.setEnabled(newSettings.isEnabled());
		this.refreshSupport = this.refreshSupport || newSettings.refreshSupport;
		if (newSettings.codeLens != null) {
			this.codeLens = newSettings.codeLens;
		}
	}
}
