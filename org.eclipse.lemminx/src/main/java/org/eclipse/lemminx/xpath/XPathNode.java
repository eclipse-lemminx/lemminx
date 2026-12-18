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
 * Base class for all nodes in the XPath 3.0 abstract syntax tree.
 *
 * <p>Each node represents a span of text in the source expression, defined by a
 * start offset (inclusive) and an end offset (exclusive). Offsets are
 * <em>absolute</em>: they refer to positions in the containing XML document, not
 * relative to the start of the XPath expression. This matches the offset model of
 * {@link org.eclipse.lemminx.dom.DOMNode} so that LSP position calculations work
 * directly on the parsed XPath AST.</p>
 *
 * <p>Nodes form a tree via parent–child relationships: the root is always an
 * {@link XPathExpression}, and children are specific constructs like
 * {@link XPathKindTest}, {@link XPathAtomicOrUnionType}, etc.</p>
 *
 * <p>Use case: produced by
 * {@link org.eclipse.lemminx.xpath.parser.XPathParser} when a language
 * feature (completion, hover, diagnostics) needs to inspect the structure of an XPath
 * expression embedded in an XML attribute value. The parser is called lazily — only
 * when a feature needs the AST — not during XML document loading.</p>
 *
 * <p>Example AST for {@code xs:string?}:</p>
 * <pre>
 * XPathExpression
 *   └─ XPathSequenceType (occurrenceIndicator='?')
 *       └─ XPathAtomicOrUnionType (prefix="xs", local="string")
 * </pre>
 *
 * @see XPathExpression
 * @see XPathNodeType
 */
public abstract class XPathNode {

	/** Inclusive start offset of this node in the containing XML document. */
	private int start;

	/** Exclusive end offset of this node in the containing XML document. */
	private int end;

	/** Parent node in the AST, or {@code null} for the root {@link XPathExpression}. */
	private XPathNode parent;

	/** Child nodes, lazily initialized on first {@link #addChild(XPathNode)} call. */
	private List<XPathNode> children;

	/** Whether this node has been properly closed by the parser. */
	private boolean closed;

	/**
	 * Creates a new node spanning the given absolute document offsets.
	 *
	 * @param start the inclusive start offset.
	 * @param end   the exclusive end offset.
	 */
	public XPathNode(int start, int end) {
		this.start = start;
		this.end = end;
	}

	/**
	 * Returns the inclusive start offset of this node in the containing XML document.
	 *
	 * @return the start offset.
	 */
	public int getStart() {
		return start;
	}

	/**
	 * Sets the inclusive start offset of this node.
	 *
	 * @param start the new start offset.
	 */
	public void setStart(int start) {
		this.start = start;
	}

	/**
	 * Returns the exclusive end offset of this node in the containing XML document.
	 *
	 * @return the end offset.
	 */
	public int getEnd() {
		return end;
	}

	/**
	 * Sets the exclusive end offset of this node. Called by the parser when the
	 * node's extent is fully determined.
	 *
	 * @param end the new end offset.
	 */
	public void setEnd(int end) {
		this.end = end;
	}

	/**
	 * Returns the parent node, or {@code null} for the root {@link XPathExpression}.
	 *
	 * @return the parent node.
	 */
	public XPathNode getParent() {
		return parent;
	}

	/**
	 * Adds a child node and sets its parent to this node.
	 *
	 * @param child the child node to add.
	 */
	public void addChild(XPathNode child) {
		if (children == null) {
			children = new ArrayList<>();
		}
		child.parent = this;
		children.add(child);
	}

	/**
	 * Returns the list of child nodes.
	 *
	 * @return the children (never {@code null}; returns an empty list if no children).
	 */
	public List<XPathNode> getChildren() {
		if (children == null) {
			return Collections.emptyList();
		}
		return children;
	}

	/**
	 * Returns whether this node has any child nodes.
	 *
	 * @return {@code true} if this node has at least one child.
	 */
	public boolean hasChildren() {
		return children != null && !children.isEmpty();
	}

	/**
	 * Returns whether this node has been properly closed by the parser (e.g. a
	 * matching closing parenthesis was found).
	 *
	 * @return {@code true} if the node is closed.
	 */
	public boolean isClosed() {
		return closed;
	}

	/**
	 * Sets whether this node is closed.
	 *
	 * @param closed {@code true} if a matching close token was found.
	 */
	public void setClosed(boolean closed) {
		this.closed = closed;
	}

	/**
	 * Walks up the parent chain to find the root {@link XPathExpression}.
	 *
	 * <p>Use case: AST nodes use this to access the source text for extracting
	 * names and literal values from stored offsets.</p>
	 *
	 * @return the owning {@link XPathExpression}, or {@code null} if not attached.
	 */
	public XPathExpression getOwnerDocument() {
		XPathNode node = this;
		while (node != null) {
			if (node instanceof XPathExpression) {
				return (XPathExpression) node;
			}
			node = node.parent;
		}
		return null;
	}

	/**
	 * Returns the source text spanned by this node.
	 *
	 * @return the text from {@link #getStart()} to {@link #getEnd()}, or
	 *         {@code null} if this node is not attached to a document.
	 */
	public String getText() {
		XPathExpression doc = getOwnerDocument();
		if (doc == null) {
			return null;
		}
		return doc.getText(start, end);
	}

	/**
	 * Finds the deepest node in the subtree that contains the given absolute offset.
	 *
	 * <p>Use case: used to determine which AST construct the cursor is inside,
	 * for context-sensitive features such as completion.</p>
	 *
	 * @param offset the absolute character offset to look up.
	 * @return the deepest node containing the offset (may be {@code this}).
	 */
	public XPathNode findNodeAt(int offset) {
		if (children != null) {
			for (XPathNode child : children) {
				if (child.start <= offset && offset < child.end) {
					return child.findNodeAt(offset);
				}
			}
		}
		return this;
	}

	/**
	 * Returns the node type discriminator for this node.
	 *
	 * @return the {@link XPathNodeType}.
	 */
	public abstract XPathNodeType getNodeType();
}
