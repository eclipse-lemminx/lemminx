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

import java.util.ArrayList;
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
import org.eclipse.lsp4j.TextEdit;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Code action to fix cos-all-limited.1.3: it removes from the xs:group of a
 * xs:all the occurrence attributes which aren't 1.
 */
public class cos_all_limited_1_3CodeAction implements ICodeActionParticipant {

	private static final String[] ATTR_NAMES = { "minOccurs", "maxOccurs" };

	@Override
	public void doCodeAction(ICodeActionRequest request, List<CodeAction> codeActions, CancelChecker cancelChecker) {
		Diagnostic diagnostic = request.getDiagnostic();
		DOMDocument document = request.getDocument();
		try {
			DOMNode node = document.findNodeAt(document.offsetAt(diagnostic.getRange().getStart()));
			if (node == null || !node.isElement()) {
				return;
			}
			List<String> names = new ArrayList<>();
			List<TextEdit> edits = new ArrayList<>();
			for (String attrName : ATTR_NAMES) {
				DOMAttr attr = ((DOMElement) node).getAttributeNode(attrName);
				// 1 is the only accepted value, and it's the default
				if (attr != null && (attr.getValue() == null || !attr.getValue().matches("\\s*\\+?0*1\\s*"))) {
					names.add("'" + attrName + "'");
					edits.add(new TextEdit(RemoveNamedAttributeCodeAction.getRemovalRange(attr, document), ""));
				}
			}
			if (!edits.isEmpty()) {
				// Removing only one of them may leave the error, or cause another one
				String title = "Remove " + String.join(" and ", names)
						+ (names.size() == 1 ? " attribute" : " attributes");
				codeActions.add(CodeActionFactory.replace(title, edits, document.getTextDocument(), diagnostic));
			}
		} catch (BadLocationException e) {
			// Do nothing
		}
	}

}
