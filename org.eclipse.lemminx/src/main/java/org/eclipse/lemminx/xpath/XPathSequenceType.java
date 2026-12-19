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

import org.eclipse.lemminx.xpath.parser.XPathTokenType;

/**
 * Represents a SequenceType expression in XPath 3.0.
 *
 * <p>A SequenceType is either:</p>
 * <ul>
 *   <li>{@code empty-sequence()} — the type of the empty sequence, or</li>
 *   <li>{@code ItemType OccurrenceIndicator?} — an item type with an optional
 *       occurrence indicator ({@code ?}, {@code *}, or {@code +}).</li>
 * </ul>
 *
 * <p>When the type is not empty-sequence, the item type node is stored as the first
 * child of this node.</p>
 *
 * <p>Grammar (XPath 3.0 §2.5.4):</p>
 * <pre>
 * SequenceType       ::= ("empty-sequence" "(" ")")
 *                      | (ItemType OccurrenceIndicator?)
 * OccurrenceIndicator ::= "?" | "*" | "+"
 * </pre>
 *
 * <p>Use case: appears wherever a type must be named in an XPath expression —
 * {@code instance of T}, {@code treat as T}, {@code cast as T},
 * {@code castable as T}, {@code function(T) as T}, etc.</p>
 *
 * <p>Example ASTs:</p>
 * <pre>
 * "empty-sequence()" → XPathSequenceType(emptySequence=true)
 *
 * "xs:string?"       → XPathSequenceType(occurrence=?)
 *                        └─ XPathAtomicOrUnionType("xs", "string")
 *
 * "node()*"          → XPathSequenceType(occurrence=*)
 *                        └─ XPathKindTest(AnyKind)
 * </pre>
 *
 * @see XPathKindTest
 * @see XPathAtomicOrUnionType
 * @see XPathFunctionTest
 * @see XPathNodeType#SequenceType
 */
public class XPathSequenceType extends XPathNode {

	/** {@code true} if this represents {@code empty-sequence()}. */
	private final boolean emptySequence;

	/**
	 * Absolute offset of the occurrence indicator token ({@code ?}, {@code *}, or
	 * {@code +}), or {@code -1} if none.
	 */
	private final int occurrenceIndicatorOffset;

	/**
	 * Token type of the occurrence indicator ({@link XPathTokenType#Question},
	 * {@link XPathTokenType#Star}, or {@link XPathTokenType#Plus}), or {@code null}
	 * if no indicator was present.
	 */
	private final XPathTokenType occurrenceIndicatorType;

	/**
	 * Creates a new SequenceType node.
	 *
	 * @param start                    the inclusive absolute start offset.
	 * @param end                      the exclusive absolute end offset.
	 * @param emptySequence            {@code true} for {@code empty-sequence()}.
	 * @param occurrenceIndicatorOffset absolute offset of the occurrence indicator, or {@code -1}.
	 * @param occurrenceIndicatorType   the occurrence indicator token type, or {@code null}.
	 */
	public XPathSequenceType(int start, int end,
			boolean emptySequence,
			int occurrenceIndicatorOffset,
			XPathTokenType occurrenceIndicatorType) {
		super(start, end);
		this.emptySequence = emptySequence;
		this.occurrenceIndicatorOffset = occurrenceIndicatorOffset;
		this.occurrenceIndicatorType = occurrenceIndicatorType;
		setClosed(true);
	}

	@Override
	public XPathNodeType getNodeType() {
		return XPathNodeType.SequenceType;
	}

	/**
	 * Returns {@code true} if this sequence type is {@code empty-sequence()}.
	 *
	 * @return {@code true} for the empty sequence type.
	 */
	public boolean isEmptySequence() {
		return emptySequence;
	}

	/**
	 * Returns the item type node — the first child of this node — or {@code null} if
	 * this is an {@code empty-sequence()} type.
	 *
	 * @return the item type node, or {@code null}.
	 */
	public XPathNode getItemType() {
		if (emptySequence || !hasChildren()) {
			return null;
		}
		return getChildren().get(0);
	}

	/**
	 * Returns {@code true} if an occurrence indicator ({@code ?}, {@code *}, or
	 * {@code +}) is present.
	 *
	 * @return {@code true} if an occurrence indicator was parsed.
	 */
	public boolean hasOccurrenceIndicator() {
		return occurrenceIndicatorOffset != -1;
	}

	/**
	 * Returns the absolute offset of the occurrence indicator token, or {@code -1}
	 * if none.
	 *
	 * @return the occurrence indicator offset.
	 */
	public int getOccurrenceIndicatorOffset() {
		return occurrenceIndicatorOffset;
	}

	/**
	 * Returns the token type of the occurrence indicator:
	 * {@link XPathTokenType#Question} for {@code ?},
	 * {@link XPathTokenType#Star} for {@code *}, or
	 * {@link XPathTokenType#Plus} for {@code +}.
	 * Returns {@code null} if no indicator was present.
	 *
	 * @return the occurrence indicator type, or {@code null}.
	 */
	public XPathTokenType getOccurrenceIndicatorType() {
		return occurrenceIndicatorType;
	}
}
