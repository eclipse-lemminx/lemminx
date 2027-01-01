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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.lemminx.xpath.XPathAtomicOrUnionType;
import org.eclipse.lemminx.xpath.XPathExpression;
import org.eclipse.lemminx.xpath.XPathFunctionTest;
import org.eclipse.lemminx.xpath.XPathKindTest;
import org.eclipse.lemminx.xpath.XPathNode;
import org.eclipse.lemminx.xpath.XPathParenthesizedItemType;
import org.eclipse.lemminx.xpath.XPathSequenceType;
import org.eclipse.lemminx.xpath.XPathKindTest.KindTestKind;
import org.eclipse.lemminx.xpath.parser.XPathParser;
import org.eclipse.lemminx.xpath.parser.XPathTokenType;
import org.junit.jupiter.api.Test;

public class XPathParserTest {

	// -------------------------------------------------------------------------
	// Helpers
	// -------------------------------------------------------------------------

	private XPathExpression parse(String text) {
		return XPathParser.getInstance().parse(text, 0);
	}

	private XPathExpression parseAt(String text, int offset) {
		return XPathParser.getInstance().parse(text, offset);
	}

	private XPathSequenceType parseSequenceType(String text) {
		XPathExpression doc = parse(text);
		assertEquals(0, doc.getErrors().size(), "Unexpected parse errors for: " + text);
		assertEquals(1, doc.getChildren().size());
		return (XPathSequenceType) doc.getChildren().get(0);
	}

	// -------------------------------------------------------------------------
	// empty-sequence()
	// -------------------------------------------------------------------------

	@Test
	public void testEmptySequence() {
		XPathExpression doc = parse("empty-sequence()");
		assertEquals(0, doc.getErrors().size());
		assertEquals(1, doc.getChildren().size());
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		assertTrue(seq.isEmptySequence());
		assertNull(seq.getItemType());
		assertFalse(seq.hasOccurrenceIndicator());
	}

	// -------------------------------------------------------------------------
	// AtomicOrUnionType
	// -------------------------------------------------------------------------

	@Test
	public void testAtomicTypeUnprefixed() {
		XPathSequenceType seq = parseSequenceType("myType");
		assertFalse(seq.isEmptySequence());
		assertFalse(seq.hasOccurrenceIndicator());
		XPathAtomicOrUnionType type = (XPathAtomicOrUnionType) seq.getItemType();
		assertNull(type.getPrefix());
		assertEquals("myType", type.getLocalName());
		assertEquals("myType", type.getName());
	}

	@Test
	public void testAtomicTypePrefixed() {
		XPathSequenceType seq = parseSequenceType("xs:string");
		XPathAtomicOrUnionType type = (XPathAtomicOrUnionType) seq.getItemType();
		assertEquals("xs", type.getPrefix());
		assertEquals("string", type.getLocalName());
		assertEquals("xs:string", type.getName());
	}

	@Test
	public void testOccurrenceQuestion() {
		XPathSequenceType seq = parseSequenceType("xs:string?");
		assertTrue(seq.hasOccurrenceIndicator());
		assertEquals(XPathTokenType.Question, seq.getOccurrenceIndicatorType());
		assertEquals(9, seq.getOccurrenceIndicatorOffset());
		XPathAtomicOrUnionType type = (XPathAtomicOrUnionType) seq.getItemType();
		assertEquals("xs:string", type.getName());
	}

	@Test
	public void testOccurrenceStar() {
		XPathSequenceType seq = parseSequenceType("xs:string*");
		assertEquals(XPathTokenType.Star, seq.getOccurrenceIndicatorType());
	}

	@Test
	public void testOccurrencePlus() {
		XPathSequenceType seq = parseSequenceType("xs:string+");
		assertEquals(XPathTokenType.Plus, seq.getOccurrenceIndicatorType());
	}

	// -------------------------------------------------------------------------
	// AnyKindTest: node()
	// -------------------------------------------------------------------------

	@Test
	public void testNodeTest() {
		XPathSequenceType seq = parseSequenceType("node()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.AnyKind, kt.getKind());
		assertTrue(kt.isClosed());
		assertFalse(kt.hasName());
	}

	@Test
	public void testNodeTestWithOccurrence() {
		XPathSequenceType seq = parseSequenceType("node()*");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.AnyKind, kt.getKind());
		assertEquals(XPathTokenType.Star, seq.getOccurrenceIndicatorType());
	}

	// -------------------------------------------------------------------------
	// item()
	// -------------------------------------------------------------------------

	@Test
	public void testItemTest() {
		XPathSequenceType seq = parseSequenceType("item()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Item, kt.getKind());
		assertTrue(kt.isClosed());
	}

	// -------------------------------------------------------------------------
	// text(), comment(), namespace-node()
	// -------------------------------------------------------------------------

	@Test
	public void testTextTest() {
		XPathSequenceType seq = parseSequenceType("text()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Text, kt.getKind());
	}

	@Test
	public void testCommentTest() {
		XPathSequenceType seq = parseSequenceType("comment()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Comment, kt.getKind());
	}

	@Test
	public void testNamespaceNodeTest() {
		XPathSequenceType seq = parseSequenceType("namespace-node()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.NamespaceNode, kt.getKind());
	}

	// -------------------------------------------------------------------------
	// ElementTest
	// -------------------------------------------------------------------------

	@Test
	public void testElementTestEmpty() {
		XPathSequenceType seq = parseSequenceType("element()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Element, kt.getKind());
		assertFalse(kt.hasName());
		assertFalse(kt.hasType());
		assertTrue(kt.isClosed());
	}

	@Test
	public void testElementTestWithName() {
		XPathSequenceType seq = parseSequenceType("element(foo)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Element, kt.getKind());
		assertTrue(kt.hasName());
		assertFalse(kt.isWildcardName());
		assertEquals("foo", kt.getName());
		assertFalse(kt.hasType());
	}

	@Test
	public void testElementTestWithQualifiedName() {
		XPathSequenceType seq = parseSequenceType("element(a:foo)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals("a:foo", kt.getName());
	}

	@Test
	public void testElementTestWithNameAndType() {
		XPathSequenceType seq = parseSequenceType("element(foo, xs:string)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals("foo", kt.getName());
		assertTrue(kt.hasType());
		assertEquals("xs:string", kt.getTypeName());
		assertFalse(kt.isTypeNillable());
	}

	@Test
	public void testElementTestWithWildcardAndType() {
		XPathSequenceType seq = parseSequenceType("element(*, xs:string?)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertTrue(kt.isWildcardName());
		assertEquals("*", kt.getName());
		assertEquals("xs:string", kt.getTypeName());
		assertTrue(kt.isTypeNillable());
	}

	@Test
	public void testElementTestNillable() {
		XPathSequenceType seq = parseSequenceType("element(foo, xs:anyType?)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals("foo", kt.getName());
		assertEquals("xs:anyType", kt.getTypeName());
		assertTrue(kt.isTypeNillable());
	}

	// -------------------------------------------------------------------------
	// AttributeTest
	// -------------------------------------------------------------------------

	@Test
	public void testAttributeTestEmpty() {
		XPathSequenceType seq = parseSequenceType("attribute()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Attribute, kt.getKind());
		assertFalse(kt.hasName());
	}

	@Test
	public void testAttributeTestWithName() {
		XPathSequenceType seq = parseSequenceType("attribute(type)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals("type", kt.getName());
		assertFalse(kt.hasType());
	}

	@Test
	public void testAttributeTestWithNameAndType() {
		XPathSequenceType seq = parseSequenceType("attribute(id, xs:ID)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals("id", kt.getName());
		assertEquals("xs:ID", kt.getTypeName());
		// No trailing '?' for attribute (not nillable)
		assertFalse(kt.isTypeNillable());
	}

	@Test
	public void testAttributeTestWildcard() {
		XPathSequenceType seq = parseSequenceType("attribute(*)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertTrue(kt.isWildcardName());
	}

	// -------------------------------------------------------------------------
	// DocumentTest
	// -------------------------------------------------------------------------

	@Test
	public void testDocumentTestEmpty() {
		XPathSequenceType seq = parseSequenceType("document-node()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.DocumentNode, kt.getKind());
		assertFalse(kt.hasChildren());
	}

	@Test
	public void testDocumentTestWithElement() {
		XPathSequenceType seq = parseSequenceType("document-node(element(root))");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.DocumentNode, kt.getKind());
		assertTrue(kt.hasChildren());
		XPathKindTest nested = (XPathKindTest) kt.getChildren().get(0);
		assertEquals(KindTestKind.Element, nested.getKind());
		assertEquals("root", nested.getName());
	}

	@Test
	public void testDocumentTestWithSchemaElement() {
		XPathSequenceType seq = parseSequenceType("document-node(schema-element(xs:root))");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.DocumentNode, kt.getKind());
		XPathKindTest nested = (XPathKindTest) kt.getChildren().get(0);
		assertEquals(KindTestKind.SchemaElement, nested.getKind());
		assertEquals("xs:root", nested.getName());
	}

	// -------------------------------------------------------------------------
	// PITest
	// -------------------------------------------------------------------------

	@Test
	public void testPITestEmpty() {
		XPathSequenceType seq = parseSequenceType("processing-instruction()");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.PI, kt.getKind());
		assertFalse(kt.hasPITarget());
	}

	@Test
	public void testPITestWithNCName() {
		XPathSequenceType seq = parseSequenceType("processing-instruction(xml-stylesheet)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertTrue(kt.hasPITarget());
		assertEquals("xml-stylesheet", kt.getPITarget());
		assertFalse(kt.isPITargetString());
	}

	@Test
	public void testPITestWithStringLiteral() {
		XPathSequenceType seq = parseSequenceType("processing-instruction('foo')");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertTrue(kt.hasPITarget());
		assertEquals("'foo'", kt.getPITarget());
		assertTrue(kt.isPITargetString());
	}

	// -------------------------------------------------------------------------
	// SchemaElementTest and SchemaAttributeTest
	// -------------------------------------------------------------------------

	@Test
	public void testSchemaElementTest() {
		XPathSequenceType seq = parseSequenceType("schema-element(xs:foo)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.SchemaElement, kt.getKind());
		assertEquals("xs:foo", kt.getName());
	}

	@Test
	public void testSchemaAttributeTest() {
		XPathSequenceType seq = parseSequenceType("schema-attribute(xs:bar)");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.SchemaAttribute, kt.getKind());
		assertEquals("xs:bar", kt.getName());
	}

	// -------------------------------------------------------------------------
	// FunctionTest
	// -------------------------------------------------------------------------

	@Test
	public void testAnyFunctionTest() {
		XPathSequenceType seq = parseSequenceType("function(*)");
		XPathFunctionTest ft = (XPathFunctionTest) seq.getItemType();
		assertTrue(ft.isWildcard());
		assertEquals(0, ft.getParameterTypes().size());
		assertNull(ft.getResultType());
	}

	@Test
	public void testTypedFunctionTestNoParams() {
		XPathSequenceType seq = parseSequenceType("function() as xs:boolean");
		XPathFunctionTest ft = (XPathFunctionTest) seq.getItemType();
		assertFalse(ft.isWildcard());
		assertEquals(0, ft.getParameterTypes().size());
		assertTrue(ft.hasResultType());
		XPathAtomicOrUnionType resultType = (XPathAtomicOrUnionType) ft.getResultType().getItemType();
		assertEquals("xs:boolean", resultType.getName());
	}

	@Test
	public void testTypedFunctionTestOneParam() {
		XPathSequenceType seq = parseSequenceType("function(xs:string) as xs:boolean");
		XPathFunctionTest ft = (XPathFunctionTest) seq.getItemType();
		assertFalse(ft.isWildcard());
		List<XPathSequenceType> params = ft.getParameterTypes();
		assertEquals(1, params.size());
		XPathAtomicOrUnionType p0 = (XPathAtomicOrUnionType) params.get(0).getItemType();
		assertEquals("xs:string", p0.getName());
		XPathAtomicOrUnionType result = (XPathAtomicOrUnionType) ft.getResultType().getItemType();
		assertEquals("xs:boolean", result.getName());
	}

	@Test
	public void testTypedFunctionTestTwoParams() {
		XPathSequenceType seq = parseSequenceType("function(xs:string, xs:integer) as xs:boolean");
		XPathFunctionTest ft = (XPathFunctionTest) seq.getItemType();
		List<XPathSequenceType> params = ft.getParameterTypes();
		assertEquals(2, params.size());
		assertEquals("xs:string",  ((XPathAtomicOrUnionType) params.get(0).getItemType()).getName());
		assertEquals("xs:integer", ((XPathAtomicOrUnionType) params.get(1).getItemType()).getName());
		assertEquals("xs:boolean", ((XPathAtomicOrUnionType) ft.getResultType().getItemType()).getName());
	}

	@Test
	public void testTypedFunctionTestWithOccurrence() {
		XPathSequenceType seq = parseSequenceType("function(xs:string?) as xs:boolean*");
		XPathFunctionTest ft = (XPathFunctionTest) seq.getItemType();
		XPathSequenceType paramSeq = ft.getParameterTypes().get(0);
		assertEquals(XPathTokenType.Question, paramSeq.getOccurrenceIndicatorType());
		assertEquals(XPathTokenType.Star, ft.getResultType().getOccurrenceIndicatorType());
	}

	// -------------------------------------------------------------------------
	// ParenthesizedItemType
	// -------------------------------------------------------------------------

	@Test
	public void testParenthesizedItemType() {
		XPathSequenceType seq = parseSequenceType("(xs:string)");
		XPathParenthesizedItemType pit = (XPathParenthesizedItemType) seq.getItemType();
		assertNotNull(pit);
		XPathAtomicOrUnionType inner = (XPathAtomicOrUnionType) pit.getItemType();
		assertEquals("xs:string", inner.getName());
	}

	// -------------------------------------------------------------------------
	// Offset tracking with non-zero initialOffset
	// -------------------------------------------------------------------------

	@Test
	public void testAbsoluteOffsets() {
		int offset = 42;
		XPathExpression doc = parseAt("xs:string", offset);
		assertEquals(offset, doc.getStart());
		assertEquals(offset + 9, doc.getEnd());

		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		assertEquals(offset, seq.getStart());

		XPathAtomicOrUnionType type = (XPathAtomicOrUnionType) seq.getItemType();
		assertEquals(offset, type.getStart());         // 'x' of 'xs'
		assertEquals(offset + 9, type.getEnd());       // end of 'string'
		assertEquals(offset, type.getPrefixStart());   // 'x'
		assertEquals(offset + 2, type.getPrefixEnd()); // after 's' in 'xs'
		assertEquals(offset + 3, type.getLocalStart()); // 's' of 'string'
		assertEquals(offset + 9, type.getLocalEnd());   // end of 'string'

		assertEquals("xs", type.getPrefix());
		assertEquals("string", type.getLocalName());
	}

	@Test
	public void testAbsoluteOffsetsKindTest() {
		int offset = 10;
		XPathExpression doc = parseAt("element(foo)", offset);
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(offset, kt.getStart());           // 'e' of 'element'
		assertEquals(offset + 7, kt.getOpenParenOffset()); // '('
		assertEquals("foo", kt.getName());
	}

	// -------------------------------------------------------------------------
	// findNodeAt
	// -------------------------------------------------------------------------

	@Test
	public void testFindNodeAt() {
		XPathExpression doc = parse("xs:string?");
		XPathNode node = doc.findNodeAt(3);
		// offset 3 = 's' of "string" — inside the AtomicOrUnionType child
		assertTrue(node instanceof XPathAtomicOrUnionType);
	}

	@Test
	public void testFindNodeAtOccurrence() {
		XPathExpression doc = parse("xs:string?");
		// offset 9 = '?' — still inside the SequenceType
		XPathNode node = doc.findNodeAt(9);
		assertTrue(node instanceof XPathSequenceType);
	}

	// -------------------------------------------------------------------------
	// Error recovery: unclosed parenthesis
	// -------------------------------------------------------------------------

	@Test
	public void testErrorRecoveryUnclosedElementTest() {
		XPathExpression doc = parse("element(");
		// Parser should NOT throw, should record an error
		assertFalse(doc.getErrors().isEmpty());
		// A partial kind test is still produced
		assertEquals(1, doc.getChildren().size());
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertNotNull(kt);
		assertEquals(KindTestKind.Element, kt.getKind());
		assertFalse(kt.isClosed());
	}

	@Test
	public void testErrorRecoveryMissingCloseParen() {
		XPathExpression doc = parse("node(");
		assertFalse(doc.getErrors().isEmpty());
		assertEquals(1, doc.getChildren().size());
	}

	@Test
	public void testErrorRecoveryEmptyInput() {
		XPathExpression doc = parse("");
		assertEquals(0, doc.getErrors().size());
		assertEquals(0, doc.getChildren().size());
	}

	// -------------------------------------------------------------------------
	// Whitespace handling
	// -------------------------------------------------------------------------

	@Test
	public void testWhitespaceInsideKindTest() {
		XPathSequenceType seq = parseSequenceType("element( foo , xs:string )");
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals("foo", kt.getName());
		assertEquals("xs:string", kt.getTypeName());
	}

	@Test
	public void testWhitespaceBeforeOccurrence() {
		XPathSequenceType seq = parseSequenceType("xs:string ?");
		assertTrue(seq.hasOccurrenceIndicator());
		assertEquals(XPathTokenType.Question, seq.getOccurrenceIndicatorType());
	}

	// -------------------------------------------------------------------------
	// Fault tolerance — malformed XPath must not throw, must record errors
	// -------------------------------------------------------------------------

	@Test
	public void testFaultTolerant_emptyString() {
		XPathExpression doc = parse("");
		assertEquals(0, doc.getErrors().size());
		assertEquals(0, doc.getChildren().size());
	}

	@Test
	public void testFaultTolerant_elementUnclosedParen() {
		// element( without closing ) — parser must survive, record an error
		XPathExpression doc = parse("element(");
		assertFalse(doc.getErrors().isEmpty(), "Expected at least one parse error");
		assertEquals(1, doc.getChildren().size());
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertNotNull(kt);
		assertEquals(KindTestKind.Element, kt.getKind());
		assertFalse(kt.isClosed());
	}

	@Test
	public void testFaultTolerant_emptySequenceUnclosedParen() {
		// empty-sequence( without closing ) — the XPathSequenceType must be open
		XPathExpression doc = parse("empty-sequence(");
		assertFalse(doc.getErrors().isEmpty(), "Expected parse error for missing ')'");
		assertEquals(1, doc.getChildren().size());
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		assertTrue(seq.isEmptySequence());
		assertFalse(seq.isClosed(), "Missing ')' must leave the node open");
	}

	@Test
	public void testFaultTolerant_elementWithNumericFirstArg() {
		// element(1) — integer is not a valid EQName; parser must record an error,
		// not store "1" as the name, and still find the closing paren
		XPathExpression doc = parse("element(1)");
		assertFalse(doc.getErrors().isEmpty(), "Expected parse error for invalid name token");
		assertEquals(1, doc.getChildren().size());
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Element, kt.getKind());
		assertFalse(kt.hasName(), "Invalid token must not be stored as a name");
		assertNull(kt.getName());
		assertTrue(kt.isClosed(), "Closing paren was present so node must be closed");
	}

	@Test
	public void testFaultTolerant_elementWithCommaFirstArg() {
		// element(,) — comma is not a valid EQName; same recovery as numeric case
		XPathExpression doc = parse("element(,)");
		assertFalse(doc.getErrors().isEmpty(), "Expected parse error for invalid name token");
		assertEquals(1, doc.getChildren().size());
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Element, kt.getKind());
		assertFalse(kt.hasName(), "Comma must not be stored as a name");
		assertNull(kt.getName());
		assertTrue(kt.isClosed(), "Closing paren was present so node must be closed");
	}

	@Test
	public void testFaultTolerant_elementWithNameUnclosed() {
		// element(foo — name parsed, but no closing paren
		XPathExpression doc = parse("element(foo");
		assertFalse(doc.getErrors().isEmpty());
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals("foo", kt.getName());
	}

	@Test
	public void testFaultTolerant_functionTestUnclosed() {
		// function(xs:string — no closing paren
		XPathExpression doc = parse("function(xs:string");
		assertFalse(doc.getErrors().isEmpty());
		assertEquals(1, doc.getChildren().size());
	}

	@Test
	public void testFaultTolerant_incompleteQName() {
		// xs: with no local part — parser records error but does not crash
		XPathExpression doc = parse("xs:");
		assertFalse(doc.getErrors().isEmpty());
	}

	@Test
	public void testErrorRange_eosDoesNotExceedExpressionEnd() {
		// parse("xs:", 42): expression text spans [42, 45).
		// Before the fix, the missing-local-name error had end=46 (outside the expression).
		// After the fix, EOS errors must use a zero-width range whose end <= expressionEnd.
		int offset = 42;
		XPathExpression doc = parseAt("xs:", offset);
		assertFalse(doc.getErrors().isEmpty());
		XPathExpression.XPathError error = doc.getErrors().get(0);
		int expressionEnd = offset + "xs:".length(); // 45
		assertTrue(error.getEnd() <= expressionEnd,
				"Error end " + error.getEnd() + " must not exceed expression end " + expressionEnd);
		assertEquals(error.getStart(), error.getEnd(), "EOS error range must be zero-width");
	}

	@Test
	public void testFaultTolerant_invalidTokens() {
		// Completely invalid content — parser records error, produces no children or error nodes
		XPathExpression doc = parse("###");
		assertFalse(doc.getErrors().isEmpty());
	}

	@Test
	public void testFaultTolerant_documentNodeUnclosed() {
		XPathExpression doc = parse("document-node(element(root");
		assertFalse(doc.getErrors().isEmpty());
		// Top-level structure still reached
		assertEquals(1, doc.getChildren().size());
	}

	@Test
	public void testFaultTolerant_attributeTestUnclosed() {
		XPathExpression doc = parse("attribute(");
		assertFalse(doc.getErrors().isEmpty());
		XPathSequenceType seq = (XPathSequenceType) doc.getChildren().get(0);
		XPathKindTest kt = (XPathKindTest) seq.getItemType();
		assertEquals(KindTestKind.Attribute, kt.getKind());
		assertFalse(kt.isClosed());
	}

	@Test
	public void testFaultTolerant_findNodeAtOnErrorDoc() {
		// findNodeAt must not throw even on a malformed expression
		XPathExpression doc = parse("element(");
		XPathNode node = doc.findNodeAt(5);
		assertNotNull(node);
	}

	@Test
	public void testFaultTolerant_deeplyNestedParenthesesDoNotStackOverflow() {
		// 200 levels of nesting far exceeds MAX_DEPTH (50); parser must not throw
		int nestingDepth = 200;
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < nestingDepth; i++) {
			sb.append('(');
		}
		sb.append("xs:string");
		for (int i = 0; i < nestingDepth; i++) {
			sb.append(')');
		}
		XPathExpression doc = parse(sb.toString());
		assertNotNull(doc);
		assertFalse(doc.getErrors().isEmpty(), "Expected nesting-too-deep error");
	}

	// -------------------------------------------------------------------------
	// Unterminated comment error
	// -------------------------------------------------------------------------

	@Test
	public void testUnterminatedCommentIsReportedAsError() {
		XPathExpression doc = parse("(: unterminated");
		assertFalse(doc.getErrors().isEmpty(), "An unterminated XPath comment must produce a parse error");
	}

	@Test
	public void testTerminatedCommentProducesNoError() {
		XPathExpression doc = parse("(: closed :)");
		assertTrue(doc.getErrors().isEmpty(), "A properly closed XPath comment must not produce errors");
	}

	// -------------------------------------------------------------------------
	// Typed function test requires "as" return type
	// -------------------------------------------------------------------------

	@Test
	public void testTypedFunctionTestRequiresAsClause() {
		// function(xs:string) without "as ..." is a parser error
		XPathExpression doc = parse("function(xs:string)");
		assertFalse(doc.getErrors().isEmpty(),
				"A typed function test without 'as' return type must produce a parse error");
	}

	@Test
	public void testTypedFunctionTestWithAsClauseIsValid() {
		// function(xs:string) as xs:boolean is well-formed
		XPathExpression doc = parse("function(xs:string) as xs:boolean");
		assertTrue(doc.getErrors().isEmpty(),
				"A typed function test with 'as' return type must be valid");
	}

	@Test
	public void testAnyFunctionTestDoesNotRequireAsClause() {
		// function(*) needs no "as" clause
		XPathExpression doc = parse("function(*)");
		assertTrue(doc.getErrors().isEmpty(), "function(*) (wildcard) must not require 'as' clause");
	}
}
