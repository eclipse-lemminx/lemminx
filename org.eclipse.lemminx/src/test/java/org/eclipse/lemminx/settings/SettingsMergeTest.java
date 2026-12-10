/*******************************************************************************
* Copyright (c) 2021 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.eclipse.lemminx.client.CodeLensKindCapabilities;
import org.eclipse.lemminx.client.ExtendedCodeLensCapabilities;
import org.eclipse.lemminx.commons.config.ConfigurationField;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLValidationRootSettings;
import org.eclipse.lsp4j.CodeActionCapabilities;
import org.eclipse.lsp4j.CodeActionResolveSupportCapabilities;
import org.eclipse.lsp4j.CompletionCapabilities;
import org.eclipse.lsp4j.CompletionItemCapabilities;
import org.eclipse.lsp4j.FoldingRangeCapabilities;
import org.eclipse.lsp4j.HoverCapabilities;
import org.eclipse.lsp4j.PublishDiagnosticsCapabilities;
import org.eclipse.lsp4j.ResourceOperationKind;
import org.eclipse.lsp4j.WorkspaceClientCapabilities;
import org.eclipse.lsp4j.WorkspaceEditCapabilities;
import org.junit.jupiter.api.Test;

public class SettingsMergeTest {

	@Test
	public void testValidationSettingsMerge() throws IllegalArgumentException, IllegalAccessException {
		XMLValidationRootSettings settings = new XMLValidationRootSettings();
		settings.setEnabled(false);
		settings.setDisallowDocTypeDecl(true);
		settings.setNoGrammar("ignore");
		settings.setResolveExternalEntities(true);
		settings.setCapabilities(new PublishDiagnosticsCapabilities());
		settings.setNamespaces(null);
		settings.setSchema(null);
		settings.setXInclude(null);
		XMLValidationRootSettings mergeTargetSettings = new XMLValidationRootSettings();
		mergeTargetSettings.merge(settings);
		assertEquals(settings, mergeTargetSettings);
	}

	@Test
	public void testCopyConstructorCopiesWorkspaceSettings() {
		SharedSettings original = new SharedSettings();
		WorkspaceClientCapabilities workspace = new WorkspaceClientCapabilities();
		WorkspaceEditCapabilities workspaceEdit = new WorkspaceEditCapabilities();
		workspaceEdit.setResourceOperations(Arrays.asList(ResourceOperationKind.Create));
		workspace.setWorkspaceEdit(workspaceEdit);
		original.getWorkspaceSettings().setCapabilities(workspace);

		SharedSettings copy = new SharedSettings(original);
		assertTrue(copy.getWorkspaceSettings().isResourceOperationSupported(ResourceOperationKind.Create));
	}

	@Test
	public void testCopyConstructorWithoutWorkspaceSettings() {
		SharedSettings original = new SharedSettings();

		SharedSettings copy = new SharedSettings(original);
		assertFalse(copy.getWorkspaceSettings().isResourceOperationSupported(ResourceOperationKind.Create));
	}

	@Test
	public void testHaveSameValuesSplitAttributes() {
		List<ConfigurationField> fields = ConfigurationField
				.computeConfigurationFields(XMLGeneralClientSettings.class, "xml.");

		SharedSettings a = new SharedSettings();
		a.getFormattingSettings().setSplitAttributes(
				XMLFormattingOptions.SplitAttributes.preserveAligned);

		SharedSettings b = new SharedSettings(a);

		assertTrue(ConfigurationField.haveSameValues(a, b, fields));
	}

	// --- Regression tests: a settings capability registered from the client's
	// `initialize` request must survive both (1) the SharedSettings copy
	// constructor (used to build per-document scoped settings) and (2) a
	// configuration-only merge (used when the client sends
	// `workspace/didChangeConfiguration`, which never carries capabilities). ---

	@Test
	public void testCopyConstructorCopiesCompletionCapabilities() {
		SharedSettings original = new SharedSettings();
		CompletionCapabilities completion = new CompletionCapabilities(new CompletionItemCapabilities(true));
		original.getCompletionSettings().setCapabilities(completion);

		SharedSettings copy = new SharedSettings(original);
		assertTrue(copy.getCompletionSettings().isCompletionSnippetsSupported());
	}

	@Test
	public void testConfigMergeDoesNotEraseCompletionCapabilities() {
		XMLCompletionSettings settings = new XMLCompletionSettings();
		settings.setCapabilities(new CompletionCapabilities(new CompletionItemCapabilities(true)));

		// Simulates a workspace/didChangeConfiguration merge: the incoming settings
		// are deserialized from JSON and never carry client capabilities.
		settings.merge(new XMLCompletionSettings());

		assertTrue(settings.isCompletionSnippetsSupported());
	}

	@Test
	public void testCopyConstructorCopiesFoldingCapabilities() {
		SharedSettings original = new SharedSettings();
		FoldingRangeCapabilities folding = new FoldingRangeCapabilities();
		folding.setRangeLimit(100);
		original.getFoldingSettings().setCapabilities(folding);

		SharedSettings copy = new SharedSettings(original);
		assertEquals(Integer.valueOf(100), copy.getFoldingSettings().getRangeLimit());
	}

	@Test
	public void testConfigMergeDoesNotEraseFoldingCapabilities() {
		XMLFoldingSettings settings = new XMLFoldingSettings();
		FoldingRangeCapabilities folding = new FoldingRangeCapabilities();
		folding.setRangeLimit(100);
		settings.setCapabilities(folding);

		settings.merge(new XMLFoldingSettings());

		assertEquals(Integer.valueOf(100), settings.getRangeLimit());
	}

	@Test
	public void testConfigMergeDoesNotEraseValidationCapabilities() {
		XMLValidationRootSettings settings = new XMLValidationRootSettings();
		PublishDiagnosticsCapabilities publishDiagnostics = new PublishDiagnosticsCapabilities();
		publishDiagnostics.setRelatedInformation(true);
		settings.setCapabilities(publishDiagnostics);

		settings.merge(new XMLValidationRootSettings());

		assertTrue(settings.isRelatedInformation());
	}

	@Test
	public void testCopyConstructorCopiesHoverCapabilities() {
		SharedSettings original = new SharedSettings();
		original.getHoverSettings().setCapabilities(new HoverCapabilities(Arrays.asList("markdown"), true));

		SharedSettings copy = new SharedSettings(original);
		assertTrue(copy.getHoverSettings().canSupportMarkupKind("markdown"));
	}

	@Test
	public void testConfigMergeDoesNotEraseHoverCapabilities() {
		XMLHoverSettings settings = new XMLHoverSettings();
		settings.setCapabilities(new HoverCapabilities(Arrays.asList("markdown"), true));

		settings.merge(new XMLHoverSettings());

		assertTrue(settings.canSupportMarkupKind("markdown"));
	}

	@Test
	public void testCopyConstructorCopiesCodeActionCapabilities() {
		SharedSettings original = new SharedSettings();
		CodeActionCapabilities codeAction = new CodeActionCapabilities();
		codeAction.setResolveSupport(new CodeActionResolveSupportCapabilities(Collections.singletonList("edit")));
		original.getCodeActionSettings().setCapabilities(codeAction);

		SharedSettings copy = new SharedSettings(original);
		assertTrue(copy.getCodeActionSettings().canSupportResolve());
	}

	@Test
	public void testConfigMergeDoesNotEraseCodeActionCapabilities() {
		XMLCodeActionSettings settings = new XMLCodeActionSettings();
		CodeActionCapabilities codeAction = new CodeActionCapabilities();
		codeAction.setResolveSupport(new CodeActionResolveSupportCapabilities(Collections.singletonList("edit")));
		settings.setCapabilities(codeAction);

		settings.merge(new XMLCodeActionSettings());

		assertTrue(settings.canSupportResolve());
	}

	@Test
	public void testMergeDoesNotEraseWorkspaceCapabilities() {
		XMLWorkspaceSettings settings = new XMLWorkspaceSettings();
		WorkspaceClientCapabilities workspace = new WorkspaceClientCapabilities();
		WorkspaceEditCapabilities workspaceEdit = new WorkspaceEditCapabilities();
		workspaceEdit.setResourceOperations(Arrays.asList(ResourceOperationKind.Create));
		workspace.setWorkspaceEdit(workspaceEdit);
		settings.setCapabilities(workspace);

		settings.merge(new XMLWorkspaceSettings());

		assertTrue(settings.isResourceOperationSupported(ResourceOperationKind.Create));
	}

	@Test
	public void testConfigMergeDoesNotEraseCodeLensCapabilities() {
		XMLCodeLensSettings settings = new XMLCodeLensSettings();
		settings.setCodeLens(new ExtendedCodeLensCapabilities(new CodeLensKindCapabilities(Arrays.asList("reference"))));
		settings.setRefreshSupport(true);

		// Simulates a workspace/didChangeConfiguration merge carrying only the
		// user-configurable "enabled" flag.
		XMLCodeLensSettings configOnly = new XMLCodeLensSettings();
		configOnly.setEnabled(true);
		settings.merge(configOnly);

		assertTrue(settings.isSupportedByClient("reference"));
		assertTrue(settings.isRefreshSupport());
		assertTrue(settings.isEnabled());
	}

	@Test
	public void testConfigMergeDoesNotEraseSemanticTokensRefreshSupport() {
		XMLSemanticTokensSettings settings = new XMLSemanticTokensSettings();
		settings.setRefreshSupport(true);

		settings.merge(new XMLSemanticTokensSettings());

		assertTrue(settings.isRefreshSupport());
	}

	@Test
	public void testConfigMergeDoesNotEraseInlayHintRefreshSupport() {
		XMLInlayHintSettings settings = new XMLInlayHintSettings();
		settings.setRefreshSupport(true);

		settings.merge(new XMLInlayHintSettings());

		assertTrue(settings.isRefreshSupport());
	}

}
