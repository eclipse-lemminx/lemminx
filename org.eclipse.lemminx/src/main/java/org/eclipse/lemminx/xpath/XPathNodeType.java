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
 * Enumerates the node types in the XPath 3.0 abstract syntax tree.
 *
 * <p>Use case: used by {@link XPathNode#getNodeType()} to discriminate between
 * node kinds without requiring {@code instanceof} chains.</p>
 *
 * @see XPathNode
 */
public enum XPathNodeType {

	/** Root node of a parsed XPath expression. */
	Expression,

	// --- SequenceType ---

	/**
	 * A sequence type expression: either {@code empty-sequence()} or
	 * {@code ItemType OccurrenceIndicator?}.
	 */
	SequenceType,

	/** The empty sequence type: {@code empty-sequence()}. */
	EmptySequenceType,

	// --- ItemType variants ---

	/**
	 * Any kind test: {@code node()}, {@code element(...)}, {@code attribute(...)},
	 * {@code document-node(...)}, {@code text()}, {@code comment()},
	 * {@code namespace-node()}, {@code processing-instruction(...)},
	 * {@code schema-element(...)}, {@code schema-attribute(...)}, or
	 * {@code item()}.
	 */
	KindTest,

	/**
	 * An atomic or union type: an EQName used as a type reference, such as
	 * {@code xs:string} or {@code xs:integer}.
	 */
	AtomicOrUnionType,

	/**
	 * A function test: {@code function(*)} (any function) or
	 * {@code function(T1, T2) as T} (typed function).
	 */
	FunctionTest,

	/**
	 * A parenthesized item type: {@code (ItemType)}.
	 */
	ParenthesizedItemType,

	// --- General expressions ---

	/** A path expression: {@code /a/b/c} or {@code //element}. */
	PathExpr,

	/** A single step in a path expression: {@code axis::nodetest[predicate]}. */
	StepExpr,

	/** A function call: {@code fn:name(args...)}. */
	FunctionCall,

	/** A variable reference: {@code $varname}. */
	VarRef,

	/** A literal: a string, integer, decimal, or double value. */
	Literal,

	/** A binary operator expression: {@code a op b}. */
	BinaryExpr,

	/** An error placeholder node representing a parse failure. */
	Error
}
