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

/**
 * Represents a parenthesized item type: {@code "(" ItemType ")"}.
 *
 * <p>Grammar (XPath 3.0 §2.5.4):</p>
 * <pre>
 * ParenthesizedItemType ::= "(" ItemType ")"
 * </pre>
 *
 * <p>The wrapped item type is stored as the single child of this node.</p>
 *
 * <p>Use case: appears wherever an item type can be used, allowing extra
 * parentheses such as {@code (xs:string)?} to be distinguished from the
 * bare form {@code xs:string?}. The former has the occurrence indicator
 * on the outer sequence type, while the latter has it on the inner
 * sequence type.</p>
 *
 * @see XPathSequenceType
 * @see XPathNodeType#ParenthesizedItemType
 */
public class XPathParenthesizedItemType extends XPathNode {

	/** Absolute offset of the opening {@code (}, or {@code -1} if absent. */
	private final int openParenOffset;

	/** Absolute offset of the closing {@code )}, or {@code -1} if absent. */
	private final int closeParenOffset;

	/**
	 * Creates a new parenthesized item type node.
	 *
	 * @param start            the inclusive absolute start offset.
	 * @param end              the exclusive absolute end offset.
	 * @param openParenOffset  absolute offset of {@code (}, or {@code -1}.
	 * @param closeParenOffset absolute offset of {@code )}, or {@code -1}.
	 */
	public XPathParenthesizedItemType(int start, int end,
			int openParenOffset, int closeParenOffset) {
		super(start, end);
		this.openParenOffset = openParenOffset;
		this.closeParenOffset = closeParenOffset;
		setClosed(closeParenOffset != -1);
	}

	@Override
	public XPathNodeType getNodeType() {
		return XPathNodeType.ParenthesizedItemType;
	}

	/**
	 * Returns the wrapped item type (the single child of this node), or
	 * {@code null} if parsing failed.
	 *
	 * @return the item type node, or {@code null}.
	 */
	public XPathNode getItemType() {
		if (!hasChildren()) {
			return null;
		}
		return getChildren().get(0);
	}

	/**
	 * Returns the absolute offset of the opening parenthesis.
	 *
	 * @return the offset, or {@code -1} if absent (parse error).
	 */
	public int getOpenParenOffset() {
		return openParenOffset;
	}

	/**
	 * Returns the absolute offset of the closing parenthesis.
	 *
	 * @return the offset, or {@code -1} if absent (parse error).
	 */
	public int getCloseParenOffset() {
		return closeParenOffset;
	}
}
