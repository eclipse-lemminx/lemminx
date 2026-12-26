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
 *  Red Hat Inc. - Dynamic Server capabilities
 */
package org.eclipse.lemminx;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.eclipse.lemminx.client.ExtendedClientCapabilities;
import org.eclipse.lemminx.commons.ModelTextDocument;
import org.eclipse.lemminx.commons.ParentProcessWatcher.ProcessLanguageServer;
import org.eclipse.lemminx.commons.progress.ProgressSupport;
import org.eclipse.lemminx.customservice.ActionableNotification;
import org.eclipse.lemminx.customservice.AutoCloseTagResponse;
import org.eclipse.lemminx.customservice.AutoInsertParams;
import org.eclipse.lemminx.customservice.AutoInsertResponse;
import org.eclipse.lemminx.customservice.XMLLanguageClientAPI;
import org.eclipse.lemminx.customservice.XMLLanguageServerAPI;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.extensions.contentmodel.settings.ContentModelSettings;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lemminx.extensions.index.WorkspaceIndex;
import org.eclipse.lemminx.logs.LogHelper;
import org.eclipse.lemminx.services.ClosedDocumentCache;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.services.IXMLNotificationService;
import org.eclipse.lemminx.services.IXMLValidationService;
import org.eclipse.lemminx.services.XMLLanguageService;
import org.eclipse.lemminx.uriresolver.URIResolverExtensionManager;
import org.eclipse.lemminx.utils.DOMUtils;
import org.eclipse.lemminx.settings.AllXMLSettings;
import org.eclipse.lemminx.settings.InitializationOptionsSettings;
import org.eclipse.lemminx.settings.ServerSettings;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lemminx.settings.XMLCodeLensSettings;
import org.eclipse.lemminx.settings.XMLInlayHintSettings;
import org.eclipse.lemminx.settings.XMLSemanticTokensSettings;
import org.eclipse.lemminx.settings.XMLCompletionSettings;
import org.eclipse.lemminx.settings.XMLFoldingSettings;
import org.eclipse.lemminx.settings.XMLFormattingOptions;
import org.eclipse.lemminx.settings.XMLGeneralClientSettings;
import org.eclipse.lemminx.settings.XMLPreferences;
import org.eclipse.lemminx.settings.XMLSymbolSettings;
import org.eclipse.lemminx.settings.XMLTelemetrySettings;
import org.eclipse.lemminx.settings.capabilities.InitializationOptionsExtendedClientCapabilities;
import org.eclipse.lemminx.settings.capabilities.ServerCapabilitiesInitializer;
import org.eclipse.lemminx.settings.capabilities.XMLCapabilityManager;
import org.eclipse.lemminx.telemetry.TelemetryManager;
import org.eclipse.lemminx.utils.FilesUtils;
import org.eclipse.lemminx.utils.platform.Platform;
import org.eclipse.lsp4j.Command;
import org.eclipse.lsp4j.FileOperationFilter;
import org.eclipse.lsp4j.FileOperationOptions;
import org.eclipse.lsp4j.FileOperationPattern;
import org.eclipse.lsp4j.FileOperationsServerCapabilities;
import org.eclipse.lsp4j.InitializeParams;
import org.eclipse.lsp4j.InitializeResult;
import org.eclipse.lsp4j.InitializedParams;
import org.eclipse.lsp4j.MessageParams;
import org.eclipse.lsp4j.MessageType;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.ProgressParams;
import org.eclipse.lsp4j.ServerCapabilities;
import org.eclipse.lsp4j.SetTraceParams;
import org.eclipse.lsp4j.TextDocumentPositionParams;
import org.eclipse.lsp4j.WorkDoneProgressCreateParams;
import org.eclipse.lsp4j.WorkDoneProgressNotification;
import org.eclipse.lsp4j.jsonrpc.messages.Either;
import org.eclipse.lsp4j.services.LanguageClient;
import org.eclipse.lsp4j.services.TextDocumentService;
import org.eclipse.lsp4j.services.WorkspaceService;

/**
 * XML language server.
 *
 */
public class XMLLanguageServer implements ProcessLanguageServer, XMLLanguageServerAPI, IXMLDocumentProvider,
		IXMLNotificationService, IXMLValidationService, ProgressSupport {

	private static final Logger LOGGER = Logger.getLogger(XMLLanguageServer.class.getName());

	private final XMLLanguageService xmlLanguageService;
	private final XMLTextDocumentService xmlTextDocumentService;
	private final CompositeTextDocumentService compositeTextDocumentService;
	private final XMLWorkspaceService xmlWorkspaceService;
	private XMLLanguageClientAPI languageClient;
	private final ScheduledExecutorService delayer;
	private Integer parentProcessId;
	private XMLCapabilityManager capabilityManager;
	private TelemetryManager telemetryManager;
	private final ClosedDocumentCache closedDocumentCache;

	public XMLLanguageServer() {
		xmlTextDocumentService = new XMLTextDocumentService(this);
		compositeTextDocumentService = new CompositeTextDocumentService(xmlTextDocumentService, this);
		xmlWorkspaceService = new XMLWorkspaceService(this);

		xmlLanguageService = new XMLLanguageService();
		xmlLanguageService.setDocumentProvider(this);
		xmlLanguageService.setNotificationService(this);
		xmlLanguageService.setCommandService(xmlWorkspaceService);
		xmlLanguageService.setValidationService(this);
		xmlLanguageService.setProgressSupport(this);

		delayer = Executors.newScheduledThreadPool(1);
		closedDocumentCache = new ClosedDocumentCache();
	}

	@Override
	public CompletableFuture<InitializeResult> initialize(InitializeParams params) {
		Object initOptions = InitializationOptionsSettings.getSettings(params);
		Object xmlSettings = AllXMLSettings.getAllXMLSettings(initOptions);
		XMLGeneralClientSettings settings = XMLGeneralClientSettings.getGeneralXMLSettings(xmlSettings);

		LogHelper.initializeRootLogger(languageClient, settings == null ? null : settings.getLogs());

		LOGGER.info("Initializing XML Language server" + System.lineSeparator() + Platform.details());

		this.parentProcessId = params.getProcessId();

		xmlLanguageService.setTelemetryManager(getTelemetryManager());
		// Update XML language service extensions with InitializeParams
		xmlLanguageService.initializeParams(params);

		ExtendedClientCapabilities extendedClientCapabilities = InitializationOptionsExtendedClientCapabilities
				.getExtendedClientCapabilities(params);
		capabilityManager.setClientCapabilities(params.getCapabilities(), extendedClientCapabilities);

		xmlTextDocumentService.updateClientCapabilities(capabilityManager.getClientCapabilities().capabilities,
				capabilityManager.getClientCapabilities().getExtendedCapabilities());
		compositeTextDocumentService
				.setClientConfigurationSupport(capabilityManager.getClientCapabilities().capabilities != null
						&& capabilityManager.getClientCapabilities().capabilities.getWorkspace() != null
								? capabilityManager.getClientCapabilities().capabilities.getWorkspace()
										.getConfiguration()
								: null);

		updateSettings(initOptions, false /* already configured logging */ );

		ServerCapabilities nonDynamicServerCapabilities = ServerCapabilitiesInitializer.getNonDynamicServerCapabilities(
				capabilityManager.getClientCapabilities(), xmlTextDocumentService.isIncrementalSupport());

		// Register workspace/willRenameFiles for grammar files
		addWillRenameFilesCapability(nonDynamicServerCapabilities);

		return CompletableFuture.completedFuture(new InitializeResult(nonDynamicServerCapabilities));
	}

	private void addWillRenameFilesCapability(ServerCapabilities caps) {
		FileOperationPattern pattern = new FileOperationPattern("**/*.{xsd,dtd,rng,rnc,xsl,xslt,wsdl,xml}");
		FileOperationFilter filter = new FileOperationFilter(pattern);
		FileOperationOptions options = new FileOperationOptions(List.of(filter));
		FileOperationsServerCapabilities fileOps = new FileOperationsServerCapabilities();
		fileOps.setWillRename(options);
		if (caps.getWorkspace() == null) {
			caps.setWorkspace(new org.eclipse.lsp4j.WorkspaceServerCapabilities());
		}
		caps.getWorkspace().setFileOperations(fileOps);
	}

	/*
	 * Registers all capabilities that do not support client side preferences to
	 * turn on/off
	 *
	 * (non-Javadoc)
	 *
	 * @see org.eclipse.lsp4j.services.LanguageServer#initialized(org.eclipse.lsp4j.
	 * InitializedParams)
	 */
	@Override
	public void initialized(InitializedParams params) {
		capabilityManager.initializeCapabilities();
		xmlTextDocumentService.setInitialized();
		getTelemetryManager().onInitialized(params);
		xmlLanguageService.notifyInitialized(params);
		// Notify contributed services (e.g. RNC) when the workspace index scan finishes
		// so they can re-validate open documents whose diagnostics depend on cross-file data.
		WorkspaceIndex workspaceIndex = xmlLanguageService.getComponent(WorkspaceIndex.class);
		if (workspaceIndex != null) {
			workspaceIndex.getScanCompletedFuture()
					.thenRun(() -> compositeTextDocumentService.notifyIndexScanCompleted());
		}
	}

	/**
	 * Update XML settings configured from the client.
	 *
	 * @param initOptions the XML settings
	 */
	public synchronized void updateSettings(Object initOptions) {
		updateSettings(initOptions, true);
	}

	/**
	 * Update XML settings configured from the client.
	 *
	 * @param initOptions Settings the XML settings
	 * @param initLogs    whether to initialize the log handlers
	 */
	private synchronized void updateSettings(Object initOptions, boolean initLogs) {
		if (initOptions == null) {
			return;
		}
		// Update client settings
		Object initSettings = AllXMLSettings.getAllXMLSettings(initOptions);
		XMLGeneralClientSettings xmlClientSettings = XMLGeneralClientSettings.getGeneralXMLSettings(initSettings);
		if (xmlClientSettings != null) {
			if (initLogs) {
				// Update logs settings
				LogHelper.initializeRootLogger(languageClient, xmlClientSettings.getLogs());
			}

			XMLTelemetrySettings newTelemetry = xmlClientSettings.getTelemetry();
			if (newTelemetry != null) {
				getTelemetryManager().setEnabled(newTelemetry.isEnabled());
			}

			XMLFoldingSettings newFolding = xmlClientSettings.getFolding();
			if (newFolding != null) {
				xmlTextDocumentService.getSharedFoldingSettings().merge(newFolding);
			}
			// Update format settings
			XMLFormattingOptions formatterSettings = xmlClientSettings.getFormat();
			if (formatterSettings != null) {
				xmlTextDocumentService.getSharedFormattingSettings().merge(formatterSettings);
			}

			XMLCompletionSettings newCompletions = xmlClientSettings.getCompletion();
			if (newCompletions != null) {
				xmlTextDocumentService.updateCompletionSettings(newCompletions);
			}
			xmlTextDocumentService.getSharedSettings()
					.setLinkedEditingEnabled(xmlClientSettings.isLinkedEditingEnabled());

			XMLSymbolSettings newSymbols = xmlClientSettings.getSymbols();
			if (newSymbols != null) {
				xmlTextDocumentService.updateSymbolSettings(newSymbols);
			}

			XMLCodeLensSettings newCodeLens = xmlClientSettings.getCodeLens();
			if (newCodeLens != null) {
				xmlTextDocumentService.updateCodeLensSettings(newCodeLens);
			}

			XMLInlayHintSettings newInlayHint = xmlClientSettings.getInlayHint();
			if (newInlayHint != null) {
				xmlTextDocumentService.updateInlayHintSettings(newInlayHint);
			}

			XMLSemanticTokensSettings newSemanticTokens = xmlClientSettings.getSemanticTokens();
			if (newSemanticTokens != null) {
				xmlTextDocumentService.updateSemanticTokensSettings(newSemanticTokens);
			}

			XMLPreferences newPreferences = xmlClientSettings.getPreferences();
			if (newPreferences != null) {
				xmlTextDocumentService.updatePreferences(newPreferences);
			}

			ServerSettings serverSettings = xmlClientSettings.getServer();
			if (serverSettings != null) {
				String workDir = serverSettings.getNormalizedWorkDir();
				FilesUtils.setCachePathSetting(workDir);
			}
		}
		ContentModelSettings cmSettings = ContentModelSettings.getContentModelXMLSettings(initSettings);
		if (cmSettings != null) {
			XMLValidationRootSettings validationSettings = cmSettings.getValidation();
			xmlTextDocumentService.getValidationSettings().merge(validationSettings);

		}
		// Update XML language service extensions
		xmlTextDocumentService.updateSettings(initSettings);
		// Update contributed text document services (RNC, etc.)
		compositeTextDocumentService.updateContributedSettings(initSettings);
	}

	@Override
	public CompletableFuture<Object> shutdown() {
		xmlLanguageService.dispose();
		if (capabilityManager.getClientCapabilities().shouldLanguageServerExitOnShutdown()) {
			delayer.schedule(() -> exit(0), 1, TimeUnit.SECONDS);
		}
		return CompletableFuture.completedFuture(null);
	}

	@Override
	public void exit() {
		exit(0);
	}

	@Override
	public void exit(int exitCode) {
		delayer.shutdown();
		System.exit(exitCode);
	}

	@Override
	public TextDocumentService getTextDocumentService() {
		return compositeTextDocumentService;
	}

	@Override
	public WorkspaceService getWorkspaceService() {
		return xmlWorkspaceService;
	}

	public void setClient(LanguageClient languageClient) {
		this.languageClient = (XMLLanguageClientAPI) languageClient;
		capabilityManager = new XMLCapabilityManager(this.languageClient, xmlTextDocumentService);
		telemetryManager = new TelemetryManager(languageClient);
		xmlLanguageService.setCodeLensRefresher(uriFilter -> {
			if (xmlTextDocumentService.getSharedSettings().getCodeLensSettings().isRefreshSupport()
					&& compositeTextDocumentService.allDocumentUris().anyMatch(uriFilter)) {
				this.languageClient.refreshCodeLenses();
			}
		});
		xmlLanguageService.setDiagnosticsRefresher(documentFilter -> {
			xmlTextDocumentService.refreshDiagnostics(documentFilter);
		});
	}

	public XMLLanguageClientAPI getLanguageClient() {
		return languageClient;
	}

	public XMLLanguageService getXMLLanguageService() {
		return xmlLanguageService;
	}

	public ScheduledFuture<?> schedule(Runnable command, int delay, TimeUnit unit) {
		return delayer.schedule(command, delay, unit);
	}

	@Override
	public long getParentProcessId() {
		return parentProcessId != null ? parentProcessId : 0;
	}

	@Override
	public CompletableFuture<AutoInsertResponse> autoInsert(AutoInsertParams params) {
		return xmlTextDocumentService.computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().doAutoInsert(xmlDocument, params.getPosition(), params.getKind(),
					getSharedSettings(), cancelChecker);
		});
	}

	@Deprecated
	@Override
	public CompletableFuture<AutoCloseTagResponse> closeTag(TextDocumentPositionParams params) {
		return xmlTextDocumentService.computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			AutoInsertResponse response = getXMLLanguageService().doAutoClose(xmlDocument, params.getPosition(),
					getSharedSettings().getCompletionSettings(), cancelChecker);
			if (response == null) {
				return null;
			}
			return new AutoCloseTagResponse(response.snippet, response.range);
		});
	}

	@Override
	public CompletableFuture<Position> matchingTagPosition(TextDocumentPositionParams params) {
		return xmlTextDocumentService.computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().getMatchingTagPosition(xmlDocument, params.getPosition(), cancelChecker);
		});
	}

	@Override
	public DOMDocument getDocument(String uri) {
		// First check if document is open
		ModelTextDocument<DOMDocument, SharedSettings> document = xmlTextDocumentService.getDocument(uri);
		if (document != null) {
			return document.getModel();
		}
		
		// If not open, check cache for closed documents
		DOMDocument cachedDoc = closedDocumentCache.get(uri);
		if (cachedDoc != null) {
			return cachedDoc;
		}
		
		// Document not open and not in cache
		return null;
	}

	@Override
	public DOMDocument getOrLoadDocument(String uri, URIResolverExtensionManager resolverManager) {
		// First check if document is open or cached
		DOMDocument doc = getDocument(uri);
		if (doc != null) {
			return doc;
		}
		
		// Not found, load from disk
		DOMDocument loadedDoc = DOMUtils.loadDocument(uri, resolverManager);
		
		// Cache the loaded document if successful
		if (loadedDoc != null && !xmlTextDocumentService.documentIsOpen(uri)) {
			closedDocumentCache.put(uri, loadedDoc);
		}
		
		return loadedDoc;
	}

	/**
	 * Invalidates (removes) a document from the cache.
	 * Called when a document is opened, closed, or modified.
	 * 
	 * @param uri the document URI
	 */
	public void invalidateCachedDocument(String uri) {
		if (uri != null) {
			closedDocumentCache.remove(uri);
		}
	}

	@Override
	public void sendNotification(String message, MessageType messageType, Command... commands) {
		SharedSettings sharedSettings = getSharedSettings();
		if (sharedSettings.isActionableNotificationSupport() && sharedSettings.isOpenSettingsCommandSupport()) {
			ActionableNotification notification = new ActionableNotification().withSeverity(messageType)
					.withMessage(message).withCommands(Arrays.asList(commands));
			languageClient.actionableNotification(notification);
		} else {
			// the open settings command is not supported by the client, display a simple
			// message with LSP
			languageClient.showMessage(new MessageParams(messageType, message));
		}
	}

	@Override
	public SharedSettings getSharedSettings() {
		return xmlTextDocumentService.getSharedSettings();
	}

	@Override
	public Collection<DOMDocument> getAllDocuments() {
		return xmlTextDocumentService.allDocuments().stream() //
				.map(m -> m.getModel()) //
				.filter(Objects::nonNull) //
				.collect(Collectors.toList());
	}

	@Override
	public void validate(DOMDocument document, Map<String, Object> validationArgs) {
		xmlTextDocumentService.validate(document, validationArgs);
	}

	public XMLCapabilityManager getCapabilityManager() {
		return capabilityManager;
	}

	/**
	 * Returns the telemetry manager.
	 *
	 * @return the telemetry manager.
	 */
	public TelemetryManager getTelemetryManager() {
		return telemetryManager;
	}

	@Override
	public void setTrace(SetTraceParams params) {
		// to avoid having error in vscode, the method is implemented
		// FIXME : implement the behavior of this method.
	}

	@Override
	public boolean isWorkDoneProgressSupported() {
		return capabilityManager.getClientCapabilities().isWorkDoneProgressSupported();
	}

	@Override
	public CompletableFuture<Void> createProgress(WorkDoneProgressCreateParams params) {
		return getLanguageClient().createProgress(params);
	}

	@Override
	public void notifyProgress(String progressId, WorkDoneProgressNotification notification) {
		ProgressParams params = new ProgressParams(Either.forLeft(progressId), Either.forRight(notification));
		getLanguageClient().notifyProgress(params);
	}
}
