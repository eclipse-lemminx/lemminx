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

/**
 * Represents a function test in an XPath 3.0 SequenceType expression.
 *
 * <p>A function test is either:</p>
 * <ul>
 *   <li>{@code function(*)} — the any-function test, matching any function item, or</li>
 *   <li>{@code function(T1, T2, ...) as T} — a typed function test, matching functions
 *       with specific parameter and result types.</li>
 * </ul>
 *
 * <p>For typed function tests, the parameter sequence types are stored as the first N
 * children and the result sequence type (if present, after {@code as}) is stored as
 * the last child. Use {@link #getParameterTypes()} and {@link #getResultType()} to
 * access them.</p>
 *
 * <p>Grammar (XPath 3.0 §2.5.4):</p>
 * <pre>
 * FunctionTest     ::= AnyFunctionTest | TypedFunctionTest
 * AnyFunctionTest  ::= "function" "(" "*" ")"
 * TypedFunctionTest ::= "function" "(" (SequenceType ("," SequenceType)*)? ")" "as" SequenceType
 * </pre>
 *
 * @see XPathSequenceType
 * @see XPathNodeType#FunctionTest
 */
public class XPathFunctionTest extends XPathNode {

	/** {@code true} if this is {@code function(*)} (the any-function test). */
	private final boolean wildcard;

	/** Absolute offset of the opening {@code (}, or {@code -1} if absent. */
	private final int openParenOffset;

	/** Absolute offset of the closing {@code )}, or {@code -1} if absent. */
	private final int closeParenOffset;

	/**
	 * Absolute offset of the {@code as} keyword in a typed function test, or
	 * {@code -1} if absent or wildcard.
	 */
	private final int asOffset;

	/**
	 * Parameter {@link XPathSequenceType} nodes (for typed function test), stored
	 * separately from children to allow fast access.
	 */
	private final List<XPathSequenceType> parameterTypes;

	/**
	 * Result {@link XPathSequenceType} (after {@code as}), or {@code null} if absent.
	 */
	private XPathSequenceType resultType;

	/**
	 * Creates a new function test node.
	 *
	 * @param start          the inclusive absolute start offset.
	 * @param end            the exclusive absolute end offset.
	 * @param wildcard       {@code true} for {@code function(*)}.
	 * @param openParenOffset absolute offset of {@code (}, or {@code -1}.
	 * @param closeParenOffset absolute offset of {@code )}, or {@code -1}.
	 * @param asOffset       absolute offset of {@code as}, or {@code -1}.
	 */
	public XPathFunctionTest(int start, int end, boolean wildcard,
			int openParenOffset, int closeParenOffset, int asOffset) {
		super(start, end);
		this.wildcard = wildcard;
		this.openParenOffset = openParenOffset;
		this.closeParenOffset = closeParenOffset;
		this.asOffset = asOffset;
		this.parameterTypes = wildcard ? Collections.emptyList() : new ArrayList<>();
		setClosed(closeParenOffset != -1);
	}

	@Override
	public XPathNodeType getNodeType() {
		return XPathNodeType.FunctionTest;
	}

	/**
	 * Returns {@code true} if this is the any-function test {@code function(*)}.
	 *
	 * @return {@code true} for a wildcard function test.
	 */
	public boolean isWildcard() {
		return wildcard;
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

	/**
	 * Returns the absolute offset of the {@code as} keyword in a typed function test.
	 *
	 * @return the offset, or {@code -1} if absent or wildcard.
	 */
	public int getAsOffset() {
		return asOffset;
	}

	/**
	 * Adds a parameter sequence type. Called by the parser for each parameter in
	 * a typed function test.
	 *
	 * @param paramType the parameter sequence type.
	 */
	public void addParameterType(XPathSequenceType paramType) {
		if (!wildcard) {
			parameterTypes.add(paramType);
			addChild(paramType);
		}
	}

	/**
	 * Sets the result sequence type (the type after {@code as}).
	 *
	 * @param resultType the result type.
	 */
	public void setResultType(XPathSequenceType resultType) {
		this.resultType = resultType;
		if (resultType != null) {
			addChild(resultType);
		}
	}

	/**
	 * Returns the parameter sequence types in declaration order.
	 *
	 * <p>Returns an empty list for {@code function(*)} (wildcard) and for
	 * {@code function() as T} (zero parameters).</p>
	 *
	 * @return the parameter types (never {@code null}).
	 */
	public List<XPathSequenceType> getParameterTypes() {
		return Collections.unmodifiableList(parameterTypes);
	}

	/**
	 * Returns the result sequence type (the type after {@code as}), or {@code null}
	 * if absent.
	 *
	 * @return the result type, or {@code null}.
	 */
	public XPathSequenceType getResultType() {
		return resultType;
	}

	/**
	 * Returns whether a result type is present (the {@code as T} clause).
	 *
	 * @return {@code true} if a result type was parsed.
	 */
	public boolean hasResultType() {
		return resultType != null;
	}
}
