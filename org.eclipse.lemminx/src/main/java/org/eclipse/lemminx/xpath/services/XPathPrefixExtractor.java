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

import org.eclipse.lemminx.xpath.XPathFunctionCatalog;

/**
 * Utility class for extracting XPath prefixes from expressions.
 * 
 * <p>This class provides robust extraction of XPath path prefixes, handling:
 * <ul>
 * <li>String literals with special characters (quotes, slashes)</li>
 * <li>XPath comments {@code (: ... :)}</li>
 * <li>Operators with and without spaces ({@code >}, {@code and}, {@code or}, etc.)</li>
 * <li>Arithmetic operators ({@code -}, {@code *}, {@code +})</li>
 * <li>Compound operators ({@code !=}, {@code <=}, {@code >=})</li>
 * <li>Predicates {@code [...]} at any depth</li>
 * </ul>
 * </p>
 */
public class XPathPrefixExtractor {

	/**
	 * Extracts the XPath prefix before the given position, stopping at operators,
	 * whitespace, or function boundaries, while properly handling string literals,
	 * comments, and predicates.
	 * 
	 * @param docText the document text
	 * @param valueStart the start position of the XPath expression value
	 * @param triggerPos the position before which to extract the prefix
	 * @return the extracted XPath prefix, or empty string if at the start
	 */
	public static String extractPrefix(CharSequence docText, int valueStart, int triggerPos) {
		if (triggerPos <= valueStart) {
			return "";
		}

		// Find the last '/' before the token, but stop at operator keywords
		int slashPos = triggerPos - 1;
		while (slashPos >= valueStart && docText.charAt(slashPos) != '/') {
			// Skip string literals and XPath comments
			if (slashPos > valueStart) {
				char c = docText.charAt(slashPos);
				// Check for string literal end (quote)
				if (c == '"' || c == '\'') {
					slashPos = skipStringLiteralBackward(docText, slashPos, valueStart, c);
					if (slashPos < valueStart) {
						slashPos = -1;
						break;
					}
					continue;
				}
				// Check for XPath comment end ":)"
				if (c == ')' && slashPos > valueStart && docText.charAt(slashPos - 1) == ':') {
					slashPos = skipXPathCommentBackward(docText, slashPos - 1, valueStart);
					if (slashPos < valueStart) {
						slashPos = -1;
						break;
					}
					continue;
				}
			}
			
			char c = docText.charAt(slashPos);
			// Stop at single-character operators (including - and *)
			if (isSingleCharSeparator(c)) {
				slashPos = -1;
				break;
			}
			// Check for operator keywords after whitespace
			if (Character.isWhitespace(c)) {
				if (isOperatorKeywordBeforeWhitespace(slashPos, valueStart, docText)) {
					slashPos = -1;
					break;
				}
			}
			// Check for operator keywords without whitespace (e.g., "5and")
			if (Character.isLetter(c)) {
				if (isOperatorKeywordAt(slashPos, valueStart, docText)) {
					slashPos = -1;
					break;
				}
			}
			slashPos--;
		}

		String xpathPrefix;
		if (slashPos >= valueStart && docText.charAt(slashPos) == '/') {
			// Scan backwards from the slash to extract only the current location path,
			// stopping at whitespace, '(' or ')' (function boundaries), or operators at
			// depth 0. Predicates ([...]) are included and later stripped by the provider.
			int pathStart = slashPos;
			int depth = 0;
			while (pathStart > valueStart) {
				// Skip string literals and XPath comments at depth 0
				if (depth == 0 && pathStart > valueStart) {
					char c = docText.charAt(pathStart - 1);
					// Check for string literal end (quote)
					if (c == '"' || c == '\'') {
						int newPos = skipStringLiteralBackward(docText, pathStart - 1, valueStart, c);
						if (newPos < valueStart) {
							break;
						}
						pathStart = newPos + 1;
						continue;
					}
					// Check for XPath comment end ":)"
					if (c == ')' && pathStart > valueStart + 1 && docText.charAt(pathStart - 2) == ':') {
						int newPos = skipXPathCommentBackward(docText, pathStart - 2, valueStart);
						if (newPos < valueStart) {
							break;
						}
						pathStart = newPos + 1;
						continue;
					}
				}
				
				char c = docText.charAt(pathStart - 1);
				if (depth == 0) {
					if (c == ']') {
						depth++;
						pathStart--;
					} else if (isSingleCharSeparator(c)) {
						break;
					} else if (Character.isWhitespace(c)) {
						// Before breaking on whitespace, check if there's an operator keyword before it
						if (isOperatorKeywordBeforeWhitespace(pathStart - 1, valueStart, docText)) {
							// Found operator - set pathStart after the operator and its trailing whitespace
							int checkPos = pathStart - 1;
							while (checkPos >= valueStart && Character.isWhitespace(docText.charAt(checkPos))) {
								checkPos--;
							}
							int wordEnd = checkPos + 1;
							pathStart = wordEnd;
							while (pathStart < slashPos && Character.isWhitespace(docText.charAt(pathStart))) {
								pathStart++;
							}
							break;
						}
						break;
					} else if (Character.isLetter(c)) {
						// Check for operator keywords without whitespace
						if (isOperatorKeywordAt(pathStart - 1, valueStart, docText)) {
							break;
						}
						pathStart--;
					} else {
						pathStart--;
					}
				} else {
					if (c == ']') depth++;
					else if (c == '[') depth--;
					pathStart--;
				}
			}
			xpathPrefix = docText.subSequence(pathStart, slashPos).toString().trim();
		} else {
			xpathPrefix = "";
		}
		return xpathPrefix;
	}

	/**
	 * Checks if the character is a single-character separator/operator.
	 */
	private static boolean isSingleCharSeparator(char c) {
		return c == '(' || c == ')' || c == '>' || c == '<' || c == '=' || c == '!'
				|| c == '+' || c == '|' || c == ',' || c == ';' || c == '-' || c == '*';
	}

	/**
	 * Skips backward over a string literal, returning the position before the opening quote.
	 * 
	 * @param text the text to scan
	 * @param pos the position of the closing quote
	 * @param start the minimum position
	 * @param quote the quote character (' or ")
	 * @return position before the opening quote, or -1 if not found
	 */
	private static int skipStringLiteralBackward(CharSequence text, int pos, int start, char quote) {
		int i = pos - 1;
		while (i >= start) {
			if (text.charAt(i) == quote) {
				// Check if it's escaped (preceded by backslash)
				int backslashCount = 0;
				int j = i - 1;
				while (j >= start && text.charAt(j) == '\\') {
					backslashCount++;
					j--;
				}
				// If even number of backslashes (or zero), the quote is not escaped
				if (backslashCount % 2 == 0) {
					return i - 1;
				}
			}
			i--;
		}
		return -1;
	}

	/**
	 * Skips backward over an XPath comment (: ... :), returning the position before "(:"
	 * 
	 * @param text the text to scan
	 * @param pos the position of ":" in ":)"
	 * @param start the minimum position
	 * @return position before "(:", or -1 if not found
	 */
	private static int skipXPathCommentBackward(CharSequence text, int pos, int start) {
		int i = pos - 1;
		while (i >= start) {
			if (text.charAt(i) == ':' && i > start && text.charAt(i - 1) == '(') {
				return i - 2;
			}
			i--;
		}
		return -1;
	}

	/**
	 * Checks if there's an operator keyword before whitespace at the given position.
	 * 
	 * @param pos the position to check (should be at or after whitespace)
	 * @param valueStart the start position of the value range
	 * @param docText the document text
	 * @return true if an operator keyword is found before whitespace
	 */
	private static boolean isOperatorKeywordBeforeWhitespace(int pos, int valueStart, CharSequence docText) {
		int checkPos = pos;
		while (checkPos >= valueStart && Character.isWhitespace(docText.charAt(checkPos))) {
			checkPos--;
		}
		if (checkPos >= valueStart && Character.isLetter(docText.charAt(checkPos))) {
			int wordEnd = checkPos + 1;
			int wordStart = checkPos;
			while (wordStart >= valueStart && Character.isLetter(docText.charAt(wordStart))) {
				wordStart--;
			}
			wordStart++;
			return XPathFunctionCatalog.getInstance().isOperator(docText, wordStart, wordEnd);
		}
		return false;
	}

	/**
	 * Checks if there's an operator keyword at the given position (without preceding whitespace).
	 * Used to detect cases like "5and" or "0or".
	 * 
	 * @param pos the position to check (should be at a letter)
	 * @param valueStart the start position of the value range
	 * @param docText the document text
	 * @return true if an operator keyword is found at this position
	 */
	private static boolean isOperatorKeywordAt(int pos, int valueStart, CharSequence docText) {
		if (pos < valueStart || !Character.isLetter(docText.charAt(pos))) {
			return false;
		}
		// Find the start of the word
		int wordStart = pos;
		while (wordStart > valueStart && Character.isLetter(docText.charAt(wordStart - 1))) {
			wordStart--;
		}
		// Find the end of the word
		int wordEnd = pos + 1;
		int maxEnd = docText.length();
		while (wordEnd < maxEnd && Character.isLetter(docText.charAt(wordEnd))) {
			wordEnd++;
		}
		// Check if preceded by non-whitespace, non-operator character (e.g., digit)
		if (wordStart > valueStart) {
			char prevChar = docText.charAt(wordStart - 1);
			if (!Character.isWhitespace(prevChar) && !isSingleCharSeparator(prevChar)) {
				return XPathFunctionCatalog.getInstance().isOperator(docText, wordStart, wordEnd);
			}
		}
		return false;
	}
}
