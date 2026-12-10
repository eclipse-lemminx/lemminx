/**
 *  Copyright (c) 2018, 2026 Angelo ZERR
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
package org.eclipse.lemminx.services.extensions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.lemminx.commons.progress.ProgressSupport;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.services.IXMLNotificationService;
import org.eclipse.lemminx.services.IXMLValidationService;
import org.eclipse.lemminx.services.extensions.codeaction.ICodeActionParticipant;
import org.eclipse.lemminx.services.extensions.codelens.ICodeLensParticipant;
import org.eclipse.lemminx.services.extensions.commands.IXMLCommandService;
import org.eclipse.lemminx.services.extensions.completion.ICompletionParticipant;
import org.eclipse.lemminx.services.extensions.diagnostics.IDiagnosticsParticipant;
import org.eclipse.lemminx.services.extensions.format.IFormatterParticipant;
import org.eclipse.lemminx.services.extensions.hover.IHoverParticipant;
import org.eclipse.lemminx.services.extensions.inlayhint.IInlayHintParticipant;
import org.eclipse.lemminx.services.extensions.inlinecompletion.IInlineCompletionParticipant;
import org.eclipse.lemminx.services.extensions.rename.IRenameParticipant;
import org.eclipse.lemminx.services.extensions.semantictokens.ISemanticTokensParticipant;
import org.eclipse.lemminx.services.extensions.save.ISaveContext;
import org.eclipse.lemminx.services.extensions.save.ISaveContext.SaveContextType;
import org.eclipse.lemminx.telemetry.TelemetryManager;
import org.eclipse.lemminx.uriresolver.URIResolverExtensionManager;
import org.eclipse.lsp4j.InitializeParams;
import org.eclipse.lsp4j.InitializedParams;

/**
 * XML extensions registry.
 *
 */
public class XMLExtensionsRegistry implements IComponentProvider, IDiagnosticsRefresher {

	private static final Logger LOGGER = Logger.getLogger(XMLExtensionsRegistry.class.getName());

	private final URIResolverExtensionManager resolverExtensionManager;
	private final Collection<IXMLExtension> extensions;
	private final List<ICompletionParticipant> completionParticipants;
	private final List<IHoverParticipant> hoverParticipants;
	private final List<IDiagnosticsParticipant> diagnosticsParticipants;
	private final List<ICodeActionParticipant> codeActionsParticipants;
	private final List<IDocumentLinkParticipant> documentLinkParticipants;
	private final List<IDocumentColorParticipant> documentColorParticipants;
	private final List<IDefinitionParticipant> definitionParticipants;
	private final List<ITypeDefinitionParticipant> typeDefinitionParticipants;
	private final List<IReferenceParticipant> referenceParticipants;
	private final List<ITypeHierarchyParticipant> typeHierarchyParticipants;
	private final List<ICodeLensParticipant> codeLensParticipants;
	private final List<IHighlightingParticipant> highlightingParticipants;
	private final List<IRenameParticipant> renameParticipants;
	private final List<ILinkedEditingRangesParticipant> linkedEditingRangesParticipants;
	private final List<IFormatterParticipant> formatterParticipants;
	private final List<ISymbolsProviderParticipant> symbolsProviderParticipants;
	private final List<IWorkspaceServiceParticipant> workspaceServiceParticipants;
	private final List<IDocumentLifecycleParticipant> documentLifecycleParticipants;
	private final List<IInlayHintParticipant> inlayHintParticipants;
	private final List<IInlineCompletionParticipant> inlineCompletionParticipants;
	private final List<ISemanticTokensParticipant> semanticTokensParticipants;
	private final List<IGrammarReferenceContributor> grammarReferenceContributors;
	private final List<IIndexFileScannerContributor> indexFileScannerContributors;
	private IXMLDocumentProvider documentProvider;
	private IXMLValidationService validationService;
	private IXMLCommandService commandService;
	private ProgressSupport progressSupport;
	
	private InitializeParams params;

	private ISaveContext initialSaveContext;

	private boolean initialized;

	private IXMLNotificationService notificationService;

	private Consumer<Predicate<String>> codeLensRefresher;

	private Consumer<Predicate<DOMDocument>> diagnosticsRefresher;

	private final Map<Class<?>, Object> components;

	private TelemetryManager telemetryManager;

	public XMLExtensionsRegistry() {
		extensions = new ArrayList<>();
		completionParticipants = new ArrayList<>();
		hoverParticipants = new ArrayList<>();
		diagnosticsParticipants = new ArrayList<>();
		codeActionsParticipants = new ArrayList<>();
		documentLinkParticipants = new ArrayList<>();
		documentColorParticipants = new ArrayList<>();
		definitionParticipants = new ArrayList<>();
		typeDefinitionParticipants = new ArrayList<>();
		referenceParticipants = new ArrayList<>();
		typeHierarchyParticipants = new ArrayList<>();
		codeLensParticipants = new ArrayList<>();
		highlightingParticipants = new ArrayList<>();
		renameParticipants = new ArrayList<>();
		linkedEditingRangesParticipants = new ArrayList<>();
		formatterParticipants = new ArrayList<>();
		symbolsProviderParticipants = new ArrayList<>();
		workspaceServiceParticipants = new ArrayList<>();
		documentLifecycleParticipants = new ArrayList<>();
		inlayHintParticipants = new ArrayList<>();
		inlineCompletionParticipants = new ArrayList<>();
		semanticTokensParticipants = new ArrayList<>();
		grammarReferenceContributors = new ArrayList<>();
		indexFileScannerContributors = new ArrayList<>();
		resolverExtensionManager = new URIResolverExtensionManager();
		components = new HashMap<>();
		telemetryManager = new TelemetryManager(null);
		registerComponent(resolverExtensionManager);
	}

	public void registerComponent(Object component) {
		this.components.put(component.getClass(), component);
	}

	@Override
	public <T> T getComponent(Class clazz) {
		return (T) components.get(clazz);
	}

	public void registerGrammarReferenceContributor(IGrammarReferenceContributor contributor) {
		grammarReferenceContributors.add(contributor);
	}

	public List<IGrammarReferenceContributor> getGrammarReferenceContributors() {
		return grammarReferenceContributors;
	}

	public void registerIndexFileScannerContributor(IIndexFileScannerContributor contributor) {
		indexFileScannerContributors.add(contributor);
	}

	public List<IIndexFileScannerContributor> getIndexFileScannerContributors() {
		return indexFileScannerContributors;
	}

	public void initializeParams(InitializeParams params) {
		if (initialized) {
			extensions.stream().forEach(extension -> {
				try {
					extension.start(params, this);
				} catch (Exception e) {
					LOGGER.log(Level.SEVERE, "Error while starting extension <" + extension.getClass().getName() + ">",
							e);
				}
			});
		} else {
			this.params = params;
		}
	}

	public void doSave(ISaveContext saveContext) {
		if (initialized) {
			extensions.stream().forEach(extension -> extension.doSave(saveContext));
			// After all extensions have processed the save, dispatch any pending refresh
			// that one of them requested via ISaveContext.requestCodeLensRefresh().
			// All calls are coalesced: N plugins requesting → 1 notification sent.
			if (saveContext != null && saveContext.isCodeLensRefreshRequested()) {
				refreshCodeLenses();
			}
		} else if (this.initialSaveContext == null
				|| (saveContext != null && saveContext.getType() == SaveContextType.SETTINGS)) {
			// capture initial configuration iff:
			// 1. the saveContext is for configuration, not document save
			// 2. we haven't captured settings before
			this.initialSaveContext = saveContext;
		}
	}

	public void notifyInitialized(InitializedParams params) {
		initializeIfNeeded();
		extensions.forEach(extension -> {
			try {
				extension.initialized(params, this);
			} catch (Exception e) {
				LOGGER.log(Level.SEVERE,
						"Error while notifying initialized for extension <" + extension.getClass().getName() + ">", e);
			}
		});
	}

	public Collection<IXMLExtension> getExtensions() {
		initializeIfNeeded();
		return extensions;
	}

	public Collection<ICompletionParticipant> getCompletionParticipants() {
		initializeIfNeeded();
		return completionParticipants;
	}

	public Collection<IHoverParticipant> getHoverParticipants() {
		initializeIfNeeded();
		return hoverParticipants;
	}

	public Collection<IDiagnosticsParticipant> getDiagnosticsParticipants() {
		initializeIfNeeded();
		return diagnosticsParticipants;
	}

	public List<ICodeActionParticipant> getCodeActionsParticipants() {
		initializeIfNeeded();
		return codeActionsParticipants;
	}

	public Collection<IDocumentLinkParticipant> getDocumentLinkParticipants() {
		initializeIfNeeded();
		return documentLinkParticipants;
	}

	public Collection<IDocumentColorParticipant> getDocumentColorParticipants() {
		initializeIfNeeded();
		return documentColorParticipants;
	}

	public Collection<IDefinitionParticipant> getDefinitionParticipants() {
		initializeIfNeeded();
		return definitionParticipants;
	}

	public Collection<ITypeDefinitionParticipant> getTypeDefinitionParticipants() {
		initializeIfNeeded();
		return typeDefinitionParticipants;
	}

	public Collection<IReferenceParticipant> getReferenceParticipants() {
		initializeIfNeeded();
		return referenceParticipants;
	}

	public Collection<ITypeHierarchyParticipant> getTypeHierarchyParticipants() {
		initializeIfNeeded();
		return typeHierarchyParticipants;
	}

	public Collection<ICodeLensParticipant> getCodeLensParticipants() {
		initializeIfNeeded();
		return codeLensParticipants;
	}

	public Collection<IHighlightingParticipant> getHighlightingParticipants() {
		initializeIfNeeded();
		return highlightingParticipants;
	}

	public Collection<IRenameParticipant> getRenameParticipants() {
		initializeIfNeeded();
		return renameParticipants;
	}

	public List<ILinkedEditingRangesParticipant> getLinkedEditingRangesParticipants() {
		initializeIfNeeded();
		return linkedEditingRangesParticipants;
	}

	public Collection<IFormatterParticipant> getFormatterParticipants() {
		initializeIfNeeded();
		return formatterParticipants;
	}

	public Collection<ISymbolsProviderParticipant> getSymbolsProviderParticipants() {
		initializeIfNeeded();
		return symbolsProviderParticipants;
	}

	/**
	 * Return the registered workspace service participants.
	 *
	 * @return the registered workspace service participants.
	 * @since 0.14.2
	 */
	public Collection<IWorkspaceServiceParticipant> getWorkspaceServiceParticipants() {
		initializeIfNeeded();
		return workspaceServiceParticipants;
	}

	/**
	 * Return the registered document lifecycle participants.
	 *
	 * @return the registered document lifecycle participants.
	 * @since 0.18.0
	 */
	public List<IDocumentLifecycleParticipant> getDocumentLifecycleParticipants() {
		initializeIfNeeded();
		return documentLifecycleParticipants;
	}

	/**
	 * Return the registered inline completion participants.
	 *
	 * @return the registered inline completion participants.
	 */
	public List<IInlineCompletionParticipant> getInlineCompletionParticipants() {
		initializeIfNeeded();
		return inlineCompletionParticipants;
	}

	public void initializeIfNeeded() {
		if (initialized) {
			return;
		}
		initialize();
	}

	private synchronized void initialize() {

		if (initialized) {
			return;
		}

		if (commandService != null) {
			commandService.beginCommandsRegistration();
		}
		Iterator<IXMLExtension> extensions = ServiceLoader.load(IXMLExtension.class).iterator();
		while (extensions.hasNext()) {
			try {
				registerExtension(extensions.next());
			} catch (ServiceConfigurationError e) {
				LOGGER.log(Level.SEVERE, "Error while instantiating extension", e);
			}
		}
		initialized = true;
		if (commandService != null) {
			commandService.endCommandsRegistration();
		}
	}

	void registerExtension(IXMLExtension extension) {
		try {
			extensions.add(extension);
			extension.start(params, this);
			if (initialSaveContext != null) {
				extension.doSave(initialSaveContext);
			}
		} catch (Exception e) {
			LOGGER.log(Level.SEVERE, "Error while initializing extension <" + extension.getClass().getName() + ">", e);
		}
	}

	void unregisterExtension(IXMLExtension extension) {
		try {
			extensions.remove(extension);
			extension.stop(this);
		} catch (Exception e) {
			LOGGER.log(Level.SEVERE, "Error while stopping extension <" + extension.getClass().getName() + ">", e);
		}
	}

	/**
	 * Unregisters all registered extensions.
	 */
	public void dispose() {
		// Copy the list of extensions to avoid ConcurrentModificationError
		List<IXMLExtension> extensionReferences = new ArrayList<>();
		extensions.forEach(extensionReferences::add);
		extensionReferences.forEach(this::unregisterExtension);
	}

	public void registerCompletionParticipant(ICompletionParticipant completionParticipant) {
		completionParticipants.add(completionParticipant);
	}

	public void unregisterCompletionParticipant(ICompletionParticipant completionParticipant) {
		completionParticipants.remove(completionParticipant);
	}

	public void registerHoverParticipant(IHoverParticipant hoverParticipant) {
		hoverParticipants.add(hoverParticipant);
	}

	public void unregisterHoverParticipant(IHoverParticipant hoverParticipant) {
		hoverParticipants.remove(hoverParticipant);
	}

	public void registerDiagnosticsParticipant(IDiagnosticsParticipant diagnosticsParticipant) {
		diagnosticsParticipants.add(diagnosticsParticipant);
	}

	public void unregisterDiagnosticsParticipant(IDiagnosticsParticipant diagnosticsParticipant) {
		diagnosticsParticipants.remove(diagnosticsParticipant);
	}

	public void registerCodeActionParticipant(ICodeActionParticipant codeActionsParticipant) {
		codeActionsParticipants.add(codeActionsParticipant);
	}

	public void unregisterCodeActionParticipant(ICodeActionParticipant codeActionsParticipant) {
		codeActionsParticipants.remove(codeActionsParticipant);
	}

	public void registerDocumentLinkParticipant(IDocumentLinkParticipant documentLinkParticipant) {
		documentLinkParticipants.add(documentLinkParticipant);
	}

	public void unregisterDocumentLinkParticipant(IDocumentLinkParticipant documentLinkParticipant) {
		documentLinkParticipants.remove(documentLinkParticipant);
	}

	public void registerDocumentColorParticipant(IDocumentColorParticipant documentColorParticipant) {
		documentColorParticipants.add(documentColorParticipant);
	}

	public void unregisterDocumentColorParticipant(IDocumentColorParticipant documentColorParticipant) {
		documentColorParticipants.remove(documentColorParticipant);
	}

	public void registerDefinitionParticipant(IDefinitionParticipant definitionParticipant) {
		definitionParticipants.add(definitionParticipant);
	}

	public void unregisterDefinitionParticipant(IDefinitionParticipant definitionParticipant) {
		definitionParticipants.remove(definitionParticipant);
	}

	public void registerTypeDefinitionParticipant(ITypeDefinitionParticipant typeDefinitionParticipant) {
		typeDefinitionParticipants.add(typeDefinitionParticipant);
	}

	public void unregisterTypeDefinitionParticipant(ITypeDefinitionParticipant typeDefinitionParticipant) {
		typeDefinitionParticipants.remove(typeDefinitionParticipant);
	}

	public void registerReferenceParticipant(IReferenceParticipant referenceParticipant) {
		referenceParticipants.add(referenceParticipant);
	}

	public void unregisterReferenceParticipant(IReferenceParticipant referenceParticipant) {
		referenceParticipants.remove(referenceParticipant);
	}

	public void registerTypeHierarchyParticipant(ITypeHierarchyParticipant typeHierarchyParticipant) {
		typeHierarchyParticipants.add(typeHierarchyParticipant);
	}

	public void unregisterTypeHierarchyParticipant(ITypeHierarchyParticipant typeHierarchyParticipant) {
		typeHierarchyParticipants.remove(typeHierarchyParticipant);
	}

	public void registerCodeLensParticipant(ICodeLensParticipant codeLensParticipant) {
		codeLensParticipants.add(codeLensParticipant);
	}

	public void unregisterCodeLensParticipant(ICodeLensParticipant codeLensParticipant) {
		codeLensParticipants.remove(codeLensParticipant);
	}

	public void registerHighlightingParticipant(IHighlightingParticipant highlightingParticipant) {
		highlightingParticipants.add(highlightingParticipant);
	}

	public void unregisterHighlightingParticipant(IHighlightingParticipant highlightingParticipant) {
		highlightingParticipants.remove(highlightingParticipant);
	}

	public void registerRenameParticipant(IRenameParticipant renameParticipant) {
		renameParticipants.add(renameParticipant);
	}

	public void unregisterRenameParticipant(IRenameParticipant renameParticipant) {
		renameParticipants.remove(renameParticipant);
	}

	public void registerLinkedEditingRangesParticipants(
			ILinkedEditingRangesParticipant linkedEditingRangesParticipant) {
		linkedEditingRangesParticipants.add(linkedEditingRangesParticipant);
	}

	public void unregisterLinkedEditingRangesParticipants(
			ILinkedEditingRangesParticipant linkedEditingRangesParticipant) {
		linkedEditingRangesParticipants.remove(linkedEditingRangesParticipant);
	}

	public void registerFormatterParticipant(IFormatterParticipant formatterParticipant) {
		formatterParticipants.add(formatterParticipant);
	}

	public void unregisterFormatterParticipant(IFormatterParticipant formatterParticipant) {
		formatterParticipants.remove(formatterParticipant);
	}

	public void registerSymbolsProviderParticipant(ISymbolsProviderParticipant symbolsProviderParticipant) {
		symbolsProviderParticipants.add(symbolsProviderParticipant);
	}

	public void unregisterSymbolsProviderParticipant(ISymbolsProviderParticipant symbolsProviderParticipant) {
		symbolsProviderParticipants.remove(symbolsProviderParticipant);
	}

	/**
	 * Register a new workspace service participant
	 *
	 * @param workspaceServiceParticipant the participant to register
	 * @since 0.14.2
	 */
	public void registerWorkspaceServiceParticipant(IWorkspaceServiceParticipant workspaceServiceParticipant) {
		workspaceServiceParticipants.add(workspaceServiceParticipant);
	}

	/**
	 * Unregister a new workspace service participant.
	 *
	 * @param workspaceServiceParticipant the participant to unregister
	 * @since 0.14.2
	 */
	public void unregisterWorkspaceServiceParticipant(IWorkspaceServiceParticipant workspaceServiceParticipant) {
		workspaceServiceParticipants.remove(workspaceServiceParticipant);
	}

	/**
	 * Register a new document lifecycle participant
	 *
	 * @param documentLifecycleParticipant the participant to register
	 * @since 0.18.0
	 */
	public void registerDocumentLifecycleParticipant(IDocumentLifecycleParticipant documentLifecycleParticipant) {
		documentLifecycleParticipants.add(documentLifecycleParticipant);
	}

	/**
	 * Unregister a new document lifecycle participant.
	 *
	 * @param documentLifecycleParticipant the participant to unregister
	 * @since 0.18.0
	 */
	public void unregisterDocumentLifecycleParticipant(IDocumentLifecycleParticipant documentLifecycleParticipant) {
		documentLifecycleParticipants.remove(documentLifecycleParticipant);
	}
	/**
	 * Register a new inline completion participant
	 *
	 * @param inlineCompletionParticipant the participant to register
	 */
	public void registerInlineCompletionParticipant(IInlineCompletionParticipant inlineCompletionParticipant) {
		inlineCompletionParticipants.add(inlineCompletionParticipant);
	}

	/**
	 * Unregister an inline completion participant.
	 *
	 * @param inlineCompletionParticipant the participant to unregister
	 */
	public void unregisterInlineCompletionParticipant(IInlineCompletionParticipant inlineCompletionParticipant) {
		inlineCompletionParticipants.remove(inlineCompletionParticipant);
	}


	/**
	 * Return the registered semantic tokens participants.
	 *
	 * @return the registered semantic tokens participants.
	 */
	public List<ISemanticTokensParticipant> getSemanticTokensParticipants() {
		initializeIfNeeded();
		return semanticTokensParticipants;
	}

	/**
	 * Register a new semantic tokens participant.
	 *
	 * @param semanticTokensParticipant the participant to register.
	 */
	public void registerSemanticTokensParticipant(ISemanticTokensParticipant semanticTokensParticipant) {
		semanticTokensParticipants.add(semanticTokensParticipant);
	}

	/**
	 * Unregister a semantic tokens participant.
	 *
	 * @param semanticTokensParticipant the participant to unregister.
	 */
	public void unregisterSemanticTokensParticipant(ISemanticTokensParticipant semanticTokensParticipant) {
		semanticTokensParticipants.remove(semanticTokensParticipant);
	}

	/**
	 * Return the registered inlay hint participants.
	 *
	 * @return the registered inlay hint participants.
	 */
	public List<IInlayHintParticipant> getInlayHintParticipants() {
		initializeIfNeeded();
		return inlayHintParticipants;
	}

	/**
	 * Register a new inlay hint participant.
	 *
	 * @param inlayHintParticipant the participant to register.
	 */
	public void registerInlayHintParticipant(IInlayHintParticipant inlayHintParticipant) {
		inlayHintParticipants.add(inlayHintParticipant);
	}

	/**
	 * Unregister an inlay hint participant.
	 *
	 * @param inlayHintParticipant the participant to unregister.
	 */
	public void unregisterInlayHintParticipant(IInlayHintParticipant inlayHintParticipant) {
		inlayHintParticipants.remove(inlayHintParticipant);
	}

	/**
	 * Returns the XML Document provider and null otherwise.
	 *
	 * @return the XML Document provider and null otherwise.
	 */
	public IXMLDocumentProvider getDocumentProvider() {
		return documentProvider;
	}

	/**
	 * Set the XML Document provider
	 *
	 * @param documentProvider XML Document provider
	 */
	public void setDocumentProvider(IXMLDocumentProvider documentProvider) {
		this.documentProvider = documentProvider;
	}

	public URIResolverExtensionManager getResolverExtensionManager() {
		return resolverExtensionManager;
	}

	/**
	 * Returns the notification service
	 *
	 * @return the notification service
	 */
	public IXMLNotificationService getNotificationService() {
		return notificationService;
	}

	/**
	 * Sets the notification service
	 *
	 * @param notificationService the new notification service
	 */
	public void setNotificationService(IXMLNotificationService notificationService) {
		this.notificationService = notificationService;
	}

	/**
	 * Returns the XML document validation service
	 *
	 * @return the validation service
	 */
	public IXMLValidationService getValidationService() {
		return validationService;
	}

	/**
	 * Sets the XML document validation service
	 *
	 * @param validationService
	 */
	public void setValidationService(IXMLValidationService validationService) {
		this.validationService = validationService;
	}

	/**
	 * Returns the LS command service
	 *
	 * @return the command service
	 */
	public IXMLCommandService getCommandService() {
		return commandService;
	}

	/**
	 * Sets the LS command service
	 *
	 * @param commandService
	 */
	public void setCommandService(IXMLCommandService commandService) {
		this.commandService = commandService;
	}

	public TelemetryManager getTelemetryManager() {
		return telemetryManager;
	}

	public void setTelemetryManager(TelemetryManager telemetryManager) {
		this.telemetryManager = telemetryManager;
	}
	
	public void setProgressSupport(ProgressSupport progressSupport) {
		this.progressSupport = progressSupport;
	}
	
	public ProgressSupport getProgressSupport() {
		return progressSupport;
	}

	public void setCodeLensRefresher(Consumer<Predicate<String>> refresher) {
		this.codeLensRefresher = refresher;
	}

	public void setDiagnosticsRefresher(Consumer<Predicate<DOMDocument>> refresher) {
		this.diagnosticsRefresher = refresher;
	}

	/**
	 * Triggers a diagnostics re-publish for all open documents accepted by
	 * {@code documentFilter}. Extensions that need to push updated diagnostics
	 * after an asynchronous event (e.g. workspace index scan completed) call this
	 * instead of hard-coding document iteration.
	 *
	 * <p>This is the async counterpart of
	 * {@link org.eclipse.lemminx.services.extensions.save.ISaveContext#refreshDiagnostics}.
	 *
	 * @param documentFilter predicate applied to each open {@link DOMDocument}.
	 */
	@Override
	public void refreshDiagnostics(Predicate<DOMDocument> documentFilter) {
		if (diagnosticsRefresher != null) {
			diagnosticsRefresher.accept(documentFilter);
		}
	}

	/**
	 * Requests a code-lens refresh for all open documents.
	 */
	public void refreshCodeLenses() {
		refreshCodeLenses(uri -> true);
	}

	/**
	 * Requests a code-lens refresh, but only if at least one open document has a
	 * URI accepted by {@code uriFilter}. Callers that know which document types
	 * their lenses affect should pass a precise filter to avoid unnecessary
	 * client notifications when no relevant documents are open.
	 */
	public void refreshCodeLenses(Predicate<String> uriFilter) {
		if (codeLensRefresher != null) {
			codeLensRefresher.accept(uriFilter);
		}
	}

}