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
package org.eclipse.lemminx.xpath.parser;

/**
 * Constants for XPath 3.0 keywords.
 *
 * <p>Use case: the scanner, parser, completions, hover, and semantic tokens
 * reference these constants instead of duplicating string literals.</p>
 *
 * @see XPathTokenType
 * @see XPathScanner
 */
public class XPathKeywords {

	// -------------------- Kind-test names --------------------

	/** {@code node} — matches any node. */
	public static final String NODE = "node";

	/** {@code element} — matches element nodes. */
	public static final String ELEMENT = "element";

	/** {@code attribute} — matches attribute nodes. */
	public static final String ATTRIBUTE = "attribute";

	/** {@code document-node} — matches document nodes. */
	public static final String DOCUMENT_NODE = "document-node";

	/** {@code schema-element} — matches elements declared in the schema. */
	public static final String SCHEMA_ELEMENT = "schema-element";

	/** {@code schema-attribute} — matches attributes declared in the schema. */
	public static final String SCHEMA_ATTRIBUTE = "schema-attribute";

	/** {@code processing-instruction} — matches processing-instruction nodes. */
	public static final String PROCESSING_INSTRUCTION = "processing-instruction";

	/** {@code comment} — matches comment nodes. */
	public static final String COMMENT = "comment";

	/** {@code text} — matches text nodes. */
	public static final String TEXT = "text";

	/** {@code namespace-node} — matches namespace nodes. */
	public static final String NAMESPACE_NODE = "namespace-node";

	/** {@code item} — matches any single item (node or atomic value). */
	public static final String ITEM = "item";

	/** {@code empty-sequence} — denotes the empty sequence type. */
	public static final String EMPTY_SEQUENCE = "empty-sequence";

	/** {@code function} — matches function items. */
	public static final String FUNCTION = "function";

	/** {@code map} — matches map items (XPath 3.1). */
	public static final String MAP = "map";

	/** {@code array} — matches array items (XPath 3.1). */
	public static final String ARRAY = "array";

	// -------------------- Axis names --------------------

	/** {@code ancestor} — the ancestor axis. */
	public static final String ANCESTOR = "ancestor";

	/** {@code ancestor-or-self} — the ancestor-or-self axis. */
	public static final String ANCESTOR_OR_SELF = "ancestor-or-self";

	/** {@code child} — the child axis (default axis). */
	public static final String CHILD = "child";

	/** {@code descendant} — the descendant axis. */
	public static final String DESCENDANT = "descendant";

	/** {@code descendant-or-self} — the descendant-or-self axis. */
	public static final String DESCENDANT_OR_SELF = "descendant-or-self";

	/** {@code following} — the following axis. */
	public static final String FOLLOWING = "following";

	/** {@code following-sibling} — the following-sibling axis. */
	public static final String FOLLOWING_SIBLING = "following-sibling";

	/** {@code namespace} — the namespace axis. */
	public static final String NAMESPACE = "namespace";

	/** {@code parent} — the parent axis. */
	public static final String PARENT = "parent";

	/** {@code preceding} — the preceding axis. */
	public static final String PRECEDING = "preceding";

	/** {@code preceding-sibling} — the preceding-sibling axis. */
	public static final String PRECEDING_SIBLING = "preceding-sibling";

	/** {@code self} — the self axis. */
	public static final String SELF = "self";

	// -------------------- Expression keywords --------------------

	/** {@code for} — starts a for expression. */
	public static final String FOR = "for";

	/** {@code let} — starts a let expression. */
	public static final String LET = "let";

	/** {@code in} — separates the range variable from the sequence in for/let/quantified expressions. */
	public static final String IN = "in";

	/** {@code return} — separates the binding from the return expression in a for expression. */
	public static final String RETURN = "return";

	/** {@code every} — starts an every quantified expression. */
	public static final String EVERY = "every";

	/** {@code some} — starts a some quantified expression. */
	public static final String SOME = "some";

	/** {@code satisfies} — separates the binding from the test in a quantified expression. */
	public static final String SATISFIES = "satisfies";

	/** {@code if} — starts a conditional expression. */
	public static final String IF = "if";

	/** {@code then} — separates the condition from the then-branch in an if expression. */
	public static final String THEN = "then";

	/** {@code else} — introduces the else-branch in an if expression. */
	public static final String ELSE = "else";

	/** {@code and} — logical and operator. */
	public static final String AND = "and";

	/** {@code or} — logical or operator. */
	public static final String OR = "or";

	/** {@code div} — arithmetic division operator. */
	public static final String DIV = "div";

	/** {@code idiv} — integer division operator. */
	public static final String IDIV = "idiv";

	/** {@code mod} — modulo operator. */
	public static final String MOD = "mod";

	/** {@code union} — set union operator (synonym for {@code |}). */
	public static final String UNION = "union";

	/** {@code intersect} — set intersection operator. */
	public static final String INTERSECT = "intersect";

	/** {@code except} — set difference operator. */
	public static final String EXCEPT = "except";

	/** {@code instance} — used in {@code instance of} type test. */
	public static final String INSTANCE = "instance";

	/** {@code of} — used in {@code instance of} and {@code treat as}. */
	public static final String OF = "of";

	/** {@code treat} — used in {@code treat as} type assertion. */
	public static final String TREAT = "treat";

	/** {@code as} — used in {@code treat as}, {@code cast as}, {@code castable as}, {@code function(...) as}. */
	public static final String AS = "as";

	/** {@code castable} — used in {@code castable as} type test. */
	public static final String CASTABLE = "castable";

	/** {@code cast} — used in {@code cast as} type conversion. */
	public static final String CAST = "cast";

	/** {@code is} — node identity comparison operator. */
	public static final String IS = "is";

	private XPathKeywords() {
	}
}
