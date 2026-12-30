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
package org.eclipse.lemminx.extensions.xpath;

import org.eclipse.lemminx.extensions.xpath.commands.GetXPathsCommand;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.services.extensions.IXMLExtension;
import org.eclipse.lemminx.services.extensions.XMLExtensionsRegistry;
import org.eclipse.lemminx.services.extensions.commands.IXMLCommandService;
import org.eclipse.lsp4j.InitializeParams;

/**
 * Plugin for XPath support.
 */
public class XPathPlugin implements IXMLExtension {

	@Override
	public void start(InitializeParams params, XMLExtensionsRegistry registry) {
		// Register XPath commands
		IXMLCommandService commandService = registry.getCommandService();
		if (commandService != null) {
			IXMLDocumentProvider documentProvider = registry.getDocumentProvider();
			commandService.registerCommand(GetXPathsCommand.COMMAND_ID, new GetXPathsCommand(documentProvider));
		}
	}

	@Override
	public void stop(XMLExtensionsRegistry registry) {
		// Unregister XPath commands
		IXMLCommandService commandService = registry.getCommandService();
		if (commandService != null) {
			commandService.unregisterCommand(GetXPathsCommand.COMMAND_ID);
		}
	}

}