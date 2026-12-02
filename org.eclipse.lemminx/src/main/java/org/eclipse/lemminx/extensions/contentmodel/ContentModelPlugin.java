/**
 *  Copyright (c) 2018 Angelo ZERR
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
package org.eclipse.lemminx.extensions.contentmodel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.eclipse.lemminx.XMLTextDocumentService.SaveContext;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.extensions.contentmodel.commands.AddCatalogEntryCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.AssociateGrammarCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.CheckBoundGrammarCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.CheckFilePatternCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.CreateCatalogCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.ListBindableCatalogEntriesCommand;
import org.eclipse.lemminx.commons.progress.ProgressSupport;
import org.eclipse.lemminx.extensions.contentmodel.commands.GenerateGrammarFromXMLCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.GenerateXMLFromGrammarCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.ListRootElementsCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.SurroundWithCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.XMLValidationAllFilesCommand;
import org.eclipse.lemminx.extensions.contentmodel.commands.XMLValidationFileCommand;
import org.eclipse.lemminx.extensions.contentmodel.model.ContentModelManager;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelCodeActionParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelCodeLensParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelCompletionParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelInlayHintParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelDocumentLinkParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelFormatterParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelHoverParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelSemanticTokensParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelSymbolsProviderParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.ContentModelTypeDefinitionParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.DocumentTelemetryParticipant;
import org.eclipse.lemminx.extensions.contentmodel.participants.diagnostics.ContentModelDiagnosticsParticipant;
import org.eclipse.lemminx.extensions.contentmodel.settings.ContentModelSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLDownloadExternalResourcesSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationSettings;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.services.IXMLValidationService;
import org.eclipse.lemminx.services.extensions.IGrammarReferenceContributor;
import org.eclipse.lemminx.services.extensions.IDocumentLinkParticipant;
import org.eclipse.lemminx.services.extensions.ITypeDefinitionParticipant;
import org.eclipse.lemminx.services.extensions.IWorkspaceServiceParticipant;
import org.eclipse.lemminx.services.extensions.IXMLExtension;
import org.eclipse.lemminx.services.extensions.XMLExtensionsRegistry;
import org.eclipse.lemminx.services.extensions.codeaction.ICodeActionParticipant;
import org.eclipse.lemminx.services.extensions.codelens.ICodeLensParticipant;
import org.eclipse.lemminx.services.extensions.commands.IXMLCommandService;
import org.eclipse.lemminx.services.extensions.inlayhint.IInlayHintParticipant;
import org.eclipse.lemminx.services.extensions.completion.ICompletionParticipant;
import org.eclipse.lemminx.services.extensions.diagnostics.IDiagnosticsParticipant;
import org.eclipse.lemminx.services.extensions.hover.IHoverParticipant;
import org.eclipse.lemminx.services.extensions.semantictokens.ISemanticTokensParticipant;
import org.eclipse.lemminx.services.extensions.save.ISaveContext;
import org.eclipse.lemminx.uriresolver.URIResolverExtensionManager;
import org.eclipse.lemminx.utils.DOMUtils;
import org.eclipse.lsp4j.DidChangeWorkspaceFoldersParams;
import org.eclipse.lsp4j.InitializeParams;
import org.eclipse.lsp4j.WorkspaceFolder;
import org.eclipse.lsp4j.WorkspaceFoldersChangeEvent;

/**
 * Content model plugin extension to provide:
 *
 * <ul>
 * <li>completion based on XML Schema, DTD...</li>
 * <li>hover based on XML Schema</li>
 * <li>diagnostics based on on XML Schema, DTD...</li>
 * </ul>
 */
public class ContentModelPlugin implements IXMLExtension {

	private final ICompletionParticipant completionParticipant;

	private final IHoverParticipant hoverParticipant;

	private final IDiagnosticsParticipant diagnosticsParticipant;

	private final ICodeActionParticipant codeActionParticipant;

	private IDocumentLinkParticipant documentLinkParticipant;

	private final ITypeDefinitionParticipant typeDefinitionParticipant;

	private ContentModelSymbolsProviderParticipant symbolsProviderParticipant;

	private ICodeLensParticipant codeLensParticipant;

	private IInlayHintParticipant inlayHintParticipant;

	ContentModelManager contentModelManager;

	private ContentModelSettings cmSettings;

	private XMLValidationRootSettings currentValidationSettings = new XMLValidationRootSettings();

	private DocumentTelemetryParticipant documentTelemetryParticipant;

	private ContentModelFormatterParticipant formatterParticipant;

	private ISemanticTokensParticipant semanticTokensParticipant;

	private IWorkspaceServiceParticipant workspaceServiceParticipant;

	private List<String> workspaceFolderUris;

	private IXMLDocumentProvider documentProvider;

	private IXMLValidationService validationService;

	private GenerateXMLFromGrammarCommand generateCommand;

	public ContentModelPlugin() {
		completionParticipant = new ContentModelCompletionParticipant();
		hoverParticipant = new ContentModelHoverParticipant();
		diagnosticsParticipant = new ContentModelDiagnosticsParticipant(this);
		codeActionParticipant = new ContentModelCodeActionParticipant();
		typeDefinitionParticipant = new ContentModelTypeDefinitionParticipant();
	}

	@Override
	public void doSave(ISaveContext context) {
		if (context.getType() == ISaveContext.SaveContextType.DOCUMENT) {
			// The save is done for a given XML file
			String documentURI = context.getUri();
			DOMDocument document = context.getDocument(documentURI);
			if (document != null && DOMUtils.isCatalog(document)) {
				// the XML document which has changed is a XML catalog.
				// 1) refresh catalogs
				contentModelManager.refreshCatalogs();
			}
			// 2) Validate all opened XML files except the catalog which have changed
			context.refreshDiagnostics(d -> {
				DOMDocument xml = context.getDocument(d.getDocumentURI());
				xml.resetGrammar();
				return !documentURI.equals(d.getDocumentURI());
			});
		} else {
			// Settings
			updateSettings(context);
		}
	}

	private void updateSettings(ISaveContext saveContext) {
		Object initializationOptionsSettings = saveContext.getSettings();
		cmSettings = ContentModelSettings.getContentModelXMLSettings(initializationOptionsSettings);
		if (cmSettings != null) {
			updateSettings(cmSettings, saveContext);
		} else {
			currentValidationSettings = new XMLValidationRootSettings();
			contentModelManager.setSchemaSettings(currentValidationSettings.getSchema());
		}
		if (generateCommand != null) {
			generateCommand.updateContentModelSettings(cmSettings);
		}
	}

	private void updateSettings(ContentModelSettings settings, ISaveContext context) {
		if (settings.getCatalogs() != null) {
			// Update XML catalog settings
			boolean catalogPathsChanged = contentModelManager.setCatalogs(settings.getCatalogs());
			if (catalogPathsChanged) {
				// Validate all opened XML files
				validateAllOpenedDocument(context);
				if (context instanceof SaveContext) {
					((SaveContext) context).setRefreshCodeLenses(true);
				}
			}
		}
		if (settings.getFileAssociations() != null) {
			// Update XML file associations
			boolean fileAssociationsChanged = contentModelManager.setFileAssociations(settings.getFileAssociations());
			if (fileAssociationsChanged) {
				// Validate all opened XML files
				validateAllOpenedDocument(context);
			}
		}
		// Update use cache, only if it is set in the settings.
		Boolean useCache = settings.isUseCache();
		if (useCache != null) {
			contentModelManager.setUseCache(useCache);
		}

		// Download external resources
		XMLDownloadExternalResourcesSettings downloadExternalResources = settings.getDownloadExternalResources();
		boolean downloadExternalResourcesEnabled = downloadExternalResources == null
				|| downloadExternalResources.isEnabled();
		if (contentModelManager.isDownloadExternalResources() != downloadExternalResourcesEnabled) {
			contentModelManager.setDownloadExternalResources(downloadExternalResourcesEnabled);
			// Validate all opened XML files
			validateAllOpenedDocument(context);
		}

		// Update symbols
		boolean showReferencedGrammars = settings.isShowReferencedGrammars();
		symbolsProviderParticipant.setEnabled(showReferencedGrammars);
		// Track if validation settings has changed
		XMLValidationRootSettings oldValidationSettings = currentValidationSettings;
		XMLValidationRootSettings validation = cmSettings.getValidation();
		currentValidationSettings = validation != null ? validation : new XMLValidationRootSettings();
		if (oldValidationSettings != null && !Objects.equals(oldValidationSettings, currentValidationSettings)) {
			context.refreshDiagnostics(d -> true);
			if (context instanceof SaveContext) {
				((SaveContext) context).setRefreshCodeLenses(true);
			}
		}
		contentModelManager.setResolveExternalEntities(currentValidationSettings.isResolveExternalEntities());
		contentModelManager.setSchemaSettings(currentValidationSettings.getSchema());
	}

	private void validateAllOpenedDocument(ISaveContext context) {
		// Validate all opened XML files
		context.refreshDiagnostics(d -> {
			DOMDocument xml = context.getDocument(d.getDocumentURI());
			if (xml == null) {
				return false;
			}
			xml.resetGrammar();
			return true;
		});
	}

	@Override
	public void start(InitializeParams params, XMLExtensionsRegistry registry) {
		URIResolverExtensionManager resolverManager = registry.getComponent(URIResolverExtensionManager.class);
		contentModelManager = new ContentModelManager(resolverManager);
		registry.registerComponent(contentModelManager);
		documentProvider = registry.getDocumentProvider();
		validationService = registry.getValidationService();
		if (params != null) {
			contentModelManager.setRootURI(params.getRootUri());
			workspaceFolderUris = getWorkspaceFolderUris(params);
			if (workspaceFolderUris != null) {
				contentModelManager.setWorkspaceFolderUris(new ArrayList<>(workspaceFolderUris));
			}
		}
		workspaceServiceParticipant = this::didChangeWorkspaceFolders;
		registry.registerWorkspaceServiceParticipant(workspaceServiceParticipant);
		documentLinkParticipant = new ContentModelDocumentLinkParticipant(resolverManager);
		registry.registerCompletionParticipant(completionParticipant);
		registry.registerHoverParticipant(hoverParticipant);
		registry.registerDiagnosticsParticipant(diagnosticsParticipant);
		registry.registerCodeActionParticipant(codeActionParticipant);
		registry.registerDocumentLinkParticipant(documentLinkParticipant);
		registry.registerTypeDefinitionParticipant(typeDefinitionParticipant);
		symbolsProviderParticipant = new ContentModelSymbolsProviderParticipant(contentModelManager);
		registry.registerSymbolsProviderParticipant(symbolsProviderParticipant);
		codeLensParticipant = new ContentModelCodeLensParticipant(this, contentModelManager);
		registry.registerCodeLensParticipant(codeLensParticipant);
		inlayHintParticipant = new ContentModelInlayHintParticipant(contentModelManager);
		registry.registerInlayHintParticipant(inlayHintParticipant);
		documentTelemetryParticipant = new DocumentTelemetryParticipant(registry.getTelemetryManager(),
				contentModelManager);
		registry.registerDocumentLifecycleParticipant(documentTelemetryParticipant);
		formatterParticipant = new ContentModelFormatterParticipant(contentModelManager);
		registry.registerFormatterParticipant(formatterParticipant);
		semanticTokensParticipant = new ContentModelSemanticTokensParticipant();
		registry.registerSemanticTokensParticipant(semanticTokensParticipant);

		// Contribute catalog grammar reference patterns to the workspace index
		registry.registerGrammarReferenceContributor(new CatalogGrammarReferenceContributor());

		// Register custom commands to re-validate XML files
		IXMLCommandService commandService = registry.getCommandService();
		if (commandService != null) {
			commandService.registerCommand(XMLValidationFileCommand.COMMAND_ID,
					new XMLValidationFileCommand(contentModelManager, documentProvider, validationService));
			commandService.registerCommand(XMLValidationAllFilesCommand.COMMAND_ID,
					new XMLValidationAllFilesCommand(contentModelManager, documentProvider, validationService));
			commandService.registerCommand(AssociateGrammarCommand.COMMAND_ID,
					new AssociateGrammarCommand(documentProvider, contentModelManager));
			commandService.registerCommand(CheckBoundGrammarCommand.COMMAND_ID,
					new CheckBoundGrammarCommand(documentProvider));
			commandService.registerCommand(CheckFilePatternCommand.COMMAND_ID, new CheckFilePatternCommand());
			commandService.registerCommand(SurroundWithCommand.COMMAND_ID,
					new SurroundWithCommand(documentProvider, contentModelManager));
			ProgressSupport progressSupport = registry.getProgressSupport();
			commandService.registerCommand(ListRootElementsCommand.COMMAND_ID,
					new ListRootElementsCommand(contentModelManager, progressSupport));
			generateCommand = new GenerateXMLFromGrammarCommand(contentModelManager, progressSupport);
			commandService.registerCommand(GenerateXMLFromGrammarCommand.COMMAND_ID, generateCommand);
			commandService.registerCommand(GenerateGrammarFromXMLCommand.COMMAND_ID,
					new GenerateGrammarFromXMLCommand(documentProvider, registry));
			commandService.registerCommand(ListBindableCatalogEntriesCommand.COMMAND_ID,
					new ListBindableCatalogEntriesCommand(contentModelManager));
			commandService.registerCommand(AddCatalogEntryCommand.COMMAND_ID,
					new AddCatalogEntryCommand(documentProvider));
			commandService.registerCommand(CreateCatalogCommand.COMMAND_ID,
					new CreateCatalogCommand());
		}
	}

	@Override
	public void stop(XMLExtensionsRegistry registry) {
		registry.unregisterCompletionParticipant(completionParticipant);
		registry.unregisterHoverParticipant(hoverParticipant);
		registry.unregisterDiagnosticsParticipant(diagnosticsParticipant);
		registry.unregisterCodeActionParticipant(codeActionParticipant);
		registry.unregisterDocumentLinkParticipant(documentLinkParticipant);
		registry.unregisterTypeDefinitionParticipant(typeDefinitionParticipant);
		registry.unregisterSymbolsProviderParticipant(symbolsProviderParticipant);
		registry.unregisterCodeLensParticipant(codeLensParticipant);
		registry.unregisterInlayHintParticipant(inlayHintParticipant);
		registry.unregisterDocumentLifecycleParticipant(documentTelemetryParticipant);
		registry.unregisterFormatterParticipant(formatterParticipant);
		registry.unregisterSemanticTokensParticipant(semanticTokensParticipant);
		registry.unregisterWorkspaceServiceParticipant(workspaceServiceParticipant);

		// Un-register custom commands to re-validate XML files
		IXMLCommandService commandService = registry.getCommandService();
		if (commandService != null) {
			commandService.unregisterCommand(XMLValidationFileCommand.COMMAND_ID);
			commandService.unregisterCommand(XMLValidationAllFilesCommand.COMMAND_ID);
			commandService.unregisterCommand(AssociateGrammarCommand.COMMAND_ID);
			commandService.unregisterCommand(CheckBoundGrammarCommand.COMMAND_ID);
			commandService.unregisterCommand(CheckFilePatternCommand.COMMAND_ID);
			commandService.unregisterCommand(SurroundWithCommand.COMMAND_ID);
			commandService.unregisterCommand(ListRootElementsCommand.COMMAND_ID);
			commandService.unregisterCommand(GenerateXMLFromGrammarCommand.COMMAND_ID);
			commandService.unregisterCommand(GenerateGrammarFromXMLCommand.COMMAND_ID);
			commandService.unregisterCommand(ListBindableCatalogEntriesCommand.COMMAND_ID);
			commandService.unregisterCommand(AddCatalogEntryCommand.COMMAND_ID);
			commandService.unregisterCommand(CreateCatalogCommand.COMMAND_ID);
		}
	}

	public ContentModelSettings getContentModelSettings() {
		return cmSettings;
	}

	public XMLValidationRootSettings getValidationRootSettings() {
		return currentValidationSettings;
	}

	public ContentModelManager getContentModelManager() {
		return contentModelManager;
	}

	private void didChangeWorkspaceFolders(DidChangeWorkspaceFoldersParams params) {
		WorkspaceFoldersChangeEvent event = params.getEvent();
		if (workspaceFolderUris == null) {
			workspaceFolderUris = new ArrayList<>();
		}
		if (event.getAdded() != null) {
			for (WorkspaceFolder folder : event.getAdded()) {
				workspaceFolderUris.add(folder.getUri());
			}
		}
		if (event.getRemoved() != null) {
			for (WorkspaceFolder folder : event.getRemoved()) {
				workspaceFolderUris.remove(folder.getUri());
			}
		}
		contentModelManager.setWorkspaceFolderUris(new ArrayList<>(workspaceFolderUris));
		if (documentProvider != null && validationService != null) {
			for (DOMDocument doc : documentProvider.getAllDocuments()) {
				doc.resetGrammar();
				validationService.validate(doc);
			}
		}
	}

	private static List<String> getWorkspaceFolderUris(InitializeParams params) {
		List<WorkspaceFolder> folders = params.getWorkspaceFolders();
		if (folders != null && !folders.isEmpty()) {
			List<String> uris = new ArrayList<>(folders.size());
			for (WorkspaceFolder folder : folders) {
				uris.add(folder.getUri());
			}
			return uris;
		}
		String rootUri = params.getRootUri();
		if (rootUri != null) {
			List<String> uris = new ArrayList<>(1);
			uris.add(rootUri);
			return uris;
		}
		return null;
	}

	/** Contributes OASIS XML Catalog {@code uri} attributes to the workspace index. */
	private static final class CatalogGrammarReferenceContributor implements IGrammarReferenceContributor {

		@Override
		public ExtractionKind classify(String elementLocalName, String attrLocalName, boolean hasPrefix) {
			if (!hasPrefix && "uri".equals(attrLocalName) && isCatalogEntry(elementLocalName)) {
				return ExtractionKind.PATH;
			}
			return null;
		}

		private static boolean isCatalogEntry(String elementLocalName) {
			return "uri".equals(elementLocalName) || "public".equals(elementLocalName)
					|| "system".equals(elementLocalName) || "systemSuffix".equals(elementLocalName)
					|| "uriSuffix".equals(elementLocalName);
		}
	}
}
