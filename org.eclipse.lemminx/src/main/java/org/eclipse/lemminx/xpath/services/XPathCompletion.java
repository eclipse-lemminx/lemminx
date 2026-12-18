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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.services.extensions.completion.ICompletionRequest;
import org.eclipse.lemminx.services.extensions.completion.ICompletionResponse;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lemminx.xpath.IXPathContextProvider;
import org.eclipse.lemminx.xpath.XPathAtomicType;
import org.eclipse.lemminx.xpath.XPathAxis;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lemminx.xpath.XPathFunction;
import org.eclipse.lemminx.xpath.XPathFunctionCatalog;
import org.eclipse.lemminx.xpath.XPathKindTestEntry;
import org.eclipse.lemminx.xpath.XPathOperator;
import org.eclipse.lemminx.xpath.XPathVersion;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.CompletionItemKind;
import org.eclipse.lsp4j.InsertTextFormat;
import org.eclipse.lsp4j.MarkupContent;
import org.eclipse.lsp4j.MarkupKind;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.TextEdit;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;
import org.eclipse.lsp4j.jsonrpc.messages.Either;

/**
 * XPath completion feature: provides axes, functions, operators, kind tests,
 * and atomic types for XPath expressions in XML attribute values.
 *
 * <p>
 * Called from {@link XPathLanguageService} both via the LSP pipeline
 * ({@link #doCompletion}) and directly from tests
 * ({@link #collectCompletions}).
 * </p>
 */
public class XPathCompletion {

	private final XPathContextManager contextManager;
	private final Map<XPathVersion, CachedCompletionData> completionCache = new LinkedHashMap<>();

	public XPathCompletion(XPathContextManager contextManager) {
		this.contextManager = contextManager;
	}

	/**
	 * Cached completion data for a specific XPath version. Pre-computed to avoid
	 * repeated catalog lookups during completion.
	 */
	private static class CachedCompletionData {
		final List<XPathAxis> axes;
		final List<XPathOperator> operators;
		final Map<String, XPathFunction> functionsByName;
		final List<XPathKindTestEntry> kindTests;
		final List<XPathAtomicType> atomicTypes;

		CachedCompletionData(XPathVersion version) {
			XPathFunctionCatalog catalog = XPathFunctionCatalog.getInstance();
			this.axes = catalog.getAxes(version);
			this.operators = catalog.getOperators(version);
			this.kindTests = catalog.getKindTests(version);
			this.atomicTypes = catalog.getAtomicTypes(version);

			// Deduplicate functions by name (last definition wins for overloads)
			this.functionsByName = new LinkedHashMap<>();
			for (XPathFunction fn : catalog.getFunctions(version)) {
				functionsByName.put(fn.getName(), fn);
			}
		}
	}

	private CachedCompletionData getCompletionData(XPathVersion version) {
		return completionCache.computeIfAbsent(version, CachedCompletionData::new);
	}

	/** Called by the LSP pipeline via {@link XPathLanguageService#doCompletion}. */
	public void doCompletion(ICompletionRequest request, ICompletionResponse response, CancelChecker cancelChecker) {
		DOMAttr attr = request.getCurrentAttribute();
		if (contextManager.getProvider(attr) == null) {
			return;
		}
		boolean markdown = request.canSupportMarkupKind(MarkupKind.MARKDOWN);
		List<CompletionItem> items = collectCompletions(attr, request.getOffset(),
				request.isCompletionSnippetsSupported(), markdown);
		items.forEach(response::addCompletionItem);
	}

	/**
	 * Collects completion items for the given attribute and cursor position.
	 * Returns an empty list if the attribute is not an XPath attribute. Used
	 * directly by tests via
	 * {@link XPathLanguageService#doCompletion(DOMAttr, int, boolean)}.
	 */
	public List<CompletionItem> collectCompletions(DOMAttr attr, int offset, boolean snippets) {
		return collectCompletions(attr, offset, snippets, false);
	}

	/**
	 * Collects completion items for the given attribute and cursor position.
	 * Returns an empty list if the attribute is not an XPath attribute.
	 * 
	 * @param attr     the attribute containing the XPath expression
	 * @param offset   the cursor position
	 * @param snippets whether to include snippet completions
	 * @param markdown whether markdown is supported for documentation
	 * @return list of completion items
	 */
	public List<CompletionItem> collectCompletions(DOMAttr attr, int offset, boolean snippets, boolean markdown) {
		IXPathContextProvider provider = contextManager.getProvider(attr);
		if (provider == null) {
			return Collections.emptyList();
		}
		XPathVersion version = provider.getXPathVersion(attr);
		DOMDocument xmlDoc = attr.getOwnerElement() != null ? attr.getOwnerElement().getOwnerDocument() : null;
		if (xmlDoc == null) {
			return Collections.emptyList();
		}

		CharSequence docText = xmlDoc.getTextSequence();
		int valueStart = getValueStart(attr);
		int valueEnd = getValueEnd(attr, docText);

		// Extend left to find word start
		int wordStart = offset;
		while (wordStart > valueStart && isXPathWordChar(docText.charAt(wordStart - 1))) {
			wordStart--;
		}
		// Extend right to find word end — stops at XPath structural chars (/, [, ], (,
		// ), @, space)
		// Used only for field items so that "numb|er", "numb|er/foo", "numb|er[]" all
		// replace correctly.
		int wordEnd = offset;
		while (wordEnd < valueEnd && isXPathWordChar(docText.charAt(wordEnd))) {
			wordEnd++;
		}

		Range wordRange = XMLPositionUtility.createRange(wordStart, wordEnd, xmlDoc);
		Range fieldRange = wordRange;

		int prevNonWs = wordStart - 1;
		while (prevNonWs >= valueStart && Character.isWhitespace(docText.charAt(prevNonWs))) {
			prevNonWs--;
		}
		char trigger = prevNonWs >= valueStart ? docText.charAt(prevNonWs) : '\0';

		List<CompletionItem> result = new ArrayList<>();
		if (trigger == '@') {
			// For attributes, extract prefix before the '@' character
			String xpathPrefix = XPathPrefixExtractor.extractPrefix(docText, valueStart, prevNonWs);
			contextManager.collectAttributeNames(attr, xpathPrefix, name -> {
				// Exclude variable names ($foo) from attribute completions to avoid @$foo
				if (!name.startsWith("$")) {
					result.add(attrFieldItem(name, fieldRange));
				}
			});
		} else if (trigger == '$') {
			// Variable completion after an existing '$': include '$' in the replaced range
			// so
			// accepting $foo at select="$fo|" produces $foo, not $$foo.
			Range dollarRange = XMLPositionUtility.createRange(prevNonWs, wordEnd, xmlDoc);
			contextManager.collectElementNames(attr, "", name -> {
				if (name.startsWith("$")) {
					result.add(fieldItem(name, dollarRange));
				}
			});
		} else if (trigger == '/') {
			String xpathPrefix = XPathPrefixExtractor.extractPrefix(docText, valueStart, prevNonWs);
			// Check if the character before trigger is also '/' to form '//'
			if (prevNonWs > valueStart && docText.charAt(prevNonWs - 1) == '/') {
				xpathPrefix = xpathPrefix + "/";
			}
			contextManager.collectElementNames(attr, xpathPrefix, name -> result.add(fieldItem(name, fieldRange)));
		} else if (trigger == ':' && !(prevNonWs > valueStart && docText.charAt(prevNonWs - 1) == ':')) {
			// Single ':' — namespace prefix trigger (fn:, math:, xs:, array:, map:, …)
			// Distinguished from '::' (axis separator) by checking the char before ':'
			String nsPrefix = extractNsPrefix(docText, valueStart, prevNonWs);
			int rangeStart = prevNonWs - nsPrefix.length();
			// Use wordEnd (not offset) so accepting xs:string replaces any existing suffix
			Range qualifiedRange = XMLPositionUtility.createRange(rangeStart, wordEnd, xmlDoc);
			collectNamespacedCompletions(nsPrefix, snippets, version, qualifiedRange, result, markdown);
		} else {
			collectXPathKeywords(snippets, version, wordRange, result, markdown);
			contextManager.collectElementNames(attr, "", name -> result.add(fieldItem(name, fieldRange)));
			contextManager.collectFunctions(attr,
					fn -> {
						result.add(functionItem(fn, fn.getName(), snippets, fieldRange, markdown));
						return true; // Continue collecting all functions for completion
					});
			contextManager.collectVariables(attr,
					var -> {
						result.add(variableItem(var, snippets, fieldRange, markdown));
						return true; // Continue collecting all variables for completion
					});
		}
		return result;
	}

	// --- Core XPath keyword completions ---

	private void collectXPathKeywords(boolean snippets, XPathVersion version, Range replaceRange,
			List<CompletionItem> result, boolean markdown) {
		addAxisCompletions(snippets, version, replaceRange, result, markdown);
		addFunctionCompletions(snippets, version, replaceRange, result, markdown);
		addKindTestCompletions(snippets, version, replaceRange, result, markdown);
		addAtomicTypeCompletions(version, replaceRange, result, markdown);
		addAbbreviatedAxisCompletions(replaceRange, result);
		addOperatorCompletions(snippets, version, replaceRange, result, markdown);
	}

	private void addAxisCompletions(boolean snippets, XPathVersion version, Range replaceRange,
			List<CompletionItem> result, boolean markdown) {
		CachedCompletionData data = getCompletionData(version);
		for (XPathAxis axis : data.axes) {
			String insertText = axis.toInsertText(snippets);
			CompletionItem item = keywordItem(axis.getKeyword(), insertText, snippets, replaceRange);
			String doc = axis.toHoverMarkdown();
			item.setDocumentation(
					Either.forRight(new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, doc)));
			result.add(item);
		}
	}

	private void addOperatorCompletions(boolean snippets, XPathVersion version, Range replaceRange,
			List<CompletionItem> result, boolean markdown) {
		CachedCompletionData data = getCompletionData(version);
		for (XPathOperator op : data.operators) {
			String insertText = op.toInsertText(snippets);
			CompletionItem item = operatorItem(op.getKeyword(), insertText, snippets, replaceRange);
			String doc = op.toHoverMarkdown();
			item.setDocumentation(
					Either.forRight(new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, doc)));
			result.add(item);
		}
	}

	private static void addAbbreviatedAxisCompletions(Range replaceRange, List<CompletionItem> result) {
		result.add(operatorItem(".", ".", false, replaceRange));
		result.add(operatorItem("..", "..", false, replaceRange));
		result.add(operatorItem("@", "@", false, replaceRange));
	}

	private void addFunctionCompletions(boolean snippets, XPathVersion version, Range replaceRange,
			List<CompletionItem> result, boolean markdown) {
		CachedCompletionData data = getCompletionData(version);
		for (XPathFunction fn : data.functionsByName.values()) {
			String name = fn.getName();
			// Unqualified form: count(), math:pi(), etc.
			result.add(functionItem(fn, name, snippets, replaceRange, markdown));
			// Also add fn: qualified form for standard (non-namespaced) functions
			if (!name.contains(":")) {
				result.add(functionItem(fn, "fn:" + name, snippets, replaceRange, markdown));
			}
		}
	}

	private static CompletionItem functionItem(XPathFunction fn, String qualifiedName, boolean snippets,
			Range replaceRange, boolean markdown) {
		String label = qualifiedName + "()";
		String insertText = snippets ? qualifiedSnippet(fn, qualifiedName) : qualifiedPlainText(fn, qualifiedName);
		CompletionItem item = new CompletionItem(label);
		item.setKind(CompletionItemKind.Function);
		item.setSortText("1_" + label);
		item.setDetail(fn.toSignatureDetail());
		String doc = fn.toHoverMarkdown();
		item.setDocumentation(
				Either.forRight(new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, doc)));
		item.setTextEdit(Either.forLeft(new TextEdit(replaceRange, insertText)));
		item.setInsertTextFormat(snippets ? InsertTextFormat.Snippet : InsertTextFormat.PlainText);
		return item;
	}

	/**
	 * Builds snippet text prefixed with the extra namespace portion of
	 * {@code qualifiedName}.
	 */
	private static String qualifiedSnippet(XPathFunction fn, String qualifiedName) {
		String snippet = fn.toSnippet(); // based on fn.getName(), e.g. "count(${1:arg})"
		String baseName = fn.getName();
		if (qualifiedName.length() == baseName.length()) {
			return snippet;
		}
		// prepend the extra prefix, e.g. "fn:" + "count(${1:arg})" =
		// "fn:count(${1:arg})"
		return qualifiedName.substring(0, qualifiedName.length() - baseName.length()) + snippet;
	}

	/**
	 * Builds plain-text insert text prefixed with the extra namespace portion of
	 * {@code qualifiedName}.
	 */
	private static String qualifiedPlainText(XPathFunction fn, String qualifiedName) {
		String plain = fn.toPlainText();
		String baseName = fn.getName();
		if (qualifiedName.length() == baseName.length()) {
			return plain;
		}
		return qualifiedName.substring(0, qualifiedName.length() - baseName.length()) + plain;
	}

	/**
	 * Provides completions after a namespace prefix trigger, e.g. {@code fn:},
	 * {@code math:}, {@code xs:}. The {@code qualifiedRange} covers the full typed
	 * prefix + local part so that the entire {@code ns:localpart} region is
	 * replaced.
	 */
	private void collectNamespacedCompletions(String nsPrefix, boolean snippets, XPathVersion version,
			Range qualifiedRange, List<CompletionItem> result, boolean markdown) {
		CachedCompletionData data = getCompletionData(version);

		if ("xs".equals(nsPrefix)) {
			for (XPathAtomicType type : data.atomicTypes) {
				// keyword = "xs:string"; filterText = "string" so user can type after ':'
				CompletionItem item = new CompletionItem(type.getKeyword());
				item.setKind(CompletionItemKind.TypeParameter);
				item.setTextEdit(Either.forLeft(new TextEdit(qualifiedRange, type.getKeyword())));
				item.setFilterText(type.getKeyword().substring("xs:".length()));
				item.setInsertTextFormat(InsertTextFormat.PlainText);
				String doc = type.toHoverMarkdown();
				item.setDocumentation(
						Either.forRight(new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, doc)));
				result.add(item);
			}
			return;
		}

		// fn: → standard (non-namespaced) functions; math:/array:/map: → their own
		// functions
		String nameFilter = "fn".equals(nsPrefix) ? null : nsPrefix + ":";
		for (XPathFunction fn : data.functionsByName.values()) {
			String name = fn.getName();
			boolean isNamespaced = name.contains(":");
			if (nameFilter == null) {
				if (isNamespaced) {
					continue; // fn: prefix → skip math:, array:, map: functions
				}
			} else {
				if (!name.startsWith(nameFilter)) {
					continue;
				}
			}
			String qualifiedName = (nameFilter == null) ? "fn:" + name : name;
			String localName = isNamespaced ? name.substring(name.indexOf(':') + 1) : name;
			String insertText = snippets ? qualifiedSnippet(fn, qualifiedName) : qualifiedPlainText(fn, qualifiedName);

			CompletionItem item = new CompletionItem(qualifiedName + "()");
			item.setKind(CompletionItemKind.Function);
			item.setDetail(fn.toSignatureDetail());
			item.setFilterText(localName); // filter by what user types after the colon
			String doc = fn.toHoverMarkdown();
			item.setDocumentation(
					Either.forRight(new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, doc)));
			item.setTextEdit(Either.forLeft(new TextEdit(qualifiedRange, insertText)));
			item.setInsertTextFormat(snippets ? InsertTextFormat.Snippet : InsertTextFormat.PlainText);
			result.add(item);
		}
	}

	/**
	 * Extracts the NCName prefix immediately before the {@code colonPos} position.
	 */
	private static String extractNsPrefix(CharSequence docText, int valueStart, int colonPos) {
		int start = colonPos;
		while (start > valueStart && isXPathWordChar(docText.charAt(start - 1))) {
			start--;
		}
		if (start >= colonPos) {
			return "";
		}
		return docText.subSequence(start, colonPos).toString();
	}

	private void addKindTestCompletions(boolean snippets, XPathVersion version, Range replaceRange,
			List<CompletionItem> result, boolean markdown) {
		CachedCompletionData data = getCompletionData(version);
		for (XPathKindTestEntry kt : data.kindTests) {
			String insertText = kt.toInsertText(snippets);
			CompletionItem item = keywordItem(kt.getKeyword(), insertText, snippets, replaceRange);
			String doc = kt.toHoverMarkdown();
			item.setDocumentation(
					Either.forRight(new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, doc)));
			result.add(item);
		}
	}

	private void addAtomicTypeCompletions(XPathVersion version, Range replaceRange, List<CompletionItem> result,
			boolean markdown) {
		CachedCompletionData data = getCompletionData(version);
		for (XPathAtomicType type : data.atomicTypes) {
			CompletionItem item = new CompletionItem(type.getKeyword());
			item.setKind(CompletionItemKind.TypeParameter);
			item.setTextEdit(Either.forLeft(new TextEdit(replaceRange, type.getKeyword())));
			item.setInsertTextFormat(InsertTextFormat.PlainText);
			String doc = type.toHoverMarkdown();
			item.setDocumentation(
					Either.forRight(new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, doc)));
			result.add(item);
		}
	}

	// --- Helpers ---

	private static int getValueStart(DOMAttr attr) {
		DOMRange r = attr.getNodeAttrValue();
		return r != null ? r.getStart() + 1 : 0;
	}

	/**
	 * Returns the exclusive end of the attribute value content. Subtracts 1 only
	 * when the last character is a closing quote, so unclosed values retain their
	 * last content character.
	 */
	private static int getValueEnd(DOMAttr attr, CharSequence docText) {
		DOMRange r = attr.getNodeAttrValue();
		if (r == null) {
			return 0;
		}
		int rawEnd = r.getEnd();
		if (rawEnd > 0 && rawEnd <= docText.length()) {
			char last = docText.charAt(rawEnd - 1);
			if (last == '"' || last == '\'') {
				return rawEnd - 1;
			}
		}
		return rawEnd;
	}

	private static boolean isXPathWordChar(char ch) {
		return Character.isLetterOrDigit(ch) || ch == '-' || ch == '_';
	}

	private static CompletionItem fieldItem(String name, Range replaceRange) {
		CompletionItem item = new CompletionItem(name);
		item.setKind(CompletionItemKind.Field);
		item.setSortText("0_" + name);
		item.setTextEdit(Either.forLeft(new TextEdit(replaceRange, name)));
		item.setInsertTextFormat(InsertTextFormat.PlainText);
		return item;
	}

	private static CompletionItem attrFieldItem(String name, Range replaceRange) {
		CompletionItem item = new CompletionItem("@" + name);
		item.setKind(CompletionItemKind.Field);
		item.setFilterText(name);
		item.setSortText("0_" + name);
		item.setTextEdit(Either.forLeft(new TextEdit(replaceRange, name)));
		item.setInsertTextFormat(InsertTextFormat.PlainText);
		return item;
	}

	private static CompletionItem keywordItem(String label, String insertText, boolean snippets, Range replaceRange) {
		CompletionItem item = new CompletionItem(label);
		item.setKind(CompletionItemKind.Keyword);
		item.setSortText("2_" + label);
		item.setTextEdit(Either.forLeft(new TextEdit(replaceRange, insertText)));
		item.setInsertTextFormat(snippets ? InsertTextFormat.Snippet : InsertTextFormat.PlainText);
		return item;
	}

	private static CompletionItem operatorItem(String label, String insertText, boolean snippets, Range replaceRange) {
		CompletionItem item = new CompletionItem(label);
		item.setKind(CompletionItemKind.Operator);
		item.setSortText("3_" + label);
		item.setTextEdit(Either.forLeft(new TextEdit(replaceRange, insertText)));
		item.setInsertTextFormat(snippets ? InsertTextFormat.Snippet : InsertTextFormat.PlainText);
		return item;
	}

	private static CompletionItem variableItem(org.eclipse.lemminx.xpath.XPathVariable var, boolean snippets,
			Range replaceRange, boolean markdown) {
		String insertText = "$" + var.getName();
		CompletionItem item = new CompletionItem(insertText);
		item.setKind(CompletionItemKind.Variable);
		item.setTextEdit(Either.forLeft(new TextEdit(replaceRange, insertText)));
		item.setInsertTextFormat(InsertTextFormat.PlainText);
		String doc = var.toHoverMarkdown();
		item.setDocumentation(
				Either.forRight(new MarkupContent(markdown ? MarkupKind.MARKDOWN : MarkupKind.PLAINTEXT, doc)));
		item.setSortText("2_" + var.getName());
		return item;
	}
}
