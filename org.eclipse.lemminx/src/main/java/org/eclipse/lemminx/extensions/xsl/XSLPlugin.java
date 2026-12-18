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

import org.eclipse.lemminx.extensions.index.WorkspaceIndex;
import org.eclipse.lemminx.extensions.xsl.participants.XSLTSourceDocumentCodeLensParticipant;
import org.eclipse.lemminx.extensions.xsl.settings.XSLTSettings;
import org.eclipse.lemminx.extensions.xsl.xpath.XSLTXPathContextProvider;
import org.eclipse.lemminx.services.extensions.IXMLExtension;
import org.eclipse.lemminx.services.extensions.XMLExtensionsRegistry;
import org.eclipse.lemminx.services.extensions.save.ISaveContext;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lsp4j.InitializeParams;

/**
 * XSL plugin.
 */
public class XSLPlugin implements IXMLExtension {

	private XSLURIResolverExtension uiResolver;
	private XSLTXPathContextProvider xpathProvider;

	@Override
	public void start(InitializeParams params, XMLExtensionsRegistry registry) {
		uiResolver = new XSLURIResolverExtension(registry.getDocumentProvider());
		registry.getResolverExtensionManager().registerResolver(uiResolver);

		xpathProvider = new XSLTXPathContextProvider(registry.getDocumentProvider(),
				() -> registry.getComponent(WorkspaceIndex.class));

		XPathContextManager.getOrCreate(registry).registerProvider(xpathProvider);
		registry.registerCodeLensParticipant(new XSLTSourceDocumentCodeLensParticipant(xpathProvider));
	}

	@Override
	public void doSave(ISaveContext saveContext) {
		if (saveContext.getType() == ISaveContext.SaveContextType.SETTINGS && xpathProvider != null) {
			XSLTSettings settings = XSLTSettings.getXSLTSettings(saveContext.getSettings());
			xpathProvider.setXsltSettings(settings);
			saveContext.requestCodeLensRefresh();
		}
	}

	@Override
	public void stop(XMLExtensionsRegistry registry) {
		registry.getResolverExtensionManager().unregisterResolver(uiResolver);
	}
}
