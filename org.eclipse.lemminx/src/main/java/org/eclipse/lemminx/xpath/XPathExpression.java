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
import java.util.List;

/**
 * Root node of a parsed XPath 3.0 expression.
 *
 * <p>An XPath expression lives inside an XML attribute value (for example,
 * {@code assert/@test} or {@code xsl:value-of/@select}). This node wraps a single
 * expression and records parser errors that occurred during fault-tolerant parsing.</p>
 *
 * <p>The start offset is the <em>absolute</em> position of the first character of the
 * XPath expression within the containing XML document. All child node offsets are also
 * absolute, so they can be mapped directly to LSP positions without additional
 * arithmetic.</p>
 *
 * <p>Use case: produced by
 * {@link org.eclipse.lemminx.xpath.parser.XPathParser#parse(CharSequence, int)}
 * on demand when a language feature (completion, hover, diagnostics) needs to inspect
 * the structure of an XPath expression embedded in an XML attribute value. The
 * expression is <em>not</em> parsed eagerly during XML loading.</p>
 *
 * <p>Example: for the XML attribute {@code test="xs:string?"} where the expression
 * starts at absolute offset 42:</p>
 * <pre>
 * XPathExpression (start=42, end=53)
 *   └─ XPathSequenceType (start=42, end=53, occurrence='?')
 *       └─ XPathAtomicOrUnionType (start=42, end=51, prefix="xs", local="string")
 * </pre>
 *
 * @see org.eclipse.lemminx.xpath.parser.XPathParser
 * @see XPathNode
 */
public class XPathExpression extends XPathNode {

	/** The source text of the XPath expression. */
	private final CharSequence source;

	/** Parser errors collected during fault-tolerant parsing. */
	private final List<XPathError> errors;

	/**
	 * Creates a new XPath expression root node.
	 *
	 * @param source        the XPath expression text.
	 * @param startOffset   the absolute offset in the containing XML document where the
	 *                      expression begins.
	 */
	public XPathExpression(CharSequence source, int startOffset) {
		super(startOffset, startOffset + source.length());
		this.source = source;
		this.errors = new ArrayList<>();
		setClosed(true);
	}

	@Override
	public XPathExpression getOwnerDocument() {
		return this;
	}

	@Override
	public XPathNodeType getNodeType() {
		return XPathNodeType.Expression;
	}

	/**
	 * Returns the XPath expression source text.
	 *
	 * @return the source text.
	 */
	public CharSequence getSource() {
		return source;
	}

	/**
	 * Extracts a substring from the source text using absolute document offsets.
	 *
	 * @param start the absolute inclusive start offset.
	 * @param end   the absolute exclusive end offset.
	 * @return the extracted text.
	 */
	public String getText(int start, int end) {
		int relStart = start - getStart();
		int relEnd = end - getStart();
		return source.subSequence(relStart, relEnd).toString();
	}

	/**
	 * Records a parser error in this expression.
	 *
	 * @param message the human-readable error message.
	 * @param start   the inclusive absolute start offset of the error range.
	 * @param end     the exclusive absolute end offset of the error range.
	 */
	public void addError(String message, int start, int end) {
		errors.add(new XPathError(message, start, end));
	}

	/**
	 * Returns the list of parser errors collected during parsing.
	 *
	 * @return the errors (may be empty, never {@code null}).
	 */
	public List<XPathError> getErrors() {
		return errors;
	}

	/**
	 * Finds the deepest node in the tree that contains the given absolute offset,
	 * starting from the expression root.
	 *
	 * @param offset the absolute character offset to look up.
	 * @return the deepest node containing the offset.
	 */
	public XPathNode findNodeAt(int offset) {
		return super.findNodeAt(offset);
	}

	/**
	 * A parser error with a message and a source range.
	 *
	 * <p>Use case: converted into LSP {@code Diagnostic} entries by the XPath
	 * validator.</p>
	 */
	public static class XPathError {

		private final String message;
		private final int start;
		private final int end;

		/**
		 * Creates a new parser error.
		 *
		 * @param message the error message.
		 * @param start   the inclusive absolute start offset.
		 * @param end     the exclusive absolute end offset.
		 */
		public XPathError(String message, int start, int end) {
			this.message = message;
			this.start = start;
			this.end = end;
		}

		/**
		 * Returns the error message.
		 *
		 * @return the message.
		 */
		public String getMessage() {
			return message;
		}

		/**
		 * Returns the inclusive absolute start offset of the error range.
		 *
		 * @return the start offset.
		 */
		public int getStart() {
			return start;
		}

		/**
		 * Returns the exclusive absolute end offset of the error range.
		 *
		 * @return the end offset.
		 */
		public int getEnd() {
			return end;
		}
	}
}
