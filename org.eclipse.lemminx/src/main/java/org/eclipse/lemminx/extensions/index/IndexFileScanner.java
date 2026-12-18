/*******************************************************************************
* Copyright (c) 2026 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.extensions.index;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.eclipse.lemminx.extensions.index.scanner.IndexScanner;
import org.eclipse.lemminx.extensions.index.scanner.IndexTokenType;
import org.eclipse.lemminx.services.extensions.IGrammarReferenceContributor;
import org.eclipse.lemminx.services.extensions.IIndexFileScannerContributor;

/**
 * Single-pass streaming scanner that populates both a {@link GrammarReference}
 * list and a bloom-filter name set from an XML file in one forward read.
 *
 * <h3>Purpose</h3>
 * <p>Replaces the previous two-scan approach used by {@link WorkspaceIndex}
 * ({@code GrammarReferenceLocator} then {@code XMLReferenceCollector}), combining
 * both into one {@link IndexScanner} pass. Peak heap per file = the reader's
 * internal buffer (~8 KB) plus the small strings captured per token; the whole
 * file is never loaded into memory.</p>
 *
 * <h3>Performance</h3>
 * <p>An optional {@code maxChars} limit stops scanning early for performance
 * (not memory). Files that hit the limit are marked partial and always returned
 * as candidates by {@link WorkspaceIndex#findReferencingFiles}, avoiding false
 * negatives.</p>
 *
 * <h3>What is Extracted</h3>
 * <ul>
 *   <li><b>Grammar References:</b> Schema locations, DOCTYPE declarations, namespace URIs,
 *       xml-model/xml-stylesheet hrefs — anything that points to an external grammar file</li>
 *   <li><b>Bloom Filter Names:</b> Element names, attribute values (type/ref/name), file paths,
 *       namespace URIs — used for fast "might reference" checks in workspace indexing</li>
 * </ul>
 *
 * <h3>Attribute Classification</h3>
 * <p>The scanner classifies attributes into categories (ATTR_* constants) to determine
 * how to extract their values:</p>
 * <ul>
 *   <li><b>Path attributes:</b> href, schemaLocation → extract as file paths</li>
 *   <li><b>Pair attributes:</b> xsi:schemaLocation → split into namespace/path pairs</li>
 *   <li><b>Symbol attributes:</b> type, ref, name → extract local names for bloom filter</li>
 *   <li><b>Namespace attributes:</b> xmlns → extract namespace URIs</li>
 * </ul>
 */
final class IndexFileScanner {

	// --- Attribute kind constants (mirror XMLReferenceCollector) ---
	private static final int ATTR_NONE                  = 0;
	private static final int ATTR_SCHEMA_LOCATION_XSI   = 1;
	private static final int ATTR_NO_NS_SCHEMA_LOCATION = 2;
	private static final int ATTR_SCHEMA_LOCATION_PLAIN = 3;
	private static final int ATTR_HREF                  = 4;
	private static final int ATTR_TYPE                  = 5;
	private static final int ATTR_REF                   = 6;
	private static final int ATTR_BASE                  = 7;
	private static final int ATTR_NAME                  = 8;
	private static final int ATTR_SUBSTITUTION_GROUP    = 9;
	private static final int ATTR_CONTRIBUTOR_PATH      = 10;
	private static final int ATTR_CONTRIBUTOR_PAIRS     = 11;
	private static final int ATTR_XMLNS                 = 12;

	private IndexFileScanner() { }

	/**
	 * Scans {@code path} with an optional character limit and populates
	 * {@code refs} and {@code names} in a single streaming pass.
	 *
	 * @param path         file to scan.
	 * @param maxChars     maximum characters to consume; {@link Integer#MAX_VALUE} = no limit.
	 * @param contributors extension-provided grammar-reference attribute contributors.
	 * @param refs         output list — located grammar references with line/col positions.
	 * @param names        output set — token names for the bloom filter.
	 * @return {@code true} if scanning stopped early due to the {@code maxChars} limit.
	 * @throws IOException if the file cannot be opened or read.
	 */
	static boolean scan(Path path, int maxChars,
			List<IGrammarReferenceContributor> contributors,
			List<IIndexFileScannerContributor> fileScannerContributors,
			List<GrammarReference> refs, Set<String> names) throws IOException {
		for (IIndexFileScannerContributor sc : fileScannerContributors) {
			if (sc.canScan(path)) {
				return sc.scan(path, maxChars, refs, names);
			}
		}
		try (IndexScanner scanner = new IndexScanner(Files.newBufferedReader(path), maxChars)) {
			scanInternal(scanner, contributors, refs, names);
			return scanner.isPartial();
		}
	}

	private static void scanInternal(IndexScanner scanner,
			List<IGrammarReferenceContributor> contributors,
			List<GrammarReference> refs, Set<String> names) throws IOException {
		boolean isXmlModel = false;
		boolean isXmlStylesheet = false;
		String currentElement = null;
		int attrKind = ATTR_NONE;

		IndexTokenType token;
		while ((token = scanner.next()) != IndexTokenType.EOS) {
			switch (token) {

				case PI_NAME:
					isXmlModel = "xml-model".equals(scanner.getValue());
					isXmlStylesheet = "xml-stylesheet".equals(scanner.getValue());
					break;

				case PI_CONTENT:
					if (isXmlModel) {
						extractXmlModelHref(scanner, scanner.getValue(), refs, names);
					} else if (isXmlStylesheet) {
						extractXmlStylesheetHref(scanner, scanner.getValue(), refs, names);
					}
					isXmlModel = false;
					isXmlStylesheet = false;
					break;

				case START_TAG:
					// IndexScanner already strips the namespace prefix from tag names.
					currentElement = scanner.getValue();
					names.add(currentElement);
					break;

				case ATTRIBUTE_NAME:
					attrKind = classifyAttribute(scanner.getValue(), currentElement, contributors);
					break;

				case ATTRIBUTE_VALUE:
					if (attrKind != ATTR_NONE) {
						processAttributeValue(scanner, scanner.getValue(), attrKind, refs, names);
					}
					attrKind = ATTR_NONE;
					break;

				case DOCTYPE_SYSTEM_ID: {
					String raw = scanner.getValue();
					String val = decode(raw);
					addFilePath(names, val);
					refs.add(new GrammarReference(scanner.getOffset(), scanner.getLine(),
							scanner.getStartChar(), scanner.getEndChar(),
							val, GrammarReference.Kind.DOCTYPE_SYSTEM));
					break;
				}

				case DOCTYPE_PUBLIC_ID: {
					String raw = scanner.getValue();
					String val = decode(raw);
					if (!val.isEmpty()) {
						names.add(val);
						refs.add(new GrammarReference(scanner.getOffset(), scanner.getLine(),
								scanner.getStartChar(), scanner.getEndChar(),
								val, GrammarReference.Kind.DOCTYPE_PUBLIC));
					}
					break;
				}

				default:
					break;
			}
		}
	}

	// ---- Attribute classification ----

	/**
	 * Classifies an attribute by its name and context to determine how its value
	 * should be extracted and indexed.
	 *
	 * @param fullName    the attribute's qualified name (may include namespace prefix)
	 * @param elementName the local name of the containing element
	 * @param contributors extension-provided attribute classifiers
	 * @return an ATTR_* constant indicating the extraction strategy
	 */
	private static int classifyAttribute(String fullName, String elementName,
			List<IGrammarReferenceContributor> contributors) {
		// Split qualified name into prefix and local parts
		int colon = fullName.lastIndexOf(':');
		String local;
		String prefix;
		boolean hasPrefix;
		if (colon >= 0) {
			prefix = fullName.substring(0, colon);
			local  = fullName.substring(colon + 1);
			hasPrefix = true;
		} else {
			prefix = null;
			local  = fullName;
			hasPrefix = false;
		}

		// xmlns / xmlns:prefix
		if (!hasPrefix && "xmlns".equals(local))  return ATTR_XMLNS;
		if (hasPrefix  && "xmlns".equals(prefix)) return ATTR_XMLNS;

		if ("schemaLocation".equals(local)) {
			if (hasPrefix) return ATTR_SCHEMA_LOCATION_XSI;
			return isXsdSchemaReference(elementName) ? ATTR_SCHEMA_LOCATION_PLAIN : ATTR_NONE;
		}
		if ("noNamespaceSchemaLocation".equals(local)) return ATTR_NO_NS_SCHEMA_LOCATION;
		if ("href".equals(local))               return ATTR_HREF;
		if ("location".equals(local))           return "import".equals(elementName) ? ATTR_HREF : ATTR_NONE;
		if ("type".equals(local))               return ATTR_TYPE;
		if ("ref".equals(local))                return ATTR_REF;
		if ("base".equals(local))               return ATTR_BASE;
		if ("name".equals(local))               return ATTR_NAME;
		if ("substitutionGroup".equals(local))  return ATTR_SUBSTITUTION_GROUP;

		if (!contributors.isEmpty()) {
			for (IGrammarReferenceContributor c : contributors) {
				IGrammarReferenceContributor.ExtractionKind kind = c.classify(elementName, local, hasPrefix);
				if (kind != null) {
					return kind == IGrammarReferenceContributor.ExtractionKind.PATH
							? ATTR_CONTRIBUTOR_PATH : ATTR_CONTRIBUTOR_PAIRS;
				}
			}
		}
		return ATTR_NONE;
	}

	private static boolean isXsdSchemaReference(String localName) {
		return "include".equals(localName) || "import".equals(localName) || "redefine".equals(localName)
				|| "override".equals(localName);
	}

	// ---- Attribute value processing ----

	/**
	 * Processes an attribute value based on its classification, extracting grammar
	 * references and bloom-filter names as appropriate.
	 *
	 * <p>Different attribute kinds require different extraction strategies:</p>
	 * <ul>
	 *   <li><b>SCHEMA_LOCATION_XSI / CONTRIBUTOR_PAIRS:</b> Split whitespace-separated
	 *       namespace/path pairs (e.g., "ns1 path1 ns2 path2")</li>
	 *   <li><b>NO_NS_SCHEMA_LOCATION / SCHEMA_LOCATION_PLAIN / HREF:</b> Extract as
	 *       single file path</li>
	 *   <li><b>XMLNS:</b> Extract as namespace URI for catalog lookup</li>
	 *   <li><b>TYPE / REF / BASE / NAME / SUBSTITUTION_GROUP:</b> Extract local name
	 *       for symbol matching</li>
	 * </ul>
	 *
	 * @param scanner  the scanner providing position information
	 * @param rawValue the raw attribute value (may contain XML entities)
	 * @param attrKind the ATTR_* classification constant
	 * @param refs     output list for grammar references
	 * @param names    output set for bloom-filter names
	 */
	private static void processAttributeValue(IndexScanner scanner, String rawValue,
			int attrKind, List<GrammarReference> refs, Set<String> names) {
		if (rawValue.isEmpty()) return;
		switch (attrKind) {
			case ATTR_SCHEMA_LOCATION_XSI:
			case ATTR_CONTRIBUTOR_PAIRS:
				processSchemaLocationPairs(rawValue, scanner.getOffset(), scanner.getLine(),
						scanner.getStartChar(), refs, names);
				break;
			case ATTR_NO_NS_SCHEMA_LOCATION: {
				String val = decode(rawValue);
				addFilePath(names, val);
				refs.add(new GrammarReference(scanner.getOffset(), scanner.getLine(),
						scanner.getStartChar(), scanner.getEndChar(),
						val, GrammarReference.Kind.NO_NS_SCHEMA_LOCATION));
				break;
			}
			case ATTR_SCHEMA_LOCATION_PLAIN: {
				String val = decode(rawValue);
				addFilePath(names, val);
				refs.add(new GrammarReference(scanner.getOffset(), scanner.getLine(),
						scanner.getStartChar(), scanner.getEndChar(),
						val, GrammarReference.Kind.INCLUDE_SCHEMA_LOCATION));
				break;
			}
			case ATTR_HREF:
			case ATTR_CONTRIBUTOR_PATH: {
				String val = decode(rawValue);
				addFilePath(names, val);
				refs.add(new GrammarReference(scanner.getOffset(), scanner.getLine(),
						scanner.getStartChar(), scanner.getEndChar(),
						val, GrammarReference.Kind.HREF));
				break;
			}
			case ATTR_XMLNS: {
				String val = decode(rawValue);
				if (!val.isEmpty()) {
					names.add(val);
					refs.add(new GrammarReference(scanner.getOffset(), scanner.getLine(),
							scanner.getStartChar(), scanner.getEndChar(),
							val, GrammarReference.Kind.NAMESPACE_DECL));
				}
				break;
			}
			case ATTR_TYPE:
			case ATTR_REF:
			case ATTR_BASE:
			case ATTR_NAME:
			case ATTR_SUBSTITUTION_GROUP:
				addSymbolName(names, decode(rawValue));
				break;
			default:
				break;
		}
	}

	/**
	 * Splits a whitespace-separated namespace/path pair string (as found in
	 * {@code xsi:schemaLocation="ns1 path1 ns2 path2"}) into individual tokens,
	 * computes their line/column positions relative to {@code baseStartChar}, and
	 * adds each as a {@link GrammarReference} and a bloom-filter name.
	 *
	 * <p>Assumes the value is on a single line (true in practice for schema location
	 * attributes). Multi-line values would produce slightly inaccurate column positions
	 * beyond the first newline, which is acceptable for head-limited partial scanning.
	 */
	private static void processSchemaLocationPairs(String rawValue, int baseOffset,
			int baseLine, int baseStartChar, List<GrammarReference> refs, Set<String> names) {
		int pairIndex = 0;
		int tokenStart = -1;
		for (int i = 0; i <= rawValue.length(); i++) {
			boolean isWs = i == rawValue.length() || Character.isWhitespace(rawValue.charAt(i));
			if (!isWs && tokenStart < 0) {
				tokenStart = i;
			} else if (isWs && tokenStart >= 0) {
				String tok = decode(rawValue.substring(tokenStart, i));
				GrammarReference.Kind kind = pairIndex % 2 == 1
						? GrammarReference.Kind.SCHEMA_LOCATION
						: GrammarReference.Kind.NAMESPACE_DECL;
				refs.add(new GrammarReference(
						baseOffset + tokenStart, baseLine,
						baseStartChar + tokenStart, baseStartChar + i,
						tok, kind));
				if (pairIndex % 2 == 1) {
					addFilePath(names, tok);
				} else {
					names.add(tok); // namespace URI for catalog lookup
				}
				pairIndex++;
				tokenStart = -1;
			}
		}
	}

	/**
	 * Finds the {@code href} attribute value within {@code <?xml-model ...?>} PI content
	 * and adds it as a {@link GrammarReference.Kind#XML_MODEL_HREF} reference.
	 *
	 * <p>The PI content is captured by {@link IndexScanner} as a plain string starting
	 * right after the PI name whitespace (e.g. {@code href="schema.xsd" type="..."}).
	 * The position offsets in {@code scanner} are those of the first character of this
	 * content. The href value's position is computed by adding the intra-string offset.
	 */
	private static void extractXmlModelHref(IndexScanner scanner, String content,
			List<GrammarReference> refs, Set<String> names) {
		extractPIHref(scanner, content, GrammarReference.Kind.XML_MODEL_HREF, refs, names);
	}

	/**
	 * Finds the {@code href} attribute value within {@code <?xml-stylesheet ...?>} PI content
	 * and adds it as a {@link GrammarReference.Kind#XML_STYLESHEET_HREF} reference.
	 */
	private static void extractXmlStylesheetHref(IndexScanner scanner, String content,
			List<GrammarReference> refs, Set<String> names) {
		extractPIHref(scanner, content, GrammarReference.Kind.XML_STYLESHEET_HREF, refs, names);
	}

	/**
	 * Generic helper to extract the {@code href} attribute value from processing
	 * instruction content (xml-model or xml-stylesheet).
	 *
	 * <p>Parses pseudo-attribute syntax: {@code href="value"} or {@code href='value'}
	 * within the PI content string, handling whitespace around the equals sign.</p>
	 *
	 * @param scanner the scanner providing position information
	 * @param content the PI content string (everything after the PI name)
	 * @param kind    the grammar reference kind to create
	 * @param refs    output list for grammar references
	 * @param names   output set for bloom-filter names
	 */
	private static void extractPIHref(IndexScanner scanner, String content,
			GrammarReference.Kind kind, List<GrammarReference> refs, Set<String> names) {
		int piOffset    = scanner.getOffset();
		int piLine      = scanner.getLine();
		int piStartChar = scanner.getStartChar();

		// Find "href" keyword
		int idx = content.indexOf("href");
		if (idx < 0) return;
		
		// Skip whitespace after "href"
		int pos = idx + 4;
		while (pos < content.length() && Character.isWhitespace(content.charAt(pos))) pos++;
		
		// Expect '='
		if (pos >= content.length() || content.charAt(pos) != '=') return;
		pos++;
		
		// Skip whitespace after '='
		while (pos < content.length() && Character.isWhitespace(content.charAt(pos))) pos++;
		if (pos >= content.length()) return;
		
		// Expect opening quote
		char quote = content.charAt(pos);
		if (quote != '"' && quote != '\'') return;
		
		// Extract value between quotes
		int valStart = pos + 1;
		int valEnd = content.indexOf(quote, valStart);
		if (valEnd < 0) return;

		String val = decode(content.substring(valStart, valEnd));
		addFilePath(names, val);
		int[] pos2 = adjustPIValuePosition(content, valStart, valEnd, piLine, piStartChar);
		refs.add(new GrammarReference(
				piOffset + valStart, pos2[0], pos2[1], pos2[2],
				val, kind));
	}

	/**
	 * Adjusts line/column positions for a value within PI content that may span
	 * multiple lines. When {@code href} appears after a line break, {@code piLine}
	 * and {@code piStartChar + valStart} would point to the wrong line.
	 *
	 * @return int[3]: { adjustedLine, adjustedStartChar, adjustedEndChar }
	 */
	private static int[] adjustPIValuePosition(String content, int valStart, int valEnd,
			int piLine, int piStartChar) {
		int lineBreaks = 0;
		int lastNewline = -1;
		for (int i = 0; i < valStart; i++) {
			if (content.charAt(i) == '\n') {
				lineBreaks++;
				lastNewline = i;
			}
		}
		if (lineBreaks == 0) {
			return new int[]{piLine, piStartChar + valStart, piStartChar + valEnd};
		}
		int col = valStart - lastNewline - 1;
		return new int[]{piLine + lineBreaks, col, col + (valEnd - valStart)};
	}

	// ---- Name helpers ----

	/**
	 * Adds a file path to the bloom filter, including both the full path and the
	 * filename alone (for matching references that use relative paths).
	 *
	 * <p>Example: {@code "schemas/book.xsd"} adds both {@code "schemas/book.xsd"}
	 * and {@code "book.xsd"} to enable matching {@code <import location="book.xsd"/>}.</p>
	 *
	 * @param names the bloom-filter name set
	 * @param path  the file path (may use / or \ separators)
	 */
	private static void addFilePath(Set<String> names, String path) {
		if (path == null || path.isEmpty()) return;
		names.add(path);
		// Extract filename for relative-path matching
		int lastSlash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
		if (lastSlash >= 0 && lastSlash < path.length() - 1) {
			names.add(path.substring(lastSlash + 1));
		}
	}

	/**
	 * Adds a symbol name to the bloom filter, including both the qualified name
	 * and the local part (for matching unqualified references).
	 *
	 * <p>Example: {@code "xs:string"} adds both {@code "xs:string"} and {@code "string"}
	 * to enable matching {@code <element type="string"/>} when the default namespace
	 * is {@code xs}.</p>
	 *
	 * @param names the bloom-filter name set
	 * @param val   the symbol name (may be qualified with a namespace prefix)
	 */
	private static void addSymbolName(Set<String> names, String val) {
		if (val.isEmpty()) return;
		// Extract local name for unqualified matching
		int colon = val.indexOf(':');
		if (colon >= 0 && colon < val.length() - 1) {
			names.add(val.substring(colon + 1));
		}
		names.add(val);
	}

	/**
	 * Decodes XML entities in a string (e.g., {@code &lt;} → {@code <}).
	 *
	 * @param raw the raw string potentially containing XML entities
	 * @return the decoded string
	 */
	private static String decode(String raw) {
		return XMLReferenceCollector.decodeXmlEntities(raw, 0, raw.length());
	}
}
