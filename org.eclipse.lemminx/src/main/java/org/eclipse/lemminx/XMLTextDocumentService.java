/**
 *  Copyright (c) 2018, 2026 Angelo ZERR.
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
package org.eclipse.lemminx;

import static org.eclipse.lsp4j.jsonrpc.CompletableFutures.computeAsync;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.eclipse.lemminx.client.CodeLensKind;
import org.eclipse.lemminx.client.ExtendedClientCapabilities;
import org.eclipse.lemminx.client.LimitExceededWarner;
import org.eclipse.lemminx.client.LimitFeature;
import org.eclipse.lemminx.commons.config.ConfigurationField;
import org.eclipse.lemminx.settings.XMLGeneralClientSettings;
import org.eclipse.lemminx.commons.ModelTextDocument;
import org.eclipse.lemminx.commons.ModelValidatorDelayer;
import org.eclipse.lemminx.commons.TextDocument;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMParser;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lemminx.services.DocumentSymbolsResult;
import org.eclipse.lemminx.services.SymbolInformationResult;
import org.eclipse.lemminx.services.XMLLanguageService;
import org.eclipse.lemminx.services.data.DataEntryField;
import org.eclipse.lemminx.services.extensions.save.AbstractSaveContext;
import org.eclipse.lemminx.settings.CompositeSettings;
import org.eclipse.lemminx.settings.SharedSettings;
import org.eclipse.lemminx.settings.XMLCodeLensSettings;
import org.eclipse.lemminx.settings.XMLInlayHintSettings;
import org.eclipse.lemminx.settings.XMLSemanticTokensSettings;
import org.eclipse.lemminx.settings.XMLCompletionSettings;
import org.eclipse.lemminx.settings.XMLFoldingSettings;
import org.eclipse.lemminx.settings.XMLFormattingOptions;
import org.eclipse.lemminx.settings.XMLPreferences;
import org.eclipse.lemminx.settings.XMLSymbolSettings;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lsp4j.ClientCapabilities;
import org.eclipse.lsp4j.CodeAction;
import org.eclipse.lsp4j.CodeActionParams;
import org.eclipse.lsp4j.CodeLens;
import org.eclipse.lsp4j.CodeLensParams;
import org.eclipse.lsp4j.ColorInformation;
import org.eclipse.lsp4j.ColorPresentation;
import org.eclipse.lsp4j.ColorPresentationParams;
import org.eclipse.lsp4j.Command;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.CompletionList;
import org.eclipse.lsp4j.CompletionParams;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.DefinitionParams;
import org.eclipse.lsp4j.DidChangeTextDocumentParams;
import org.eclipse.lsp4j.DidCloseTextDocumentParams;
import org.eclipse.lsp4j.DidOpenTextDocumentParams;
import org.eclipse.lsp4j.DidSaveTextDocumentParams;
import org.eclipse.lsp4j.DocumentColorParams;
import org.eclipse.lsp4j.DocumentFormattingParams;
import org.eclipse.lsp4j.DocumentHighlight;
import org.eclipse.lsp4j.DocumentHighlightParams;
import org.eclipse.lsp4j.DocumentLink;
import org.eclipse.lsp4j.DocumentLinkParams;
import org.eclipse.lsp4j.DocumentRangeFormattingParams;
import org.eclipse.lsp4j.DocumentSymbol;
import org.eclipse.lsp4j.DocumentSymbolParams;
import org.eclipse.lsp4j.FoldingRange;
import org.eclipse.lsp4j.FoldingRangeRequestParams;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.HoverParams;
import org.eclipse.lsp4j.InlayHint;
import org.eclipse.lsp4j.InlayHintParams;
import org.eclipse.lsp4j.InlineCompletionContext;
import org.eclipse.lsp4j.InlineCompletionItem;
import org.eclipse.lsp4j.InlineCompletionList;
import org.eclipse.lsp4j.InlineCompletionParams;
import org.eclipse.lsp4j.LinkedEditingRangeParams;
import org.eclipse.lsp4j.LinkedEditingRanges;
import org.eclipse.lsp4j.Location;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.PrepareRenameDefaultBehavior;
import org.eclipse.lsp4j.PrepareRenameParams;
import org.eclipse.lsp4j.PrepareRenameResult;
import org.eclipse.lsp4j.PublishDiagnosticsParams;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.ReferenceParams;
import org.eclipse.lsp4j.RenameParams;
import org.eclipse.lsp4j.SelectionRange;
import org.eclipse.lsp4j.SelectionRangeParams;
import org.eclipse.lsp4j.SemanticTokens;
import org.eclipse.lsp4j.SemanticTokensParams;
import org.eclipse.lsp4j.SymbolInformation;
import org.eclipse.lsp4j.TextDocumentClientCapabilities;
import org.eclipse.lsp4j.TextDocumentContentChangeEvent;
import org.eclipse.lsp4j.TextDocumentIdentifier;
import org.eclipse.lsp4j.TextEdit;
import org.eclipse.lsp4j.TypeDefinitionParams;
import org.eclipse.lsp4j.TypeHierarchyItem;
import org.eclipse.lsp4j.TypeHierarchyPrepareParams;
import org.eclipse.lsp4j.TypeHierarchySubtypesParams;
import org.eclipse.lsp4j.TypeHierarchySupertypesParams;
import org.eclipse.lsp4j.WorkspaceEdit;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;
import org.eclipse.lsp4j.jsonrpc.messages.Either;
import org.eclipse.lsp4j.jsonrpc.messages.Either3;

/**
 * XML text document service.
 *
 */
public class XMLTextDocumentService extends AbstractTextDocumentService<DOMDocument> {

	private static final Logger LOGGER = Logger.getLogger(XMLTextDocumentService.class.getName());

	private final ModelValidatorDelayer<DOMDocument> xmlValidatorDelayer;

	private SharedSettings sharedSettings;
	private LimitExceededWarner limitExceededWarner;

	/**
	 * Enumeration for Validation triggered by.
	 *
	 */
	private static enum TriggeredBy {
		didOpen, //
		didChange, //
		Other;
	}

	/**
	 * Save context.
	 */
	public class SaveContext extends AbstractSaveContext {

		private final Collection<ModelTextDocument<DOMDocument, SharedSettings>> documentsToValidate;

		private boolean isRefreshCodeLenses;

		public boolean isRefreshCodeLenses() {
			return isRefreshCodeLenses;
		}

		public void setRefreshCodeLenses(boolean isRefreshCodeLenses) {
			this.isRefreshCodeLenses = isRefreshCodeLenses;
			return;
		}

		public SaveContext(Object settings) {
			super(settings);
			this.documentsToValidate = new ArrayList<>();
		}

		public SaveContext(String uri) {
			super(uri);
			this.documentsToValidate = new ArrayList<>();
		}

		@Override
		public void refreshDiagnostics(Predicate<DOMDocument> filter) {
			documents.all().stream().forEach(document -> {
				DOMDocument xmlDocument = document.getModel();
				if (xmlDocument != null && !documentsToValidate.contains(document)
						&& filter.test(xmlDocument)) {
					documentsToValidate.add(document);
				}
			});
		}

		@Override
		public DOMDocument getDocument(String uri) {
			return xmlLanguageServer.getDocument(uri);
		}

		public void triggerValidationIfNeeded() {
			triggerValidationFor(documentsToValidate);
		}
	}

	private boolean codeActionLiteralSupport;
	private boolean hierarchicalDocumentSymbolSupport;
	private boolean definitionLinkSupport;
	private boolean typeDefinitionLinkSupport;

	private boolean initialized;

	@Override
	protected List<ConfigurationField> getScopedFields() {
		return XMLGeneralClientSettings.SCOPED_FIELDS;
	}

	public XMLTextDocumentService(XMLLanguageServer xmlLanguageServer) {
		super(xmlLanguageServer, (document, cancelChecker) -> {
			return DOMParser.getInstance().parse(document,
					xmlLanguageServer.getXMLLanguageService().getResolverExtensionManager(), true, cancelChecker);
		});
		this.sharedSettings = new SharedSettings();
		this.limitExceededWarner = null;
		this.xmlValidatorDelayer = new ModelValidatorDelayer<DOMDocument>((document) -> {
			DOMDocument xmlDocument = document.getModel();
			validate(xmlDocument, Collections.emptyMap())
					.thenRun(() -> {
						getXMLLanguageService().getDocumentLifecycleParticipants().forEach(participant -> {
							try {
								participant.didChange(xmlDocument);
							} catch (Exception e) {
								LOGGER.log(Level.SEVERE, "Error while processing didChange for the participant '"
										+ participant.getClass().getName() + "'.", e);
							}
						});
					});
		});
	}

	@Override
	public boolean canHandle(String uri) {
		return true;
	}

	public void updateClientCapabilities(ClientCapabilities capabilities,
			ExtendedClientCapabilities extendedClientCapabilities) {
		if (capabilities != null) {
			TextDocumentClientCapabilities textDocumentClientCapabilities = capabilities.getTextDocument();
			if (textDocumentClientCapabilities != null) {
				sharedSettings.getCompletionSettings().setCapabilities(textDocumentClientCapabilities.getCompletion());
				sharedSettings.getCodeActionSettings().setCapabilities(textDocumentClientCapabilities.getCodeAction());
				sharedSettings.getFoldingSettings().setCapabilities(textDocumentClientCapabilities.getFoldingRange());
				sharedSettings.getHoverSettings().setCapabilities(textDocumentClientCapabilities.getHover());
				sharedSettings.getValidationSettings()
						.setCapabilities(textDocumentClientCapabilities.getPublishDiagnostics());
				codeActionLiteralSupport = textDocumentClientCapabilities.getCodeAction() != null
						&& textDocumentClientCapabilities.getCodeAction().getCodeActionLiteralSupport() != null;
				hierarchicalDocumentSymbolSupport = textDocumentClientCapabilities.getDocumentSymbol() != null
						&& textDocumentClientCapabilities.getDocumentSymbol()
								.getHierarchicalDocumentSymbolSupport() != null
						&& textDocumentClientCapabilities.getDocumentSymbol().getHierarchicalDocumentSymbolSupport();
				definitionLinkSupport = textDocumentClientCapabilities.getDefinition() != null
						&& textDocumentClientCapabilities.getDefinition().getLinkSupport() != null
						&& textDocumentClientCapabilities.getDefinition().getLinkSupport();
				typeDefinitionLinkSupport = textDocumentClientCapabilities.getTypeDefinition() != null
						&& textDocumentClientCapabilities.getTypeDefinition().getLinkSupport() != null
						&& textDocumentClientCapabilities.getTypeDefinition().getLinkSupport();
			}
			// Workspace settings
			if (capabilities.getWorkspace() != null) {
				sharedSettings.getWorkspaceSettings().setCapabilities(capabilities.getWorkspace());
				setClientConfigurationSupport(capabilities.getWorkspace().getConfiguration());
				sharedSettings.getCodeLensSettings()
						.setRefreshSupport(capabilities.getWorkspace().getCodeLens() != null
								&& capabilities.getWorkspace().getCodeLens().getRefreshSupport() != null
								&& capabilities.getWorkspace().getCodeLens().getRefreshSupport());
				sharedSettings.getSemanticTokensSettings()
						.setRefreshSupport(capabilities.getWorkspace().getSemanticTokens() != null
								&& capabilities.getWorkspace().getSemanticTokens().getRefreshSupport() != null
								&& capabilities.getWorkspace().getSemanticTokens().getRefreshSupport());
				sharedSettings.getInlayHintSettings()
						.setRefreshSupport(capabilities.getWorkspace().getInlayHint() != null
								&& capabilities.getWorkspace().getInlayHint().getRefreshSupport() != null
								&& capabilities.getWorkspace().getInlayHint().getRefreshSupport());
			}
		}
		if (extendedClientCapabilities != null) {
			// Extended client capabilities
			sharedSettings.getCodeLensSettings().setCodeLens(extendedClientCapabilities.getCodeLens());
			sharedSettings
					.setActionableNotificationSupport(extendedClientCapabilities.isActionableNotificationSupport());
			sharedSettings.setOpenSettingsCommandSupport(extendedClientCapabilities.isOpenSettingsCommandSupport());
			sharedSettings.setBindingWizardSupport(extendedClientCapabilities.isBindingWizardSupport());
			sharedSettings.setTriggerSuggestCommandSupport(
					extendedClientCapabilities.isTriggerSuggestCommandSupport());
		}

	}

	@Override
	public CompletableFuture<Either<List<CompletionItem>, CompletionList>> completion(CompletionParams params) {
		return computeDOMAsyncCompose(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getOrPullScopedSettings(params.getTextDocument().getUri())
					.thenApply(scopedSettings -> {
						CompletionList list = getXMLLanguageService().doComplete(xmlDocument, params.getPosition(),
								scopedSettings, cancelChecker);
						return Either.forRight(list);
					});
		});
	}

	@Override
	public CompletableFuture<CompletionItem> resolveCompletionItem(CompletionItem unresolved) {
		return computeDOMAsyncCompose(unresolved, unresolved.getData(), (xmlDocument, cancelChecker) -> {
			return getOrPullScopedSettings(xmlDocument.getDocumentURI())
					.thenApply(scopedSettings -> {
						cancelChecker.checkCanceled();
						return getXMLLanguageService().resolveCompletionItem(unresolved, xmlDocument,
								scopedSettings, cancelChecker);
					});
		});
	}

	@Override
	public CompletableFuture<Either<List<InlineCompletionItem>, InlineCompletionList>> inlineCompletion(InlineCompletionParams params) {
		return computeDOMAsyncCompose(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getOrPullScopedSettings(params.getTextDocument().getUri())
					.thenApply(scopedSettings -> {
						InlineCompletionContext context = params.getContext();
						InlineCompletionList list = getXMLLanguageService().doInlineCompletion(xmlDocument,
								params.getPosition(), context, scopedSettings, cancelChecker);
						return Either.forRight(list);
					});
		});
	}

	@Override
	public CompletableFuture<Hover> hover(HoverParams params) {
		return computeDOMAsyncCompose(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getOrPullScopedSettings(params.getTextDocument().getUri())
					.thenApply(scopedSettings -> {
						return getXMLLanguageService().doHover(xmlDocument, params.getPosition(), scopedSettings,
								cancelChecker);
					});
		});
	}

	@Override
	public CompletableFuture<List<? extends DocumentHighlight>> documentHighlight(DocumentHighlightParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().findDocumentHighlights(xmlDocument, params.getPosition(), cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<Either<SymbolInformation, DocumentSymbol>>> documentSymbol(
			DocumentSymbolParams params) {

		TextDocument document = getDocument(params.getTextDocument().getUri());
		if (document == null) {
			return CompletableFuture.completedFuture(null);
		}
		XMLSymbolSettings symbolSettings = sharedSettings.getSymbolSettings();

		if (!symbolSettings.isEnabled() || symbolSettings.isExcluded(document.getUri())) {
			return CompletableFuture.completedFuture(Collections.emptyList());
		}

		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			boolean resultLimitExceeded = false;
			List<Either<SymbolInformation, DocumentSymbol>> symbols = null;

			if (hierarchicalDocumentSymbolSupport) {
				DocumentSymbolsResult result = getXMLLanguageService().findDocumentSymbols(xmlDocument, symbolSettings,
						cancelChecker);
				resultLimitExceeded = result.isResultLimitExceeded();
				symbols = result //
						.stream() //
						.map(s -> {
							Either<SymbolInformation, DocumentSymbol> e = Either.forRight(s);
							return e;
						}) //
						.collect(Collectors.toList());
			} else {
				SymbolInformationResult result = getXMLLanguageService().findSymbolInformations(xmlDocument,
						symbolSettings, cancelChecker);
				resultLimitExceeded = result.isResultLimitExceeded();
				symbols = result.stream() //
						.map(s -> {
							Either<SymbolInformation, DocumentSymbol> e = Either.forLeft(s);
							return e;
						}) //
						.collect(Collectors.toList());
			}
			if (resultLimitExceeded) {
				// send warning
				getLimitExceededWarner().onResultLimitExceeded(xmlDocument.getTextDocument().getUri(),
						LimitFeature.SYMBOLS);
			}
			return symbols;
		});
	}

	@Override
	public CompletableFuture<List<? extends TextEdit>> formatting(DocumentFormattingParams params) {
		return computeDOMAsyncCompose(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getOrPullScopedSettings(params.getTextDocument().getUri())
					.thenApply(scopedSettings -> {
						CompositeSettings settings = new CompositeSettings(scopedSettings, params.getOptions());
						return getXMLLanguageService().format(xmlDocument, null, settings);
					});
		});
	}

	@Override
	public CompletableFuture<List<? extends TextEdit>> rangeFormatting(DocumentRangeFormattingParams params) {
		return computeDOMAsyncCompose(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getOrPullScopedSettings(params.getTextDocument().getUri())
					.thenApply(scopedSettings -> {
						CompositeSettings settings = new CompositeSettings(scopedSettings, params.getOptions());
						return getXMLLanguageService().format(xmlDocument, params.getRange(), settings);
					});
		});
	}

	@Override
	public CompletableFuture<Either3<Range, PrepareRenameResult, PrepareRenameDefaultBehavior>> prepareRename(
			PrepareRenameParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			Either<Range, PrepareRenameResult> either = getXMLLanguageService().prepareRename(xmlDocument,
					params.getPosition(), cancelChecker);
			if (either != null) {
				if (either.isLeft()) {
					return Either3.forFirst((Range) either.get());
				} else {
					return Either3.forSecond((PrepareRenameResult) either.get());
				}
			} else {
				return Either3.forThird(new PrepareRenameDefaultBehavior());
			}
		});
	}

	@Override
	public CompletableFuture<WorkspaceEdit> rename(RenameParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().doRename(xmlDocument, params.getPosition(), params.getNewName(),
					cancelChecker);
		});
	}

	@Override
	public void didOpen(DidOpenTextDocumentParams params) {
		ModelTextDocument<DOMDocument, SharedSettings> document = documents.onDidOpenTextDocument(params);
		// Invalidate cache since document is now open
		xmlLanguageServer.invalidateCachedDocument(params.getTextDocument().getUri());
		triggerValidationFor(document, TriggeredBy.didOpen);
	}

	/**
	 * This method is triggered when the user types on an XML document.
	 */
	@Override
	public void didChange(DidChangeTextDocumentParams params) {
		ModelTextDocument<DOMDocument, SharedSettings> document = documents.onDidChangeTextDocument(params);
		// Invalidate cache since document content changed
		xmlLanguageServer.invalidateCachedDocument(params.getTextDocument().getUri());
		triggerValidationFor(document, TriggeredBy.didChange, params.getContentChanges());
	}

	@Override
	public void didClose(DidCloseTextDocumentParams params) {
		TextDocumentIdentifier identifier = params.getTextDocument();
		String uri = identifier.getUri();
		DOMDocument xmlDocument = documents.getExistingModel(uri);
		// Remove the validation from the delayer
		xmlValidatorDelayer.cleanPendingValidation(uri);
		// Publish empty errors from the document
		xmlLanguageServer.getLanguageClient()
				.publishDiagnostics(new PublishDiagnosticsParams(uri, Collections.emptyList()));
		getLimitExceededWarner().evictValue(uri);
		// Manage didClose document lifecycle participants
		if (xmlDocument != null) {
			getXMLLanguageService().getDocumentLifecycleParticipants().forEach(participant -> {
				try {
					participant.didClose(xmlDocument);
				} catch (Exception e) {
					LOGGER.log(Level.SEVERE, "Error while processing didClose for the participant '"
							+ participant.getClass().getName() + "'.", e);
				}
			});
		}
		// Remove the document from the cache and dispose it
		documents.onDidCloseTextDocument(params);
		// Invalidate cache when document is closed (it may be re-opened or modified externally)
		xmlLanguageServer.invalidateCachedDocument(uri);
	}

	@Override
	public CompletableFuture<List<FoldingRange>> foldingRange(FoldingRangeRequestParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().getFoldingRanges(xmlDocument, sharedSettings.getFoldingSettings(),
					cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<DocumentLink>> documentLink(DocumentLinkParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().findDocumentLinks(xmlDocument);
		});
	}

	@Override
	public CompletableFuture<Either<List<? extends Location>, List<? extends LocationLink>>> definition(
			DefinitionParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			if (definitionLinkSupport) {
				return Either.forRight(
						getXMLLanguageService().findDefinition(xmlDocument, params.getPosition(), cancelChecker));
			}
			List<? extends Location> locations = getXMLLanguageService()
					.findDefinition(xmlDocument, params.getPosition(), cancelChecker) //
					.stream() //
					.map(locationLink -> XMLPositionUtility.toLocation(locationLink)) //
					.collect(Collectors.toList());
			return Either.forLeft(locations);
		});
	}

	@Override
	public CompletableFuture<Either<List<? extends Location>, List<? extends LocationLink>>> typeDefinition(
			TypeDefinitionParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			if (typeDefinitionLinkSupport) {
				return Either.forRight(
						getXMLLanguageService().findTypeDefinition(xmlDocument, params.getPosition(), cancelChecker));
			}
			List<? extends Location> locations = getXMLLanguageService()
					.findTypeDefinition(xmlDocument, params.getPosition(), cancelChecker) //
					.stream() //
					.map(locationLink -> XMLPositionUtility.toLocation(locationLink)) //
					.collect(Collectors.toList());
			return Either.forLeft(locations);
		});
	}

	@Override
	public CompletableFuture<List<? extends Location>> references(ReferenceParams params) {
		String uri = params.getTextDocument().getUri();
		if (!documentIsOpen(uri)) {
			// Document not managed (e.g. right-click from Explorer) — use the async
			// URI-only path so participants can wait for their own readiness (e.g. scan).
			return getXMLLanguageService().findReferencesByUri(uri, params.getPosition(), params.getContext(),
					() -> {});
		}
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().findReferences(xmlDocument, params.getPosition(), params.getContext(),
					cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<? extends CodeLens>> codeLens(CodeLensParams params) {
		if (!sharedSettings.getCodeLensSettings().isEnabled()) {
			return CompletableFuture.completedFuture(Collections.emptyList());
		}
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().getCodeLens(xmlDocument, sharedSettings.getCodeLensSettings(),
					cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<TypeHierarchyItem>> prepareTypeHierarchy(TypeHierarchyPrepareParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().prepareTypeHierarchy(xmlDocument, params.getPosition(), cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<TypeHierarchyItem>> typeHierarchySupertypes(TypeHierarchySupertypesParams params) {
		return computeAsync(cancelChecker -> {
			return getXMLLanguageService().findSupertypes(params.getItem(), cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<TypeHierarchyItem>> typeHierarchySubtypes(TypeHierarchySubtypesParams params) {
		return computeAsync(cancelChecker -> {
			return getXMLLanguageService().findSubtypes(params.getItem(), cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<InlayHint>> inlayHint(InlayHintParams params) {
		if (!sharedSettings.getInlayHintSettings().isEnabled()) {
			return CompletableFuture.completedFuture(Collections.emptyList());
		}
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().getInlayHint(xmlDocument, sharedSettings.getInlayHintSettings(),
					params.getRange(), cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<Either<Command, CodeAction>>> codeAction(CodeActionParams params) {
		return computeDOMAsyncCompose(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			String uri = params.getTextDocument().getUri();
			return getOrPullScopedSettings(uri)
					.thenApply(scopedSettings -> {
						return (List<Either<Command, CodeAction>>) getXMLLanguageService()
								.doCodeActions(params.getContext(), params.getRange(), xmlDocument, scopedSettings,
										cancelChecker) //
								.stream() //
								.map(ca -> {
									if (codeActionLiteralSupport) {
										Either<Command, CodeAction> e = Either.forRight(ca);
										return e;
									} else {
										List<Object> arguments = Arrays.asList(uri,
												xmlDocument.getTextDocument().getVersion(),
												ca.getEdit().getDocumentChanges().get(0).getLeft().getEdits());
										Command command = new Command(ca.getTitle(), "_xml.applyCodeAction",
												arguments);
										Either<Command, CodeAction> e = Either.forLeft(command);
										return e;
									}
								}) //
								.collect(Collectors.toList());
					});
		});
	}

	@Override
	public CompletableFuture<CodeAction> resolveCodeAction(CodeAction unresolved) {
		return computeDOMAsyncCompose(unresolved, unresolved.getData(), (xmlDocument, cancelChecker) -> {
			return getOrPullScopedSettings(xmlDocument.getDocumentURI())
					.thenApply(scopedSettings -> {
						cancelChecker.checkCanceled();
						return getXMLLanguageService().resolveCodeAction(unresolved, xmlDocument, scopedSettings,
								cancelChecker);
					});
		});
	}

	@Override
	public CompletableFuture<List<SelectionRange>> selectionRange(SelectionRangeParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().getSelectionRanges(xmlDocument, params.getPositions(), cancelChecker);
		});
	}

	public CompletableFuture<LinkedEditingRanges> linkedEditingRange(LinkedEditingRangeParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().findLinkedEditingRanges(xmlDocument, params.getPosition(), cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<ColorInformation>> documentColor(DocumentColorParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().findDocumentColors(xmlDocument, cancelChecker);
		});
	}

	@Override
	public CompletableFuture<SemanticTokens> semanticTokensFull(SemanticTokensParams params) {
		if (!sharedSettings.getSemanticTokensSettings().isEnabled()) {
			return CompletableFuture.completedFuture(new SemanticTokens(Collections.emptyList()));
		}
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().findSemanticTokens(xmlDocument, cancelChecker);
		});
	}

	@Override
	public CompletableFuture<List<ColorPresentation>> colorPresentation(ColorPresentationParams params) {
		return computeDOMAsync(params.getTextDocument(), (xmlDocument, cancelChecker) -> {
			return getXMLLanguageService().getColorPresentations(xmlDocument, params, cancelChecker);
		});
	}

	@Override
	public void didSave(DidSaveTextDocumentParams params) {
		computeAsync((monitor) -> {
			// A document was saved, collect documents to revalidate
			SaveContext context = new SaveContext(params.getTextDocument().getUri());
			doSave(context);

			// Manage didSave document lifecycle participants
			final DOMDocument xmlDocument = documents.getModel(params.getTextDocument().getUri());
			if (xmlDocument != null) {
				getXMLLanguageService().getDocumentLifecycleParticipants().forEach(participant -> {
					try {
						participant.didSave(xmlDocument);
					} catch (Exception e) {
						LOGGER.log(Level.SEVERE, "Error while processing didSave for the participant '"
								+ participant.getClass().getName() + "'.", e);
					}
				});
			}
			return null;
		});
	}

	/**
	 * Update settings of the language service.
	 *
	 * @param settings
	 */
	public void updateSettings(Object settings) {
		SaveContext context = new SaveContext(settings);
		doSave(context);
	}

	void doSave(String uri) {
		SaveContext context = new SaveContext(uri);
		doSave(context);
	}

	/**
	 * Save settings or XML file.
	 *
	 * @param context
	 */
	void doSave(SaveContext context) {
		getXMLLanguageService().doSave(context);
		context.triggerValidationIfNeeded();
		if (context.isRefreshCodeLenses()) {
			xmlLanguageServer.getLanguageClient().refreshCodeLenses();
		}
	}

	/**
	 * Re-validates all open documents accepted by {@code documentFilter}, pushing
	 * updated diagnostics via {@code textDocument/publishDiagnostics}.
	 *
	 * <p>Called by {@link XMLExtensionsRegistry#refreshDiagnostics} when an async
	 * event (e.g. workspace index scan completed) invalidates diagnostic results for
	 * a subset of open documents. Uses the same batched validation path as
	 * {@link org.eclipse.lemminx.services.extensions.save.ISaveContext#refreshDiagnostics} + {@code triggerValidationIfNeeded}.
	 */
	void refreshDiagnostics(Predicate<DOMDocument> documentFilter) {
		List<ModelTextDocument<DOMDocument, SharedSettings>> toValidate = new ArrayList<>();
		documents.all().stream().forEach(document -> {
			DOMDocument xmlDocument = document.getModel();
			if (xmlDocument != null && documentFilter.test(xmlDocument)) {
				toValidate.add(document);
			}
		});
		triggerValidationFor(toValidate);
	}

	private void triggerValidationFor(Collection<ModelTextDocument<DOMDocument, SharedSettings>> documents) {
		if (!documents.isEmpty()) {
			xmlLanguageServer.schedule(() -> {
				documents.forEach(document -> {
					try {
						validate(document.getModel(), Collections.emptyMap());
					} catch (CancellationException e) {
						// Ignore the error and continue to validate other documents
					}
				});
			}, 500, TimeUnit.MILLISECONDS);
		}
	}

	private void triggerValidationFor(TextDocument document, TriggeredBy triggeredBy) {
		triggerValidationFor(document, triggeredBy, null);
	}

	private void triggerValidationFor(TextDocument document, TriggeredBy triggeredBy,
			List<TextDocumentContentChangeEvent> changeEvents) {
		// Validate the DOM document
		// When validation is triggered by a didChange, we process the validation with
		// delay to avoid
		// reporting to many 'textDocument/publishDiagnostics' notifications on client
		// side.
		validate(document, triggeredBy == TriggeredBy.didChange);

	}

	/**
	 * Validate and publish diagnostics for the given DOM document.
	 *
	 * @param xmlDocument the DOM document.
	 *
	 * @throws CancellationException when the DOM document content changed and
	 *                               diagnostics must be stopped.
	 */
	@SuppressWarnings("unchecked")
	void validate(TextDocument document, boolean withDelay) throws CancellationException {
		if (withDelay) {
			xmlValidatorDelayer.validateWithDelay((ModelTextDocument<DOMDocument, SharedSettings>) document);
		} else {
			CompletableFuture.runAsync(() -> {
				DOMDocument xmlDocument = ((ModelTextDocument<DOMDocument, SharedSettings>) document).getModel();
				validate(xmlDocument, Collections.emptyMap())
						.thenRun(() -> {
							getXMLLanguageService().getDocumentLifecycleParticipants().forEach(participant -> {
								try {
									participant.didOpen(xmlDocument);
								} catch (Exception e) {
									LOGGER.log(Level.SEVERE, "Error while processing didOpen for the participant '"
											+ participant.getClass().getName() + "'.", e);
								}
							});
						});
			});
		}
	}

	/**
	 * Validate and publish diagnostics for the given DOM document.
	 *
	 * @param xmlDocument    the DOM document.
	 * @param validationArgs the validation arguments.
	 */
	CompletableFuture<Void> validate(DOMDocument xmlDocument, Map<String, Object> validationArgs) {
		CancelChecker cancelChecker = xmlDocument.getCancelChecker();
		cancelChecker.checkCanceled();
		return getOrPullScopedSettings(xmlDocument.getDocumentURI())
				.thenAccept(scopedSettings -> {
					try {
						cancelChecker.checkCanceled();
						getXMLLanguageService().publishDiagnostics(xmlDocument,
								params -> xmlLanguageServer.getLanguageClient().publishDiagnostics(params),
								(doc) -> triggerValidationFor(doc, TriggeredBy.Other),
								scopedSettings.getValidationSettings(),
								validationArgs, cancelChecker);
					} catch (CancellationException e) {
						// Document was modified while waiting for settings; skip validation
					}
				});
	}

	private XMLLanguageService getXMLLanguageService() {
		return xmlLanguageServer.getXMLLanguageService();
	}

	public void updateCompletionSettings(XMLCompletionSettings newCompletion) {
		sharedSettings.getCompletionSettings().merge(newCompletion);
	}

	public void updateSymbolSettings(XMLSymbolSettings newSettings) {
		sharedSettings.getSymbolSettings().merge(newSettings);
	}

	public void updateCodeLensSettings(XMLCodeLensSettings newSettings) {
		boolean oldEnabled = sharedSettings.getCodeLensSettings().isEnabled();
		sharedSettings.getCodeLensSettings().merge(newSettings);
		// Refresh code lenses when enabled state changes and client supports it
		// (skip during initialization: LSP forbids server-to-client requests before InitializeResult)
		if (initialized && oldEnabled != sharedSettings.getCodeLensSettings().isEnabled()
				&& sharedSettings.getCodeLensSettings().isRefreshSupport()) {
			xmlLanguageServer.getLanguageClient().refreshCodeLenses();
		}
	}

	public void updateInlayHintSettings(XMLInlayHintSettings newSettings) {
		XMLInlayHintSettings current = sharedSettings.getInlayHintSettings();
		boolean changed = current.isEnabled() != newSettings.isEnabled()
				|| current.isShowElementType() != newSettings.isShowElementType()
				|| current.isShowAttributeType() != newSettings.isShowAttributeType()
				|| current.isShowDefaultValue() != newSettings.isShowDefaultValue();
		current.merge(newSettings);
		if (initialized && changed && current.isRefreshSupport()) {
			xmlLanguageServer.getLanguageClient().refreshInlayHints();
		}
	}

	public XMLInlayHintSettings getSharedInlayHintSettings() {
		return sharedSettings.getInlayHintSettings();
	}

	public void updateSemanticTokensSettings(XMLSemanticTokensSettings newSettings) {
		boolean oldEnabled = sharedSettings.getSemanticTokensSettings().isEnabled();
		sharedSettings.getSemanticTokensSettings().merge(newSettings);
		// Refresh semantic tokens when enabled state changes and client supports it
		// (skip during initialization: LSP forbids server-to-client requests before InitializeResult)
		if (initialized && oldEnabled != sharedSettings.getSemanticTokensSettings().isEnabled()
				&& sharedSettings.getSemanticTokensSettings().isRefreshSupport()) {
			xmlLanguageServer.getLanguageClient().refreshSemanticTokens();
		}
	}

	public void updatePreferences(XMLPreferences newPreferences) {
		sharedSettings.getPreferences().merge(newPreferences);
	}

	public XMLSymbolSettings getSharedSymbolSettings() {
		return sharedSettings.getSymbolSettings();
	}

	public XMLCodeLensSettings getSharedCodeLensSettings() {
		return sharedSettings.getCodeLensSettings();
	}

	public XMLSemanticTokensSettings getSharedSemanticTokensSettings() {
		return sharedSettings.getSemanticTokensSettings();
	}

	public void setInitialized() {
		this.initialized = true;
	}

	public boolean isIncrementalSupport() {
		return documents.isIncremental();
	}

	public XMLFoldingSettings getSharedFoldingSettings() {
		return sharedSettings.getFoldingSettings();
	}

	public XMLFormattingOptions getSharedFormattingSettings() {
		return sharedSettings.getFormattingSettings();
	}

	public XMLValidationRootSettings getValidationSettings() {
		return sharedSettings.getValidationSettings();
	}

	public XMLPreferences getPreferences() {
		return sharedSettings.getPreferences();
	}

	@Override
	public SharedSettings getSharedSettings() {
		return this.sharedSettings;
	}

	/**
	 * Returns the text document from the given uri.
	 *
	 * @param uri the uri
	 * @return the text document from the given uri.
	 */
	public ModelTextDocument<DOMDocument, SharedSettings> getDocument(String uri) {
		return documents.get(uri);
	}

	public Collection<ModelTextDocument<DOMDocument, SharedSettings>> allDocuments() {
		return documents.all();
	}

	public boolean documentIsOpen(String uri) {
		ModelTextDocument<DOMDocument, SharedSettings> document = getDocument(uri);
		return document != null;
	}

	private <R> CompletableFuture<R> computeDOMAsync(R unresolved, Object data,
			BiFunction<DOMDocument, CancelChecker, R> code) {
		String uri = DataEntryField.getUri(data);
		if (uri == null) {
			return CompletableFuture.completedFuture(unresolved);
		}
		TextDocumentIdentifier identifier = new TextDocumentIdentifier(uri);
		return computeDOMAsync(identifier, code);
	}

	private <R> CompletableFuture<R> computeDOMAsyncCompose(R unresolved, Object data,
			BiFunction<DOMDocument, CancelChecker, CompletableFuture<R>> code) {
		String uri = DataEntryField.getUri(data);
		if (uri == null) {
			return CompletableFuture.completedFuture(unresolved);
		}
		TextDocumentIdentifier identifier = new TextDocumentIdentifier(uri);
		return computeDOMAsyncCompose(identifier, code);
	}

	/**
	 * Compute the DOM Document for a given uri in a future and then apply the given
	 * function.
	 *
	 * @param <R>
	 * @param documentIdentifier the document indetifier.
	 * @param code               a bi function that accepts a {@link CancelChecker}
	 *                           and parsed {@link DOMDocument} and returns the to
	 *                           be computed value
	 * @return the DOM Document for a given uri in a future and then apply the given
	 *         function.
	 */
	public <R> CompletableFuture<R> computeDOMAsync(TextDocumentIdentifier documentIdentifier,
			BiFunction<DOMDocument, CancelChecker, R> code) {
		return documents.computeModelAsync(documentIdentifier, code);
	}

	public <R> CompletableFuture<R> computeDOMAsyncCompose(TextDocumentIdentifier documentIdentifier,
			BiFunction<DOMDocument, CancelChecker, CompletableFuture<R>> code) {
		return documents.computeModelAsyncCompose(documentIdentifier, code);
	}

	public LimitExceededWarner getLimitExceededWarner() {
		if (this.limitExceededWarner == null) {
			this.limitExceededWarner = new LimitExceededWarner(this.xmlLanguageServer);
		}
		return this.limitExceededWarner;
	}
}
