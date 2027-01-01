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
package org.eclipse.lemminx.extensions.xsd.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * Utility class for XPath string manipulation operations.
 * 
 * <p>Provides methods for parsing and manipulating XPath expressions,
 * including splitting path steps, stripping predicates, and handling axes.</p>
 */
public class XPathUtils {

	private XPathUtils() {
		// Utility class - prevent instantiation
	}

	/**
	 * Splits an XPath path string on {@code /} separators, skipping separators
	 * that appear inside predicate brackets or quoted string literals.
	 * 
	 * <p>Example: {@code "items[x/y='z']/item"} → {@code ["items[x/y='z']", "item"]}.</p>
	 * 
	 * @param path the XPath path to split
	 * @return array of path steps, or empty array if path is null or empty
	 */
	public static String[] splitPathSteps(String path) {
		if (path == null || path.isEmpty()) {
			return new String[0];
		}
		List<String> steps = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		int depth = 0;
		char inQuote = 0;
		
		for (int i = 0; i < path.length(); i++) {
			char c = path.charAt(i);
			if (inQuote != 0) {
				current.append(c);
				if (c == inQuote) {
					inQuote = 0;
				}
			} else if (c == '\'' || c == '"') {
				current.append(c);
				inQuote = c;
			} else if (c == '[') {
				current.append(c);
				depth++;
			} else if (c == ']') {
				current.append(c);
				if (depth > 0) {
					depth--;
				}
			} else if (c == '/' && depth == 0) {
				steps.add(current.toString());
				current.setLength(0);
			} else {
				current.append(c);
			}
		}
		steps.add(current.toString());
		return steps.toArray(new String[0]);
	}

	/**
	 * Strips XPath predicates from a single step.
	 * 
	 * <p>Example: {@code "line[1]"} → {@code "line"}</p>
	 * 
	 * @param step the XPath step to process
	 * @return the step without predicates, or the original step if no predicates found
	 */
	public static String stripPredicates(String step) {
		if (step == null) {
			return null;
		}
		int bracket = step.indexOf('[');
		return bracket >= 0 ? step.substring(0, bracket).trim() : step;
	}

	/**
	 * Strips the axis specifier from an XPath step.
	 * 
	 * <p>Axes like "child::", "ancestor::" are removed, keeping only the node test.</p>
	 * <p>Example: {@code "child::item"} → {@code "item"}</p>
	 * 
	 * @param step the XPath step to process
	 * @return the step without axis specifier, or the original step if no axis found
	 */
	public static String stripAxis(String step) {
		if (step == null) {
			return null;
		}
		int colonColon = step.indexOf("::");
		return colonColon >= 0 ? step.substring(colonColon + 2).trim() : step;
	}

	/**
	 * Normalizes an XPath step by stripping axis and predicates.
	 * 
	 * <p>Example: {@code "child::item[1]"} → {@code "item"}</p>
	 * 
	 * @param step the XPath step to normalize
	 * @return the normalized step name
	 */
	public static String normalizeStep(String step) {
		if (step == null) {
			return null;
		}
		step = stripAxis(step);
		step = stripPredicates(step);
		return step != null ? step.trim() : null;
	}

	/**
	 * Checks if a step is a self-reference (dot notation).
	 * 
	 * @param step the step to check
	 * @return true if the step is "." or "self::node()"
	 */
	public static boolean isSelfStep(String step) {
		if (step == null) {
			return false;
		}
		String normalized = step.trim();
		return ".".equals(normalized) || "self::node()".equals(normalized);
	}

	/**
	 * Checks if a step is a wildcard.
	 * 
	 * @param step the step to check
	 * @return true if the step starts with "*"
	 */
	public static boolean isWildcard(String step) {
		if (step == null) {
			return false;
		}
		return step.trim().startsWith("*");
	}

	/**
	 * Checks if a step is an attribute reference.
	 * 
	 * @param step the step to check
	 * @return true if the step starts with "@"
	 */
	public static boolean isAttribute(String step) {
		if (step == null) {
			return false;
		}
		return step.trim().startsWith("@");
	}

	/**
	 * Extracts the attribute name from an attribute step.
	 * 
	 * <p>Example: {@code "@id"} → {@code "id"}</p>
	 * 
	 * @param step the attribute step
	 * @return the attribute name without "@", or null if not an attribute step
	 */
	public static String getAttributeName(String step) {
		if (!isAttribute(step)) {
			return null;
		}
		return step.trim().substring(1);
	}

	/**
	 * Checks if a path is absolute (starts with "/").
	 * 
	 * @param path the XPath path to check
	 * @return true if the path is absolute
	 */
	public static boolean isAbsolutePath(String path) {
		if (path == null || path.isEmpty()) {
			return false;
		}
		return path.trim().startsWith("/");
	}

	/**
	 * Validates if a step is empty or should be skipped during path resolution.
	 * 
	 * @param step the step to validate
	 * @return true if the step should be skipped (empty, whitespace only, or just "/")
	 */
	public static boolean shouldSkipStep(String step) {
		if (step == null) {
			return true;
		}
		String trimmed = step.trim();
		return trimmed.isEmpty() || "/".equals(trimmed);
	}
}
