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
 * Enumerates the token types produced by {@link XPathScanner} when scanning
 * XPath 3.0 expressions.
 *
 * <p>Use case: consumed by all XPath language features (semantic tokens,
 * completion, hover, diagnostics) to analyze the structure of an XPath
 * expression without building a full parse tree.</p>
 *
 * <p>Example — the XPath expression {@code child::element[1]} produces:</p>
 * <pre>
 * KeywordChild   "child"
 * ColonColon     "::"
 * KeywordElement "element"
 * OpenBracket    "["
 * IntegerLiteral "1"
 * CloseBracket   "]"
 * EOS
 * </pre>
 *
 * @see XPathScanner
 * @see XPathKeywords
 */
public enum XPathTokenType {

	// -------------------- Control --------------------

	/** End of stream — returned when the scanner has consumed all input. */
	EOS,

	/**
	 * Whitespace: spaces, tabs, newlines, carriage returns, form feeds.
	 * Emitted as tokens (not silently skipped) so that formatters and
	 * semantic-token providers can inspect and adjust them.
	 *
	 * <p>Example: the space in {@code a + b} produces a {@code Whitespace} token.</p>
	 */
	Whitespace,

	/**
	 * An unknown or unrecognized character. Produced for characters that do
	 * not match any XPath 3.0 syntax rule.
	 *
	 * <p>Example: {@code ~} produces {@code Unknown}.</p>
	 */
	Unknown,

	// -------------------- Literals --------------------

	/**
	 * An integer numeric literal: one or more decimal digits.
	 *
	 * <p>Examples: {@code 0}, {@code 42}, {@code 100}.</p>
	 */
	IntegerLiteral,

	/**
	 * A decimal numeric literal: digits with a decimal point.
	 *
	 * <p>Examples: {@code 3.14}, {@code .5}, {@code 1.}.</p>
	 */
	DecimalLiteral,

	/**
	 * A double (floating-point) numeric literal: integer or decimal followed
	 * by an exponent ({@code e} or {@code E}).
	 *
	 * <p>Examples: {@code 1e5}, {@code 1.5e-3}, {@code 2.0E+10}.</p>
	 */
	DoubleLiteral,

	/**
	 * A quoted string literal, delimited by single or double quotes.
	 *
	 * <p>Examples: {@code "hello"}, {@code 'world'}, {@code "it's fine"}.</p>
	 */
	StringLiteral,

	// -------------------- Comments --------------------

	/**
	 * An XPath comment: {@code (: ... :)}.
	 *
	 * <p>XPath 3.0 comments can be nested: {@code (: outer (: inner :) outer :)}.
	 * The scanner tracks nesting depth and emits the entire nested comment as a
	 * single {@code Comment} token.</p>
	 *
	 * <p>Example: {@code (: select all items :)} produces a single {@code Comment}.</p>
	 */
	Comment,

	// -------------------- Name tokens --------------------

	/**
	 * A name that is not a recognized XPath keyword.
	 *
	 * <p>Use case: element names, function names, variable names, namespace prefixes,
	 * and any other identifier. Names may contain hyphens (e.g. {@code my-function}
	 * is a valid NCName per the XML spec).</p>
	 *
	 * <p>Examples: {@code foo}, {@code myVar}, {@code my-element}, {@code fn}, {@code xs}.</p>
	 */
	NCName,

	// -------------------- Path operators --------------------

	/**
	 * The path separator: {@code /}.
	 *
	 * <p>Use case: separates steps in a path expression, or starts an absolute path.
	 * Example: {@code /root/child} — first {@code /} is an absolute-path start.</p>
	 */
	Slash,

	/**
	 * The abbreviated descendant step: {@code //}.
	 *
	 * <p>Equivalent to {@code /descendant-or-self::node()/} in full syntax.
	 * Example: {@code //element} selects all {@code element} descendants.</p>
	 */
	SlashSlash,

	// -------------------- Step shortcuts --------------------

	/**
	 * The context-item expression: {@code .}.
	 *
	 * <p>Refers to the context item. Example: {@code ./child} — select
	 * children of the context node.</p>
	 */
	Dot,

	/**
	 * The parent-node shortcut: {@code ..}.
	 *
	 * <p>Equivalent to {@code parent::node()}. Example: {@code ../sibling}.</p>
	 */
	DotDot,

	// -------------------- Name operators --------------------

	/**
	 * The attribute-axis shortcut: {@code @}.
	 *
	 * <p>Equivalent to {@code attribute::} in full syntax.
	 * Example: {@code @id} selects the {@code id} attribute.</p>
	 */
	At,

	/**
	 * The axis separator: {@code ::}.
	 *
	 * <p>Separates an axis name from its node test.
	 * Example: {@code child::element}.</p>
	 */
	ColonColon,

	/**
	 * The namespace separator: {@code :}.
	 *
	 * <p>Separates the namespace prefix from the local name in a QName.
	 * Example: {@code xs:string}, {@code fn:count}.</p>
	 */
	Colon,

	/**
	 * The function-reference arity separator: {@code #}.
	 *
	 * <p>Used in named function references: {@code fn:count#1}.
	 * Example: {@code fn:count#1} refers to {@code fn:count} with 1 argument.</p>
	 */
	Hash,

	/**
	 * The variable-reference prefix: {@code $}.
	 *
	 * <p>Introduces a variable reference. Example: {@code $x}, {@code $items}.</p>
	 */
	Dollar,

	// -------------------- Arithmetic operators --------------------

	/**
	 * The addition operator: {@code +}.
	 *
	 * <p>Example: {@code $x + 1}.</p>
	 */
	Plus,

	/**
	 * The subtraction or negation operator: {@code -}.
	 *
	 * <p>Examples: {@code $x - 1} (binary subtraction), {@code -$x} (unary negation).</p>
	 */
	Minus,

	/**
	 * The multiplication operator or wildcard name test: {@code *}.
	 *
	 * <p>Examples: {@code $x * 2} (multiplication), {@code *} in a path (wildcard),
	 * {@code fn:*} (wildcard local name).</p>
	 */
	Star,

	// -------------------- Comparison operators --------------------

	/**
	 * The value equality operator: {@code =}.
	 *
	 * <p>Example: {@code @id = 'foo'}.</p>
	 */
	Equals,

	/**
	 * The value inequality operator: {@code !=}.
	 *
	 * <p>Example: {@code @type != 'bar'}.</p>
	 */
	NotEquals,

	/**
	 * The less-than comparison operator: {@code <}.
	 *
	 * <p>Example: {@code @count < 10}.</p>
	 */
	LessThan,

	/**
	 * The less-than-or-equal comparison operator: {@code <=}.
	 *
	 * <p>Example: {@code @count <= 10}.</p>
	 */
	LessThanOrEquals,

	/**
	 * The greater-than comparison operator: {@code >}.
	 *
	 * <p>Example: {@code @count > 0}.</p>
	 */
	GreaterThan,

	/**
	 * The greater-than-or-equal comparison operator: {@code >=}.
	 *
	 * <p>Example: {@code @count >= 1}.</p>
	 */
	GreaterThanOrEquals,

	/**
	 * The document-order less-than node comparison: {@code <<}.
	 *
	 * <p>Example: {@code $a << $b} — true if {@code $a} precedes {@code $b} in document order.</p>
	 */
	LessLess,

	/**
	 * The document-order greater-than node comparison: {@code >>}.
	 *
	 * <p>Example: {@code $a >> $b} — true if {@code $a} follows {@code $b} in document order.</p>
	 */
	GreaterGreater,

	// -------------------- Set and string operators --------------------

	/**
	 * The union operator: {@code |}.
	 *
	 * <p>Returns the union of two node sets.
	 * Example: {@code a | b} — nodes that are in either set.</p>
	 */
	Pipe,

	/**
	 * The string concatenation operator: {@code ||}.
	 *
	 * <p>Introduced in XPath 3.0.
	 * Example: {@code "Hello" || " " || "World"}.</p>
	 */
	PipePipe,

	// -------------------- Other operators --------------------

	/**
	 * The optional-occurrence indicator or map-lookup operator: {@code ?}.
	 *
	 * <p>Use cases: in a {@code SequenceType}, {@code ?} means zero-or-one occurrence
	 * (e.g. {@code element()?}); in XPath 3.1 map lookup, {@code map?key}.</p>
	 */
	Question,

	/**
	 * The simple-map operator: {@code !}.
	 *
	 * <p>Introduced in XPath 3.0. Applies an expression to each item in a sequence.
	 * Example: {@code //book ! string(@isbn)}.</p>
	 */
	Exclamation,

	/**
	 * The arrow operator: {@code =>}.
	 *
	 * <p>Introduced in XPath 3.1. Passes the left-hand value as the first argument
	 * to the right-hand function.
	 * Example: {@code $str => upper-case() => normalize-space()}.</p>
	 */
	Arrow,

	/**
	 * The comma separator: {@code ,}.
	 *
	 * <p>Use cases: separates items in a sequence constructor, function arguments,
	 * or SequenceType parameter lists.
	 * Example: {@code (1, 2, 3)}, {@code fn:concat("a", "b")}.</p>
	 */
	Comma,

	/**
	 * The semicolon: {@code ;}.
	 *
	 * <p>Not part of XPath 3.0 syntax, but emitted to support error recovery when
	 * semicolons appear in malformed expressions.</p>
	 */
	Semicolon,

	// -------------------- Delimiters --------------------

	/**
	 * Opening parenthesis: {@code (}.
	 *
	 * <p>Use cases: grouping, function calls, kind-test arguments, XPath 3.0
	 * parenthesized item types. Example: {@code fn:count(items)}, {@code (a or b)}.</p>
	 */
	OpenParen,

	/**
	 * Closing parenthesis: {@code )}.
	 */
	CloseParen,

	/**
	 * Opening bracket: {@code [}.
	 *
	 * <p>Introduces a predicate. Example: {@code element[@id='x']}.</p>
	 */
	OpenBracket,

	/**
	 * Closing bracket: {@code ]}.
	 */
	CloseBracket,

	/**
	 * Opening brace: {@code {}.
	 *
	 * <p>Use case: in XPath 3.0, used for inline function bodies and map constructors.
	 * Example: {@code map{"key": "value"}}.</p>
	 */
	OpenBrace,

	/**
	 * Closing brace: {@code }}.
	 */
	CloseBrace,

	// -------------------- Kind-test keywords --------------------

	/**
	 * The {@code node} keyword — matches any kind of node.
	 *
	 * <p>Example: {@code ancestor-or-self::node()}.</p>
	 */
	KeywordNode,

	/**
	 * The {@code element} keyword — matches element nodes; also used as an axis
	 * name in abbreviated steps.
	 *
	 * <p>Example: {@code element(book)}, {@code child::element(book)}.</p>
	 */
	KeywordElement,

	/**
	 * The {@code attribute} keyword — matches attribute nodes; also an axis name.
	 *
	 * <p>Example: {@code attribute(id, xs:string)}, {@code attribute::id}.</p>
	 */
	KeywordAttribute,

	/**
	 * The {@code document-node} keyword — matches document nodes.
	 *
	 * <p>Example: {@code document-node(element(root))}.</p>
	 */
	KeywordDocumentNode,

	/**
	 * The {@code schema-element} keyword — matches elements declared in the schema.
	 *
	 * <p>Example: {@code schema-element(book)}.</p>
	 */
	KeywordSchemaElement,

	/**
	 * The {@code schema-attribute} keyword — matches attributes declared in the schema.
	 *
	 * <p>Example: {@code schema-attribute(id)}.</p>
	 */
	KeywordSchemaAttribute,

	/**
	 * The {@code processing-instruction} keyword — matches PI nodes.
	 *
	 * <p>Example: {@code processing-instruction('xml-stylesheet')}.</p>
	 */
	KeywordProcessingInstruction,

	/**
	 * The {@code comment} keyword — matches comment nodes.
	 *
	 * <p>Example: {@code comment()}.</p>
	 */
	KeywordComment,

	/**
	 * The {@code text} keyword — matches text nodes.
	 *
	 * <p>Example: {@code text()}, {@code child::text()}.</p>
	 */
	KeywordText,

	/**
	 * The {@code namespace-node} keyword — matches namespace nodes.
	 *
	 * <p>Example: {@code namespace-node()}.</p>
	 */
	KeywordNamespaceNode,

	/**
	 * The {@code item} keyword — matches any single item (node or atomic value).
	 *
	 * <p>Use case: in SequenceType, {@code item()} is the most general item type.
	 * Example: {@code function($a as item()) as item()}.</p>
	 */
	KeywordItem,

	/**
	 * The {@code empty-sequence} keyword — denotes the empty sequence type.
	 *
	 * <p>Example: {@code empty-sequence()} in a function return type.</p>
	 */
	KeywordEmptySequence,

	/**
	 * The {@code function} keyword — matches function items; also starts
	 * typed function tests in SequenceType.
	 *
	 * <p>Examples: {@code function(*)}, {@code function(xs:integer) as xs:string}.</p>
	 */
	KeywordFunction,

	/**
	 * The {@code map} keyword — matches map items (XPath 3.1).
	 *
	 * <p>Example: {@code map(xs:string, item()*)}.</p>
	 */
	KeywordMap,

	/**
	 * The {@code array} keyword — matches array items (XPath 3.1).
	 *
	 * <p>Example: {@code array(item()*)}.</p>
	 */
	KeywordArray,

	// -------------------- Axis keywords --------------------

	/**
	 * The {@code ancestor} axis — selects all ancestor nodes.
	 *
	 * <p>Example: {@code ancestor::section}.</p>
	 */
	KeywordAncestor,

	/**
	 * The {@code ancestor-or-self} axis — selects the context node and all ancestors.
	 *
	 * <p>Example: {@code ancestor-or-self::node()}.</p>
	 */
	KeywordAncestorOrSelf,

	/**
	 * The {@code child} axis — selects child nodes (the default axis).
	 *
	 * <p>Example: {@code child::element}.</p>
	 */
	KeywordChild,

	/**
	 * The {@code descendant} axis — selects all descendant nodes.
	 *
	 * <p>Example: {@code descendant::text()}.</p>
	 */
	KeywordDescendant,

	/**
	 * The {@code descendant-or-self} axis — selects the context node and all descendants.
	 *
	 * <p>Example: {@code descendant-or-self::element}.</p>
	 */
	KeywordDescendantOrSelf,

	/**
	 * The {@code following} axis — selects nodes that follow the context node in document order.
	 *
	 * <p>Example: {@code following::section}.</p>
	 */
	KeywordFollowing,

	/**
	 * The {@code following-sibling} axis — selects following sibling nodes.
	 *
	 * <p>Example: {@code following-sibling::item}.</p>
	 */
	KeywordFollowingSibling,

	/**
	 * The {@code namespace} axis — selects namespace nodes.
	 *
	 * <p>Example: {@code namespace::xs}.</p>
	 */
	KeywordNamespace,

	/**
	 * The {@code parent} axis — selects the parent node.
	 *
	 * <p>Example: {@code parent::section}.</p>
	 */
	KeywordParent,

	/**
	 * The {@code preceding} axis — selects nodes that precede the context node in document order.
	 *
	 * <p>Example: {@code preceding::note}.</p>
	 */
	KeywordPreceding,

	/**
	 * The {@code preceding-sibling} axis — selects preceding sibling nodes.
	 *
	 * <p>Example: {@code preceding-sibling::item}.</p>
	 */
	KeywordPrecedingSibling,

	/**
	 * The {@code self} axis — selects the context node itself.
	 *
	 * <p>Example: {@code self::element}.</p>
	 */
	KeywordSelf,

	// -------------------- Expression keywords --------------------

	/**
	 * The {@code for} keyword — starts a for expression.
	 *
	 * <p>Example: {@code for $x in //item return $x/name}.</p>
	 */
	KeywordFor,

	/**
	 * The {@code let} keyword — starts a let expression.
	 *
	 * <p>Example: {@code let $x := //item return count($x)}.</p>
	 */
	KeywordLet,

	/**
	 * The {@code in} keyword — separates the variable from the sequence in
	 * for and quantified expressions.
	 *
	 * <p>Example: {@code for $x in //item}.</p>
	 */
	KeywordIn,

	/**
	 * The {@code return} keyword — introduces the result expression of a for expression.
	 *
	 * <p>Example: {@code for $x in //item return string($x)}.</p>
	 */
	KeywordReturn,

	/**
	 * The {@code every} keyword — starts a universal quantified expression.
	 *
	 * <p>Example: {@code every $x in //item satisfies $x > 0}.</p>
	 */
	KeywordEvery,

	/**
	 * The {@code some} keyword — starts an existential quantified expression.
	 *
	 * <p>Example: {@code some $x in //item satisfies $x = 'found'}.</p>
	 */
	KeywordSome,

	/**
	 * The {@code satisfies} keyword — introduces the test expression in a quantified expression.
	 *
	 * <p>Example: {@code some $x in //item satisfies $x > 0}.</p>
	 */
	KeywordSatisfies,

	/**
	 * The {@code if} keyword — starts a conditional expression.
	 *
	 * <p>Example: {@code if (@type = 'A') then 'yes' else 'no'}.</p>
	 */
	KeywordIf,

	/**
	 * The {@code then} keyword — introduces the then-branch of an if expression.
	 *
	 * <p>Example: {@code if (condition) then trueExpr else falseExpr}.</p>
	 */
	KeywordThen,

	/**
	 * The {@code else} keyword — introduces the else-branch of an if expression.
	 *
	 * <p>Example: {@code if (condition) then trueExpr else falseExpr}.</p>
	 */
	KeywordElse,

	/**
	 * The {@code and} keyword — logical conjunction operator.
	 *
	 * <p>Example: {@code @a and @b}.</p>
	 */
	KeywordAnd,

	/**
	 * The {@code or} keyword — logical disjunction operator.
	 *
	 * <p>Example: {@code @a or @b}.</p>
	 */
	KeywordOr,

	/**
	 * The {@code div} keyword — arithmetic division operator.
	 *
	 * <p>Example: {@code 10 div 3} evaluates to {@code 3.333...}.</p>
	 */
	KeywordDiv,

	/**
	 * The {@code idiv} keyword — integer division operator.
	 *
	 * <p>Example: {@code 10 idiv 3} evaluates to {@code 3}.</p>
	 */
	KeywordIDiv,

	/**
	 * The {@code mod} keyword — modulo operator.
	 *
	 * <p>Example: {@code 10 mod 3} evaluates to {@code 1}.</p>
	 */
	KeywordMod,

	/**
	 * The {@code union} keyword — set union operator (synonym for {@code |}).
	 *
	 * <p>Example: {@code //a union //b}.</p>
	 */
	KeywordUnion,

	/**
	 * The {@code intersect} keyword — set intersection operator.
	 *
	 * <p>Example: {@code //a intersect //b}.</p>
	 */
	KeywordIntersect,

	/**
	 * The {@code except} keyword — set difference operator.
	 *
	 * <p>Example: {@code //a except //b}.</p>
	 */
	KeywordExcept,

	/**
	 * The {@code instance} keyword — first word of the {@code instance of} operator.
	 *
	 * <p>Example: {@code $x instance of xs:integer}.</p>
	 */
	KeywordInstance,

	/**
	 * The {@code of} keyword — second word of {@code instance of}.
	 *
	 * <p>Example: {@code $x instance of element()}.</p>
	 */
	KeywordOf,

	/**
	 * The {@code treat} keyword — first word of the {@code treat as} assertion.
	 *
	 * <p>Example: {@code $x treat as xs:integer}.</p>
	 */
	KeywordTreat,

	/**
	 * The {@code as} keyword — used in {@code treat as}, {@code cast as},
	 * {@code castable as}, and typed function test return types.
	 *
	 * <p>Example: {@code cast as xs:date}.</p>
	 */
	KeywordAs,

	/**
	 * The {@code castable} keyword — first word of the {@code castable as} type test.
	 *
	 * <p>Example: {@code $x castable as xs:integer}.</p>
	 */
	KeywordCastable,

	/**
	 * The {@code cast} keyword — first word of the {@code cast as} type conversion.
	 *
	 * <p>Example: {@code $str cast as xs:integer}.</p>
	 */
	KeywordCast,

	/**
	 * The {@code is} keyword — node identity comparison operator.
	 *
	 * <p>Example: {@code $a is $b} — true if {@code $a} and {@code $b} are the same node.</p>
	 */
	KeywordIs
}
