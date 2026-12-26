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
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lemminx.xpath.IXPathContextProvider;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lemminx.xpath.parser.XPathScanner;
import org.eclipse.lemminx.xpath.parser.XPathTokenType;
import org.eclipse.lsp4j.DocumentHighlight;
import org.eclipse.lsp4j.DocumentHighlightKind;
import org.eclipse.lsp4j.Range;

/**
 * XPath document-highlighting feature.
 *
 * <ul>
 *   <li>XPath → XSD: cursor on a step name highlights the schema declaration.</li>
 *   <li>XSD → XPath: cursor on {@code name=} of xs:element/xs:attribute highlights XPath usages.</li>
 * </ul>
 */
public class XPathHighlighting {

	private final XPathContextManager contextManager;

	public XPathHighlighting(XPathContextManager contextManager) {
		this.contextManager = contextManager;
	}

	public List<DocumentHighlight> doHighlight(DOMAttr attr, int offset, DOMDocument doc) {
		if (attr == null) {
			return Collections.emptyList();
		}
		IXPathContextProvider provider = contextManager.getProvider(attr);
		if (provider == null) {
			return Collections.emptyList();
		}

		DOMRange valueRange = attr.getNodeAttrValue();
		if (valueRange == null) {
			return Collections.emptyList();
		}
		int valueStart = valueRange.getStart() + 1;
		CharSequence allText = doc.getTextSequence();
		int rawEnd = valueRange.getEnd();
		char lastChar = rawEnd > 0 && rawEnd <= allText.length() ? allText.charAt(rawEnd - 1) : 0;
		int valueEnd = (lastChar == '"' || lastChar == '\'') ? rawEnd - 1 : rawEnd;
		if (valueStart > valueEnd || offset < valueStart || offset >= valueEnd) {
			return Collections.emptyList();
		}

		CharSequence source = allText.subSequence(valueStart, valueEnd);
		XPathScanner scanner = new XPathScanner(source, valueStart);

		XPathTokenType type = scanner.scan();
		while (type != XPathTokenType.EOS) {
			int tokenStart = scanner.getTokenOffset();
			int tokenEnd   = scanner.getTokenEnd();
			if (type == XPathTokenType.NCName && tokenStart <= offset && offset < tokenEnd) {
				String stepName = scanner.getTokenText().toString();
				// Detect variable references: $street → pass "$street" to avoid matching elements
				boolean isDollar = tokenStart > valueStart && allText.charAt(tokenStart - 1) == '$';
				if (isDollar) {
					stepName = "$" + stepName;
				}
				boolean isAttr = !isDollar && isAttributeRef(allText, tokenStart, valueStart);
				String xpathPrefix = extractXPathPrefix(doc.getTextSequence(), valueStart, tokenStart, isAttr);
				List<DocumentHighlight> results = new ArrayList<>();
				contextManager.findDefinition(attr, xpathPrefix, stepName, isAttr, range -> {
					if (range.getOwnerDocument() == doc) {
						Range lspRange = XMLPositionUtility.createRange(range.getStart(), range.getEnd(), doc);
						results.add(new DocumentHighlight(lspRange, DocumentHighlightKind.Read));
					}
				});
				return results;
			}
			type = scanner.scan();
		}
		return Collections.emptyList();
	}

	public List<DocumentHighlight> findXPathUsages(String name, DOMDocument doc) {
		if (name == null || name.isEmpty() || doc == null) {
			return Collections.emptyList();
		}
		List<DocumentHighlight> results = new ArrayList<>();
		collectXPathUsages(doc, name, doc, results);
		return results;
	}

	private void collectXPathUsages(DOMNode node, String name, DOMDocument doc,
			List<DocumentHighlight> results) {
		if (node == null) {
			return;
		}
		if (node.isElement()) {
			List<DOMAttr> attrs = node.getAttributeNodes();
			if (attrs != null) {
				for (DOMAttr attr : attrs) {
					if (contextManager.getProvider(attr) != null) {
						scanXPathAttrForName(attr, name, doc, results);
					}
				}
			}
		}
		DOMNode child = node.getFirstChild();
		while (child != null) {
			collectXPathUsages(child, name, doc, results);
			child = child.getNextSibling();
		}
	}

	private void scanXPathAttrForName(DOMAttr attr, String name, DOMDocument doc,
			List<DocumentHighlight> results) {
		DOMRange valueRange = attr.getNodeAttrValue();
		if (valueRange == null) {
			return;
		}
		int valueStart = valueRange.getStart() + 1;
		int rawEnd = valueRange.getEnd();
		CharSequence allText = doc.getTextSequence();
		char lastChar = rawEnd > 0 && rawEnd <= allText.length() ? allText.charAt(rawEnd - 1) : 0;
		int valueEnd = (lastChar == '"' || lastChar == '\'') ? rawEnd - 1 : rawEnd;
		if (valueStart >= valueEnd) {
			return;
		}
		CharSequence source = allText.subSequence(valueStart, valueEnd);
		XPathScanner scanner = new XPathScanner(source, valueStart);
		XPathTokenType type = scanner.scan();
		while (type != XPathTokenType.EOS) {
			if (type == XPathTokenType.NCName && name.equals(scanner.getTokenText().toString())) {
				Range lspRange = XMLPositionUtility.createRange(
						scanner.getTokenOffset(), scanner.getTokenEnd(), doc);
				results.add(new DocumentHighlight(lspRange, DocumentHighlightKind.Read));
			}
			type = scanner.scan();
		}
	}

	private static boolean isAttributeRef(CharSequence text, int tokenStart, int valueStart) {
		int pos = tokenStart - 1;
		while (pos >= valueStart && Character.isWhitespace(text.charAt(pos))) {
			pos--;
		}
		return pos >= valueStart && text.charAt(pos) == '@';
	}

	static String extractXPathPrefix(CharSequence text, int valueStart, int tokenStart, boolean isAttr) {
		int end = tokenStart;
		if (isAttr) {
			end--;
		}
		while (end > valueStart && text.charAt(end - 1) == ' ') {
			end--;
		}
		if (end <= valueStart || text.charAt(end - 1) != '/') {
			return "";
		}
		int slashPos = end - 1;
		int start = slashPos;
		while (start > valueStart) {
			char ch = text.charAt(start - 1);
			if (!Character.isLetterOrDigit(ch) && ch != '_' && ch != '-' && ch != '/') {
				break;
			}
			start--;
		}
		return text.subSequence(start, slashPos).toString().trim();
	}
}
