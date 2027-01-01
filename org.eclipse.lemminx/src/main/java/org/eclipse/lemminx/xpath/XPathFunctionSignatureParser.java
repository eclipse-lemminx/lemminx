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
package org.eclipse.lemminx.xpath;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Parses XPath function signature strings of the form:
 * <pre>
 *   name(param1: type1, param2: type2) -> returnType
 * </pre>
 *
 * <p>Types may contain parentheses ({@code node()}, {@code element(foo)}) and
 * occurrence indicators ({@code ?}, {@code *}, {@code +}).</p>
 *
 * <p>Results are cached in a {@link ConcurrentHashMap} for thread-safe reuse.</p>
 */
public class XPathFunctionSignatureParser {

	private static final ConcurrentHashMap<String, ParsedSignature> CACHE = new ConcurrentHashMap<>();

	private XPathFunctionSignatureParser() {}

	/**
	 * Parses (and caches) the given signature string.
	 *
	 * @param signature e.g. {@code "count(arg: item()*) -> xs:integer"}
	 * @return parsed components, never {@code null}
	 */
	public static ParsedSignature parse(String signature) {
		return CACHE.computeIfAbsent(signature, XPathFunctionSignatureParser::doParse);
	}

	/**
	 * Result of parsing a signature string.
	 */
	public static final class ParsedSignature {
		public final String name;
		public final List<XPathFunctionParameter> params;
		public final String returnType;

		ParsedSignature(String name, List<XPathFunctionParameter> params, String returnType) {
			this.name = name;
			this.params = Collections.unmodifiableList(params);
			this.returnType = returnType;
		}
	}

	// -------------------------------------------------------------------------

	private static ParsedSignature doParse(String sig) {
		sig = sig.trim();

		// 1. Read function name up to '('
		int parenOpen = sig.indexOf('(');
		if (parenOpen < 0) {
			return new ParsedSignature(sig, Collections.emptyList(), "");
		}
		String name = sig.substring(0, parenOpen).trim();

		// 2. Find the matching closing ')' at depth 0
		int depth = 0;
		int parenClose = -1;
		for (int i = parenOpen; i < sig.length(); i++) {
			char c = sig.charAt(i);
			if (c == '(') {
				depth++;
			} else if (c == ')') {
				depth--;
				if (depth == 0) {
					parenClose = i;
					break;
				}
			}
		}
		if (parenClose < 0) {
			return new ParsedSignature(name, Collections.emptyList(), "");
		}

		// 3. Parse params between outer parens
		String paramSection = sig.substring(parenOpen + 1, parenClose).trim();
		List<XPathFunctionParameter> params = parseParams(paramSection);

		// 4. Return type after ' -> '
		String returnType = "";
		int arrowIdx = sig.indexOf("->", parenClose + 1);
		if (arrowIdx >= 0) {
			returnType = sig.substring(arrowIdx + 2).trim();
		}

		return new ParsedSignature(name, params, returnType);
	}

	/**
	 * Splits the parameter section by commas that are not inside parentheses,
	 * then parses each {@code name: type} declaration.
	 */
	private static List<XPathFunctionParameter> parseParams(String section) {
		if (section.isEmpty()) {
			return Collections.emptyList();
		}
		List<String> parts = splitByComma(section);
		List<XPathFunctionParameter> result = new ArrayList<>(parts.size());
		for (String part : parts) {
			XPathFunctionParameter p = parseParam(part.trim());
			if (p != null) {
				result.add(p);
			}
		}
		return result;
	}

	/** Splits {@code s} by commas that are not enclosed in parentheses. */
	private static List<String> splitByComma(String s) {
		List<String> parts = new ArrayList<>();
		int depth = 0;
		int start = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '(') {
				depth++;
			} else if (c == ')') {
				depth--;
			} else if (c == ',' && depth == 0) {
				parts.add(s.substring(start, i));
				start = i + 1;
			}
		}
		parts.add(s.substring(start));
		return parts;
	}

	/**
	 * Parses a single {@code name: type} declaration.
	 * The type may contain parentheses and an occurrence indicator at the end.
	 */
	private static XPathFunctionParameter parseParam(String param) {
		if (param.isEmpty()) {
			return null;
		}
		int colon = param.indexOf(':');
		if (colon < 0) {
			// No name, just a type (unusual but tolerate)
			return parseTypePart("param", param.trim());
		}
		String paramName = param.substring(0, colon).trim();
		String typePart  = param.substring(colon + 1).trim();
		return parseTypePart(paramName, typePart);
	}

	/**
	 * Extracts base type and occurrence indicator from a type string.
	 * e.g. {@code "xs:string?"} → baseType="xs:string", occurrence="?"
	 *      {@code "node()*"}   → baseType="node()", occurrence="*"
	 */
	private static XPathFunctionParameter parseTypePart(String name, String type) {
		if (type.isEmpty()) {
			return new XPathFunctionParameter(name, "", "");
		}
		char last = type.charAt(type.length() - 1);
		String occurrence = "";
		String baseType = type;
		if (last == '?' || last == '*' || last == '+') {
			occurrence = String.valueOf(last);
			baseType = type.substring(0, type.length() - 1).trim();
		}
		return new XPathFunctionParameter(name, baseType, occurrence);
	}
}
