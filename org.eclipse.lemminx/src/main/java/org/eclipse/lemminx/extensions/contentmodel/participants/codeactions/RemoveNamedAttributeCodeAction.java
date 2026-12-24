/**
 * Copyright (c) 2026 Red Hat Inc. and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * Red Hat Inc. - initial API and implementation
 */
package org.eclipse.lemminx.extensions.contentmodel.participants.codeactions;

import java.util.List;

import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.commons.CodeActionFactory;
import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.services.extensions.codeaction.ICodeActionParticipant;
import org.eclipse.lemminx.services.extensions.codeaction.ICodeActionRequest;
import org.eclipse.lsp4j.CodeAction;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Code action for the errors reported on an element because of some of its
 * attributes: it offers to remove each of the given attributes.
 */
public class RemoveNamedAttributeCodeAction implements ICodeActionParticipant {

	private final String[] attrNames;

	public RemoveNamedAttributeCodeAction(String... attrNames) {
		this.attrNames = attrNames;
	}

	@Override
	public void doCodeAction(ICodeActionRequest request, List<CodeAction> codeActions, CancelChecker cancelChecker) {
		Diagnostic diagnostic = request.getDiagnostic();
		DOMDocument document = request.getDocument();
		try {
			DOMNode node = document.findNodeAt(document.offsetAt(diagnostic.getRange().getStart()));
			if (node == null || !node.isElement()) {
				return;
			}
			boolean snippetSupport = request.getSharedSettings().getWorkspaceSettings().isSnippetEditSupported();
			CharSequence text = document.getTextSequence();
			for (String attrName : attrNames) {
				DOMAttr attr = ((DOMElement) node).getAttributeNode(attrName);
				if (attr == null || !isRemovable(attr)) {
					continue;
				}
				int startOffset = attr.getStart();
				if (startOffset > 0) {
					char ch = text.charAt(startOffset - 1);
					if (ch == ' ' || ch == '\t') {
						startOffset--;
					}
				}
				Range attrRange = new Range(document.positionAt(startOffset), document.positionAt(attr.getEnd()));
				codeActions.add(CodeActionFactory.replace("Remove '" + attrName + "' attribute", attrRange,
						snippetSupport ? "$0" : "", document.getTextDocument(), diagnostic, snippetSupport));
			}
		} catch (BadLocationException e) {
			// Do nothing
		}
	}

	/**
	 * Returns true if removing the attribute can fix the error.
	 *
	 * @param attr the attribute.
	 * @return true if removing the attribute can fix the error.
	 */
	protected boolean isRemovable(DOMAttr attr) {
		return true;
	}

}
