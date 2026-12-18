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
 * Represents an atomic or union type reference in an XPath 3.0 expression — an
 * EQName used as a type name, such as {@code xs:string}, {@code xs:integer}, or
 * an unprefixed name like {@code myType}.
 *
 * <p>The name parts are stored as absolute offsets into the containing XML document
 * and extracted on demand via {@link #getPrefix()}, {@link #getLocalName()}, and
 * {@link #getName()} to avoid allocating strings during parsing.</p>
 *
 * <p>Use case: appears as the item type inside an {@link XPathSequenceType} when the
 * type is not a kind test or function test.</p>
 *
 * <p>Grammar (XPath 3.0 §2.5.4):</p>
 * <pre>
 * AtomicOrUnionType ::= EQName
 * EQName            ::= QName | URIQualifiedName
 * QName             ::= (NCName ":")? NCName
 * </pre>
 *
 * <p>Example: for the sequence type {@code xs:string?} the item type node covers
 * the text {@code xs:string}, with prefix {@code "xs"} and local name
 * {@code "string"}.</p>
 *
 * @see XPathSequenceType
 * @see XPathNodeType#AtomicOrUnionType
 */
public class XPathAtomicOrUnionType extends XPathNode {

	private static final int NO_VALUE = -1;

	/** Absolute start offset of the namespace prefix, or {@link #NO_VALUE} if unprefixed. */
	private final int prefixStart;

	/** Absolute end offset of the namespace prefix, or {@link #NO_VALUE} if unprefixed. */
	private final int prefixEnd;

	/** Absolute start offset of the local part of the name. */
	private final int localStart;

	/** Absolute end offset of the local part of the name. */
	private final int localEnd;

	/**
	 * Creates an atomic or union type node.
	 *
	 * @param start       the inclusive absolute start offset of the whole name.
	 * @param end         the exclusive absolute end offset of the whole name.
	 * @param prefixStart the absolute start offset of the prefix, or {@code -1} if none.
	 * @param prefixEnd   the absolute end offset of the prefix, or {@code -1} if none.
	 * @param localStart  the absolute start offset of the local name.
	 * @param localEnd    the absolute end offset of the local name.
	 */
	public XPathAtomicOrUnionType(int start, int end,
			int prefixStart, int prefixEnd,
			int localStart, int localEnd) {
		super(start, end);
		this.prefixStart = prefixStart;
		this.prefixEnd = prefixEnd;
		this.localStart = localStart;
		this.localEnd = localEnd;
	}

	@Override
	public XPathNodeType getNodeType() {
		return XPathNodeType.AtomicOrUnionType;
	}

	/**
	 * Returns the namespace prefix, or {@code null} if the name is unprefixed.
	 *
	 * <p>Example: {@code "xs"} for {@code xs:string}.</p>
	 *
	 * @return the prefix string, or {@code null}.
	 */
	public String getPrefix() {
		if (prefixStart == NO_VALUE) {
			return null;
		}
		XPathExpression doc = getOwnerDocument();
		if (doc == null) {
			return null;
		}
		return doc.getText(prefixStart, prefixEnd);
	}

	/**
	 * Returns the local part of the name.
	 *
	 * <p>Example: {@code "string"} for {@code xs:string}.</p>
	 *
	 * @return the local name.
	 */
	public String getLocalName() {
		XPathExpression doc = getOwnerDocument();
		if (doc == null) {
			return null;
		}
		return doc.getText(localStart, localEnd);
	}

	/**
	 * Returns the full name: {@code "prefix:local"} if prefixed, or just
	 * {@code "local"} if unprefixed.
	 *
	 * <p>Example: {@code "xs:string"} or {@code "myType"}.</p>
	 *
	 * @return the full name string.
	 */
	public String getName() {
		String local = getLocalName();
		if (local == null) {
			return null;
		}
		String prefix = getPrefix();
		if (prefix == null) {
			return local;
		}
		return prefix + ":" + local;
	}

	/**
	 * Returns whether this type name has a namespace prefix.
	 *
	 * @return {@code true} if a prefix is present.
	 */
	public boolean hasPrefix() {
		return prefixStart != NO_VALUE;
	}

	/**
	 * Returns the absolute start offset of the prefix, or {@code -1} if none.
	 *
	 * @return the prefix start offset.
	 */
	public int getPrefixStart() {
		return prefixStart;
	}

	/**
	 * Returns the absolute end offset of the prefix, or {@code -1} if none.
	 *
	 * @return the prefix end offset.
	 */
	public int getPrefixEnd() {
		return prefixEnd;
	}

	/**
	 * Returns the absolute start offset of the local name.
	 *
	 * @return the local name start offset.
	 */
	public int getLocalStart() {
		return localStart;
	}

	/**
	 * Returns the absolute end offset of the local name.
	 *
	 * @return the local name end offset.
	 */
	public int getLocalEnd() {
		return localEnd;
	}
}
