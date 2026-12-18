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
package org.eclipse.lemminx.xpath.services;

import static org.eclipse.lemminx.xpath.XPathAssert.assertHover;
import static org.eclipse.lemminx.xpath.XPathAssert.assertNoHover;

import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.xpath.XPathAssert;
import org.junit.jupiter.api.Test;
import static org.eclipse.lemminx.XMLAssert.r;

/**
 * Comprehensive tests for all XPath language features Hover via
 * {@link XPathAssert}.
 *
 * <p>
 * All tests go through
 * {@link org.eclipse.lemminx.xpath.services.XPathLanguageService} directly — no
 * full XML language server pipeline needed.
 * </p>
 */
public class XPathLanguageServiceHoverTest {

	private static final String XS_NS = "http://www.w3.org/2001/XMLSchema";
	private static final String XSL_NS = "http://www.w3.org/1999/XSL/Transform";

	// ======================================================================
	// Hover — axes (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnChildAxis() throws BadLocationException {
		assertHover(xsd("<xs:assert test=\"chi|ld::street\"/>"), //
				"**`child::`**\n" + //
						"\n" + //
						"Selects all child nodes of the context node.\n" + //
						"`child::element-name` or `child::node()`\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#axes)", //
				r(0, 72, 77));
	}

	@Test
	public void testHoverOnChildAxisHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"chi|ld::street\"/>"), "**`child::`**\n" + //
				"\n" + //
				"Selects all child nodes of the context node.\n" + //
				"`child::element-name` or `child::node()`\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#axes)");
	}

	@Test
	public void testHoverOnParentAxis() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"par|ent::node()\"/>"), "**`parent::`**\n" + //
				"\n" + //
				"Selects the parent of the context node.\n" + //
				"`parent::node()` or the abbreviation `..`\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#axes)", //
				r(0, 147, 153));
	}

	@Test
	public void testHoverOnDescendantOrSelf() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"descendant-or-se|lf::node()\"/>"), "**`descendant-or-self::`**\n" + //
				"\n" + //
				"Selects the context node and all its descendants. The `//` abbreviation uses this axis.\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#axes)", //
				r(0, 147, 165));
	}

	// ======================================================================
	// Hover — operators (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnOrOperator() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"a o|r b\"/>"), "**`or`**\n" + //
				"\n" + //
				"Logical disjunction. Returns `true` if at least one operand is true.\n" + //
				"`expr1 or expr2`\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#NT-OrExpr)", //
				r(0, 149, 151));
	}

	@Test
	public void testHoverOnOrOperatorHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"a o|r b\"/>"), "**`or`**\n" + //
				"\n" + //
				"Logical disjunction. Returns `true` if at least one operand is true.\n" + //
				"`expr1 or expr2`\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#NT-OrExpr)");
	}

	@Test
	public void testHoverOnAndOperator() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"a an|d b\"/>"), "**`and`**\n" + //
				"\n" + //
				"Logical conjunction. Returns `true` if both operands are true.\n" + //
				"`expr1 and expr2`\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#NT-AndExpr)", //
				r(0, 149, 152));
	}

	@Test
	public void testHoverOnInstanceOf() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"$x instan|ce of xs:integer\"/>"), "**`instance of`**\n" + //
				"\n" + //
				"Tests whether the value is an instance of the given type.\n" + //
				"`$x instance of xs:integer`\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath20/#id-instance-of)", //
				r(0, 150, 158));
	}

	// ======================================================================
	// Hover — kind tests (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnNodeKindTest() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"child::no|de()\"/>"), "**`node()`**\n" + //
				"\n" + //
				"Matches any node regardless of type.\n" + //
				"`child::node()` selects all child nodes.\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#NT-NodeType)", //
				r(0, 154, 158));
	}

	@Test
	public void testHoverOnElementKindTest() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"child::elem|ent(street)\"/>"), "**`element()`**\n" + //
				"\n" + //
				"Matches element nodes. The optional argument specifies the element name or wildcard.\n" + //
				"`element(street)` matches elements named `street`.\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath20/#id-sequencetype-syntax)", //
				r(0, 154, 161));
	}

	@Test
	public void testHoverOnElementKindTestHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"child::elem|ent(street)\"/>"), "**`element()`**\n" + //
				"\n" + //
				"Matches element nodes. The optional argument specifies the element name or wildcard.\n" + //
				"`element(street)` matches elements named `street`.\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath20/#id-sequencetype-syntax)");
	}

	// ======================================================================
	// Hover — functions (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnCount() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"cou|nt(streets)\"/>"),
				"**count**(`$sequence as item()*`) as `xs:integer`\n" + //
						"\n" + //
						"Returns the number of items in the sequence.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-count)", //
				r(0, 147, 152));
	}

	@Test
	public void testHoverOnCountHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"cou|nt(streets)\"/>"),
				"**count**(`$sequence as item()*`) as `xs:integer`\n" + //
						"\n" + //
						"Returns the number of items in the sequence.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-count)", //
				r(0, 147, 152));
	}

	@Test
	public void testHoverOnDistinctValues() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"distinct-val|ues(items)\"/>"),
				"**distinct-values**(`$arg as xs:anyAtomicType*`) as `xs:anyAtomicType*`\n" + //
						"\n" + //
						"Returns the sequence with duplicate values removed.\n" + //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-distinct-values)", //
				r(0, 147, 162));
	}

	// ======================================================================
	// Hover — atomic types (catalog, with W3C link)
	// ======================================================================

	@Test
	public void testHoverOnXsString() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"$x instance of xs:str|ing\"/>"), "**`xs:string`**\n" + //
				"\n" + //
				"Represents a string of characters.\n" + //
				"`$x cast as xs:string`\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xmlschema-2/#string)", //
				r(0, 162, 171));
	}

	@Test
	public void testHoverOnXsStringHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"$x instance of xs:str|ing\"/>"), "**`xs:string`**\n" + //
				"\n" + //
				"Represents a string of characters.\n" + //
				"`$x cast as xs:string`\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xmlschema-2/#string)");
	}

	@Test
	public void testHoverOnXsInteger() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"$x instance of xs:integ|er\"/>"), "**`xs:integer`**\n" + //
				"\n" + //
				"Represents an integer number (derived from xs:decimal).\n" + //
				"`$x cast as xs:integer`\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xmlschema-2/#integer)", //
				r(0, 162, 172));
	}

	// ======================================================================
	// Hover — no hover on non-XPath content
	// ======================================================================

	@Test
	public void testNoHoverOnNonXPathAttr() throws BadLocationException {
		assertNoHover("<foo bar=\"hel|lo\"/>");
	}

	// ======================================================================
	// Hover — XPath 1.0 newly-added functions
	// ======================================================================

	@Test
	public void testHoverOnBoolean() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"boole|an(x)\"/>"), "**boolean**(`$arg as item()?`) as `xs:boolean`\n" + //
				"\n" + //
				"Returns the effective boolean value of `$arg`.\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-boolean)", //
				r(0, 147, 154));
	}

	@Test
	public void testHoverOnBooleanHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"boole|an(x)\"/>"), "**boolean**(`$arg as item()?`) as `xs:boolean`\n" + //
				"\n" + //
				"Returns the effective boolean value of `$arg`.\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-boolean)");
	}

	@Test
	public void testHoverOnFloor() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"flo|or(3.7)\"/>"),
				"**floor**(`$arg as xs:numeric?`) as `xs:numeric?`\n" + //
						"\n" + //
						"Returns the largest integer not greater than `$arg`.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-floor)", //
				r(0, 147, 152));
	}

	@Test
	public void testHoverOnCeiling() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"ceil|ing(3.2)\"/>"),
				"**ceiling**(`$arg as xs:numeric?`) as `xs:numeric?`\n" + //
						"\n" + //
						"Returns the smallest integer not less than `$arg`.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-ceiling)", //
				r(0, 147, 154));
	}

	@Test
	public void testHoverOnRound() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"rou|nd(3.5)\"/>"),
				"**round**(`$arg as xs:numeric?`) as `xs:numeric?`\n" + //
						"\n" + //
						"Rounds `$arg` to the nearest integer, rounding up when the value is exactly 0.5.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-round)", //
				r(0, 147, 152));
	}

	@Test
	public void testHoverOnSubstringBefore() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"substring-bef|ore('a-b', '-')\"/>"),
				"**substring-before**(`$arg1 as xs:string?`, `$arg2 as xs:string?`) as `xs:string`\n" + //
						"\n" + //
						"Returns the substring of `$arg1` that precedes the first occurrence of `$arg2`.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-substring-before)", //
				r(0, 147, 163));
	}

	@Test
	public void testHoverOnSubstringAfter() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"substring-aft|er('a-b', '-')\"/>"),
				"**substring-after**(`$arg1 as xs:string?`, `$arg2 as xs:string?`) as `xs:string`\n" + //
						"\n" + //
						"Returns the substring of `$arg1` that follows the first occurrence of `$arg2`.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-substring-after)", //
				r(0, 147, 162));
	}

	@Test
	public void testHoverOnTranslate() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"trans|late('abc', 'abc', 'ABC')\"/>"),
				"**translate**(`$arg as xs:string?`, `$mapString as xs:string`, `$transString as xs:string`) as `xs:string`\n"
						+ //
						"\n" + //
						"Returns `$arg` with characters in `$mapString` replaced by corresponding characters in `$transString`.\n"
						+ //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-translate)", //
				r(0, 147, 156));
	}

	@Test
	public void testHoverOnLang() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"la|ng('en')\"/>"),
				"**lang**(`$testlang as xs:string?`) as `xs:boolean`\n" + //
						"\n" + //
						"Returns `true` if the context node has an `xml:lang` attribute matching `$testlang`.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-lang)", //
				r(0, 147, 151));
	}

	@Test
	public void testHoverOnId() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"i|d('ref1')\"/>"), "**id**(`$arg as xs:string*`) as `element()*`\n" + //
				"\n" + //
				"Returns the elements in the document whose unique ID matches one of the values in `$arg`.\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-id)", //
				r(0, 147, 149));
	}

	// ======================================================================
	// Hover — XPath 2.0 newly-added functions
	// ======================================================================

	@Test
	public void testHoverOnAbs() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"ab|s(-3)\"/>"), "**abs**(`$arg as xs:numeric?`) as `xs:numeric?`\n" + //
				"\n" + //
				"Returns the absolute value of `$arg`.\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-abs)", //
				r(0, 147, 150));
	}

	@Test
	public void testHoverOnAbsHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"ab|s(-3)\"/>"), "**abs**(`$arg as xs:numeric?`) as `xs:numeric?`\n" + //
				"\n" + //
				"Returns the absolute value of `$arg`.\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-abs)");
	}

	@Test
	public void testHoverOnRoundHalfToEven() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"round-half-to-ev|en(2.5)\"/>"),
				"**round-half-to-even**(`$arg as xs:numeric?`) as `xs:numeric?`\n" + //
						"\n" + //
						"Rounds `$arg` to the nearest integer, using the half-to-even rounding rule (banker's rounding).\n"
						+ //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-round-half-to-even)", //
				r(0, 147, 165));
	}

	@Test
	public void testHoverOnDeepEqual() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"deep-equ|al($a, $b)\"/>"),
				"**deep-equal**(`$parameter1 as item()*`, `$parameter2 as item()*`) as `xs:boolean`\n" + //
						"\n" + //
						"Returns `true` if `$parameter1` and `$parameter2` are deep-equal to each other.\n" + //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-deep-equal)", //
				r(0, 147, 157));
	}

	@Test
	public void testHoverOnUpperCase() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"upper-ca|se('hello')\"/>"),
				"**upper-case**(`$arg as xs:string?`) as `xs:string`\n" + //
						"\n" + //
						"Returns the value of `$arg` after converting all lowercase characters to uppercase.\n" + //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-upper-case)", //
				r(0, 147, 157));
	}

	@Test
	public void testHoverOnLowerCase() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"lower-ca|se('HELLO')\"/>"),
				"**lower-case**(`$arg as xs:string?`) as `xs:string`\n" + //
						"\n" + //
						"Returns the value of `$arg` after converting all uppercase characters to lowercase.\n" + //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-lower-case)", //
				r(0, 147, 157));
	}

	@Test
	public void testHoverOnEncodeForUri() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"encode-for-u|ri($uri)\"/>"),
				"**encode-for-uri**(`$uri-part as xs:string?`) as `xs:string`\n" + //
						"\n" + //
						"Encodes a string for use as a URI component, percent-encoding reserved characters.\n" + //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-encode-for-uri)",
				r(0, 147, 161));
	}

	@Test
	public void testHoverOnQName() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"QNa|me('http://example.com', 'xs:int')\"/>"),
				"**QName**(`$paramURI as xs:string?`, `$paramQName as xs:string`) as `xs:QName`\n" + //
						"\n" + //
						"Returns an `xs:QName` with the namespace URI `$paramURI` and the lexical form `$paramQName`.\n"
						+ //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-QName)", //
				r(0, 147, 152));
	}

	@Test
	public void testHoverOnTrace() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"tra|ce($x, 'debug')\"/>"),
				"**trace**(`$value as item()*`, `$label as xs:string`) as `item()*`\n" + //
						"\n" + //
						"Returns `$value` unchanged; implementations may output the value and `$label` for debugging.\n"
						+ //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-trace)", //
				r(0, 147, 152));
	}

	@Test
	public void testHoverOnDocAvailable() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"doc-availa|ble('foo.xml')\"/>"),
				"**doc-available**(`$uri as xs:string?`) as `xs:boolean`\n" + //
						"\n" + //
						"Returns `true` if `fn:doc($uri)` would return a document node without error.\n" + //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-doc-available)", //
				r(0, 147, 160));
	}

	@Test
	public void testHoverOnBaseUri() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"base-u|ri()\"/>"), "**base-uri**(`$arg as node()?`) as `xs:anyURI?`\n" + //
				"\n" + //
				"Returns the base URI of `$arg`, or the base URI of the context node if `$arg` is omitted.\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-base-uri)", //
				r(0, 147, 155));
	}

	@Test
	public void testHoverOnNodeName() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"node-na|me(.)\"/>"),
				"**node-name**(`$arg as node()?`) as `xs:QName?`\n" + //
						"\n" + //
						"Returns the name of `$arg` as an `xs:QName`, or an empty sequence for unnamed nodes.\n" + //
						"\n" + //
						"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-node-name)", //
				r(0, 147, 156));
	}

	// ======================================================================
	// Hover — XPath 3.0 math: / map: / array: functions
	// ======================================================================

	@Test
	public void testHoverOnMathPi() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"math:p|i()\"/>"), "**math:pi**() as `xs:double`\n" + //
				"\n" + //
				"Returns the mathematical constant π (approximately 3.14159265358979).\n" + //
				"\n" + //
				"*XPath 3.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions-31/#func-math-pi)", //
				r(0, 147, 154));
	}

	@Test
	public void testHoverOnMathPiHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"math:p|i()\"/>"), "**math:pi**() as `xs:double`\n" + //
				"\n" + //
				"Returns the mathematical constant π (approximately 3.14159265358979).\n" + //
				"\n" + //
				"*XPath 3.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions-31/#func-math-pi)");
	}

	@Test
	public void testHoverOnMathSqrt() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"math:sq|rt(4)\"/>"),
				"**math:sqrt**(`$arg as xs:double?`) as `xs:double?`\n" + //
						"\n" + //
						"Returns the non-negative square root of `$arg`.\n" + //
						"\n" + //
						"*XPath 3.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions-31/#func-math-sqrt)", //
				r(0, 147, 156));
	}

	@Test
	public void testHoverOnMapGet() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"map:g|et($m, 'key')\"/>"),
				"**map:get**(`$map as map(*)`, `$key as xs:anyAtomicType`) as `item()*`\n" + //
						"\n" + //
						"Returns the value associated with the given key in the map, or an empty sequence if the key is absent.\n"
						+ //
						"\n" + //
						"*XPath 3.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions-31/#func-map-get)", //
				r(0, 147, 154));
	}

	@Test
	public void testHoverOnMapGetHasW3CLink() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"map:g|et($m, 'key')\"/>"),
				"**map:get**(`$map as map(*)`, `$key as xs:anyAtomicType`) as `item()*`\n" + //
						"\n" + //
						"Returns the value associated with the given key in the map, or an empty sequence if the key is absent.\n"
						+ //
						"\n" + //
						"*XPath 3.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions-31/#func-map-get)");
	}

	@Test
	public void testHoverOnArraySize() throws BadLocationException {
		assertHover(xsd11("<xs:assert test=\"array:si|ze($arr)\"/>"),
				"**array:size**(`$array as array(*)`) as `xs:integer`\n" + //
						"\n" + //
						"Returns the number of members in the array.\n" + //
						"\n" + //
						"*XPath 3.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions-31/#func-array-size)", //
				r(0, 147, 157));
	}

	// ======================================================================
	// Hover — XPath version label
	// ======================================================================

	@Test
	public void testHoverShowsXPathVersionForFunction() throws BadLocationException {
		// count() is XPath 1.0: hover must show "*XPath 1.0*".
		assertHover(xsd11("<xs:assert test=\"cou|nt(x)\"/>"), "**count**(`$sequence as item()*`) as `xs:integer`\n" + //
				"\n" + //
				"Returns the number of items in the sequence.\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-count)");
	}

	@Test
	public void testHoverShowsXPathVersionForXPath2Function() throws BadLocationException {
		// abs() is XPath 2.0: hover must show "*XPath 2.0*".
		assertHover(xsd11("<xs:assert test=\"ab|s(x)\"/>"), "**abs**(`$arg as xs:numeric?`) as `xs:numeric?`\n" + //
				"\n" + //
				"Returns the absolute value of `$arg`.\n" + //
				"\n" + //
				"*XPath 2.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-abs)");
	}

	@Test
	public void testHoverShowsXPathVersionForAxis() throws BadLocationException {
		// child:: is XPath 1.0: hover must show "*XPath 1.0*".
		assertHover(xsd11("<xs:assert test=\"chi|ld::street\"/>"), "**`child::`**\n" + //
				"\n" + //
				"Selects all child nodes of the context node.\n" + //
				"`child::element-name` or `child::node()`\n" + //
				"\n" + //
				"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-10/#axes)", //
				r(0, 147, 152));
	}

	// ======================================================================
	// Hover — XPath comment between name and '('
	// ======================================================================

	@Test
	public void testHoverOnFunctionWithXPathComment() throws BadLocationException {
		// XPath comments between a function name and '(' must not suppress function
		// hover.
		assertHover(xsd11("<xs:assert test=\"cou|nt(: ignore :)(x)\"/>"),
				"**count**(`$sequence as item()*`) as `xs:integer`\n" + //
						"\n" + //
						"Returns the number of items in the sequence.\n" + //
						"\n" + //
						"*XPath 1.0* · [W3C Specification](https://www.w3.org/TR/xpath-functions/#func-count)");
	}

	// ======================================================================
	// Hover — kind-test keyword used as step name
	// ======================================================================

	@Test
	public void testNoKindTestHoverOnElementUsedAsStepName() throws BadLocationException {
		// 'element' as a step name (not followed by '(') must not show kind-test hover.
		assertNoHover(xsd11("<xs:assert test=\"child::elem|ent\"/>"));
	}

	// ======================================================================
	// Hover — predicate-aware prefix extraction
	// ======================================================================

	@Test
	public void testHoverOnStepAfterPredicatedPrefix() throws BadLocationException {
		// items[1]/price — the prefix "items[1]" must be preserved so the provider
		// can strip the predicate, resolve the Items type, and hover "price".
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" "
				+ "vc:minVersion=\"1.1\">" + "  <xs:complexType name=\"Order\">" + "    <xs:sequence>"
				+ "      <xs:element name=\"items\" type=\"Items\"/>" + "    </xs:sequence>"
				+ "    <xs:assert test=\"items[1]/pri|ce\"/>" + "  </xs:complexType>"
				+ "  <xs:complexType name=\"Items\">" + "    <xs:sequence>"
				+ "      <xs:element name=\"price\" type=\"xs:decimal\"/>" + "    </xs:sequence>"
				+ "  </xs:complexType>" + "</xs:schema>";
		assertHover(xml, "**price** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:decimal`  \n" + //
				"**Parent:** `Items (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(0, 271, 276));
	}

	@Test
	public void testHoverOnStepAfterBooleanExpressionPrefix() throws BadLocationException {
		// count(items)>0 and items/item/price — buildStepHover must extract only
		// "items/item" as the prefix, not the full expression from valueStart.
		String xml = "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" "
				+ "vc:minVersion=\"1.1\">" + "  <xs:complexType name=\"Order\">" + "    <xs:sequence>"
				+ "      <xs:element name=\"items\" type=\"Items\"/>" + "    </xs:sequence>"
				+ "    <xs:assert test=\"count(items)>0 and items/item/pri|ce\"/>" + "  </xs:complexType>"
				+ "  <xs:complexType name=\"Items\">" + "    <xs:sequence>"
				+ "      <xs:element name=\"item\" type=\"Item\"/>" + "    </xs:sequence>" + "  </xs:complexType>"
				+ "  <xs:complexType name=\"Item\">" + "    <xs:sequence>"
				+ "      <xs:element name=\"price\" type=\"xs:decimal\"/>" + "    </xs:sequence>"
				+ "  </xs:complexType>" + "</xs:schema>";
		assertHover(xml, "**price** (xs:element)\n" + //
				"\n" + //
				"**Type:** `xs:decimal`  \n" + //
				"**Parent:** `Item (type)`\n" + //
				"\n" + //
				"---\n" + //
				"\n" + //
				"**Schema:** [test.xsd](test.xsd)", //
				r(0, 292, 297));
	}

	// ======================================================================
	// Helpers
	// ======================================================================

	private static String xsd(String fragment) {
		return "<xs:schema xmlns:xs=\"" + XS_NS + "\">" + fragment + "</xs:schema>";
	}

	private static String xsd11(String fragment) {
		return "<xs:schema xmlns:xs=\"" + XS_NS + "\" xmlns:vc=\"http://www.w3.org/2007/XMLSchema-versioning\" "
				+ "vc:minVersion=\"1.1\">" + fragment + "</xs:schema>";
	}

	private static String xsl10(String body) {
		return "<xsl:stylesheet version=\"1.0\" xmlns:xsl=\"" + XSL_NS + "\">" + body + "</xsl:stylesheet>";
	}
}
