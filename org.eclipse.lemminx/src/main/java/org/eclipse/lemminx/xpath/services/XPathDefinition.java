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
package org.eclipse.lemminx.xpath.services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.services.extensions.IDefinitionRequest;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * XPath Go-to-Definition feature.
 *
 * <p>When the cursor is on a step name, attribute name, or {@code $variable}
 * inside an XPath expression, jumps to the corresponding schema declaration
 * or XSLT variable/parameter.</p>
 */
public class XPathDefinition {

	private final XPathContextManager contextManager;

	public XPathDefinition(XPathContextManager contextManager) {
		this.contextManager = contextManager;
	}

	/** Called by {@code XPathDefinitionParticipant} via the LSP pipeline. */
	public void findDefinition(IDefinitionRequest request, List<LocationLink> locations,
			CancelChecker cancelChecker) {
		DOMNode node = request.getNode();
		if (node == null || !node.isAttribute()) {
			return;
		}
		locations.addAll(findDefinition((DOMAttr) node, request.getOffset(), request.getXMLDocument()));
	}

	/** Called directly by tests. */
	public List<LocationLink> findDefinition(DOMAttr attr, int offset, DOMDocument xmlDoc) {
		if (contextManager.getProvider(attr) == null) {
			return Collections.emptyList();
		}

		CharSequence docText = xmlDoc.getTextSequence();

		DOMRange valueRange = attr.getNodeAttrValue();
		if (valueRange == null) {
			return Collections.emptyList();
		}
		int valueStart = valueRange.getStart() + 1;
		int rawEnd = valueRange.getEnd();
		char lastChar = rawEnd > 0 && rawEnd <= docText.length() ? docText.charAt(rawEnd - 1) : 0;
		int valueEnd = (lastChar == '"' || lastChar == '\'') ? rawEnd - 1 : rawEnd;
		if (offset < valueStart || offset > valueEnd) {
			return Collections.emptyList();
		}

		// Find the XPath name token spanning the cursor
		int wordStart = offset;
		while (wordStart > valueStart && isXPathWordChar(docText.charAt(wordStart - 1))) {
			wordStart--;
		}
		int wordEnd = offset;
		while (wordEnd < valueEnd && isXPathWordChar(docText.charAt(wordEnd))) {
			wordEnd++;
		}
		if (wordStart == wordEnd) {
			return Collections.emptyList();
		}

		String stepName = docText.subSequence(wordStart, wordEnd).toString();

		// Skip function calls: count(street) → 'count' should not trigger schema definition
		if (wordEnd < valueEnd && docText.charAt(wordEnd) == '(') {
			return Collections.emptyList();
		}

		// $variable reference
		boolean isDollar = wordStart > valueStart && docText.charAt(wordStart - 1) == '$';
		if (isDollar) {
			stepName = "$" + stepName;
			wordStart--;
		}

		// @attribute reference (mutually exclusive with $); skip XPath whitespace before '@'
		int atPos = wordStart - 1;
		while (atPos >= valueStart && Character.isWhitespace(docText.charAt(atPos))) {
			atPos--;
		}
		boolean isAttribute = !isDollar && atPos >= valueStart && docText.charAt(atPos) == '@';

		int prefixEnd = isAttribute ? atPos : wordStart;
		String xpathPrefix = extractXPathPrefix(docText, valueStart, prefixEnd);

		Range originRange = XMLPositionUtility.createRange(wordStart, wordEnd, xmlDoc);

		List<LocationLink> locations = new ArrayList<>();
		contextManager.findDefinition(attr, xpathPrefix, stepName, isAttribute,
				target -> locations.add(XMLPositionUtility.createLocationLink(originRange, target)));
		return locations;
	}

	private static String extractXPathPrefix(CharSequence docText, int valueStart, int triggerPos) {
		if (triggerPos <= valueStart) {
			return "";
		}
		int start = triggerPos;
		int depth = 0;
		while (start > valueStart) {
			char ch = docText.charAt(start - 1);
			if (ch == ']') {
				depth++;
				start--;
			} else if (ch == '[') {
				if (depth > 0) {
					depth--;
					start--;
				} else {
					break;
				}
			} else if (depth > 0) {
				start--;
			} else if (Character.isLetterOrDigit(ch) || ch == '_' || ch == '-' || ch == '/') {
				start--;
			} else {
				break;
			}
		}
		return docText.subSequence(start, triggerPos).toString().trim();
	}

	private static boolean isXPathWordChar(char ch) {
		return Character.isLetterOrDigit(ch) || ch == '-' || ch == '_';
	}
}
