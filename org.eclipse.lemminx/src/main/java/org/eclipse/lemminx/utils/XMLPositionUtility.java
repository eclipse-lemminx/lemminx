/**
 *  Copyright (c) 2018, 2026 Angelo ZERR
 *  All rights reserved. This program and the accompanying materials
 *  are made available under the terms of the Eclipse Public License v2.0
 *  which accompanies this distribution, and is available at
 *  http://www.eclipse.org/legal/epl-v20.html
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 *  Contributors:
 *  Angelo Zerr <angelo.zerr@gmail.com> - initial API and implementation
 */
package org.eclipse.lemminx.utils;

import java.util.List;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMCharacterData;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMProcessingInstruction;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.dom.DOMText;
import org.eclipse.lemminx.dom.DTDAttlistDecl;
import org.eclipse.lemminx.dom.DTDDeclNode;
import org.eclipse.lemminx.dom.DTDDeclParameter;
import org.eclipse.lemminx.dom.DTDElementDecl;
import org.eclipse.lemminx.dom.TargetRange;
import org.eclipse.lemminx.dom.parser.Scanner;
import org.eclipse.lemminx.dom.parser.TokenType;
import org.eclipse.lemminx.dom.parser.XMLScanner;
import org.eclipse.lsp4j.DocumentLink;
import org.eclipse.lsp4j.Location;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;

/**
 * XML position utility.
 *
 */
public class XMLPositionUtility {

	private static final Logger LOGGER = Logger.getLogger(XMLPositionUtility.class.getName());

	private static final Predicate<Character> ENTITY_NAME_PREDICATE = ch -> {
		// [_:\w-.\d]*
		return ch == '_' || ch == ':' || ch == '.' || ch == '-' || Character.isLetterOrDigit(ch);
	};

	public static class EntityReferenceRange {

		private final String name;

		private final Range range;

		public EntityReferenceRange(String name, Range range) {
			this.name = name;
			this.range = range;
		}

		public String getName() {
			return name;
		}

		public Range getRange() {
			return range;
		}

	}

	private XMLPositionUtility() {
	}

	// ------------ Attributes selection

	/**
	 * Returns the attribute name range and null otherwise.
	 *
	 * @param attr the attribute.
	 * @return the attribute name range and null otherwise.
	 */
	public static Range selectAttributeName(DOMAttr attr) {
		if (attr != null) {
			return createAttrNameRange(attr, attr.getOwnerDocument());
		}
		return null;
	}

	public static Range selectAttributeNameAt(int offset, DOMDocument document) {
		offset = adjustOffsetForAttribute(offset, document);
		DOMAttr attr = document.findAttrAt(offset);
		return createAttrNameRange(attr, document);
	}

	/**
	 * Returns the attribute value range and null otherwise.
	 *
	 * @param attr the attribute.
	 * @return the attribute value range and null otherwise.
	 */
	public static Range selectAttributeValue(DOMAttr attr) {
		return selectAttributeValue(attr, false);
	}

	/**
	 * Returns the attribute value range and null otherwise.
	 *
	 * @param attr        the attribute.
	 * @param withoutQuote true if range must remove the quote and false otherwise.
	 * @return the attribute value range and null otherwise.
	 */
	public static Range selectAttributeValue(DOMAttr attr, boolean withoutQuote) {
		if (attr != null) {
			return createAttrValueRange(attr, attr.getOwnerDocument(), withoutQuote);
		}
		return null;
	}

	public static Range selectAttributeValueAt(String attrName, int offset, DOMDocument document) {
		return selectAttributeValueAt(attrName, offset, false, document);
	}

	public static Range selectAttributeValueAt(String attrName, int offset, boolean withouQuote, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null) {
			DOMAttr attr = element.getAttributeNode(attrName);
			if (attr != null) {
				return createAttrValueRange(attr, document, withouQuote);
			}
		}
		return null;
	}

	public static Range selectAttributeValueFromGivenValue(String attrValue, int offset, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null && element.hasAttributes()) {
			DOMAttr found = null;
			for (DOMAttr attr : element.attributes()) {
				if (offset > attr.getStart() && attrValue.equals(attr.getValue())) {
					found = attr;
				}
			}
			if (found != null) {
				return createAttrValueRange(found, document);
			}
		}
		return null;
	}

	private static Range createAttrValueRange(DOMAttr attr, DOMDocument document) {
		return createAttrValueRange(attr, document, false);
	}

	private static Range createAttrValueRange(DOMAttr attr, DOMDocument document, boolean withoutQuote) {
		DOMRange attrValue = attr.getNodeAttrValue();
		if (attrValue == null) {
			return null;
		}
		if (withoutQuote) {
			return selectValueWithoutQuote(attrValue);
		}
		return createRange(attrValue.getStart(), attrValue.getEnd(), document);
	}

	public static Range selectAttributeValueByGivenValueAt(String attrValue, int offset, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null && element.hasAttributes()) {
			for (DOMAttr attr : element.attributes()) {
				if (attrValue.equals(attr.getValue())) {
					return createAttrValueRange(attr, document);
				}
			}
		}
		return null;
	}

	/**
	 * Returns the range of a specific token within a space-separated attribute
	 * value. Falls back to the whole attribute value range if the token is not
	 * found.
	 *
	 * <p>
	 * Example: {@code refs="a b"} with token {@code "a"} → highlights just
	 * {@code a}.
	 * </p>
	 *
	 * @param attrName the attribute name to search.
	 * @param token    the token to find within the attribute value.
	 * @param offset   the offset within the element.
	 * @param document the DOM document.
	 * @return the range of the token, or the whole attribute value range.
	 */
	public static Range selectAttributeValueTokenAt(String attrName, String token, int offset,
			DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element == null || !element.hasAttributes()) {
			return null;
		}
		DOMAttr attr = element.getAttributeNode(attrName);
		if (attr == null) {
			return null;
		}
		DOMRange attrValueNode = attr.getNodeAttrValue();
		if (attrValueNode == null) {
			return createAttrValueRange(attr, document);
		}
		CharSequence text = document.getTextSequence();
		int valueStart = attrValueNode.getStart() + 1;
		int valueEnd = attrValueNode.getEnd() - 1;
		int tokenLen = token.length();
		for (int i = valueStart; i <= valueEnd - tokenLen; i++) {
			boolean match = true;
			for (int j = 0; j < tokenLen; j++) {
				if (text.charAt(i + j) != token.charAt(j)) {
					match = false;
					break;
				}
			}
			if (match) {
				boolean atStart = (i == valueStart) || Character.isWhitespace(text.charAt(i - 1));
				boolean atEnd = (i + tokenLen == valueEnd) || Character.isWhitespace(text.charAt(i + tokenLen));
				if (atStart && atEnd) {
					return createRange(i, i + tokenLen, document);
				}
			}
		}
		return createAttrValueRange(attr, document);
	}

	public static Range selectAttributeNameFromGivenNameAt(String attrName, int offset, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null && element.hasAttributes()) {
			DOMAttr best = null;
			for (DOMAttr attr : element.attributes()) {
				if (attrName.equals(attr.getName())) {
					if (best == null || Math.abs(attr.getStart() - offset) < Math.abs(best.getStart() - offset)) {
						best = attr;
					}
				}
			}
			if (best != null) {
				return createAttrNameRange(best, document);
			}
		}
		return null;
	}

	/**
	 * Returns the range of the prefix of an attribute name
	 *
	 * For example, if attrName = "xsi:example", the range for "xsi" will be
	 * returned
	 */
	public static Range selectAttributePrefixFromGivenNameAt(String attrName, int offset, DOMDocument document) {
		if (attrName == null) {
			return null;
		}
		DOMNode element = document.findNodeAt(offset);
		int prefixLength = attrName.indexOf(':');
		if (element != null && element.hasAttributes()) {
			DOMAttr attr = element.getAttributeNode(attrName);
			if (attr != null) {
				int startOffset = attr.getNodeAttrName().getStart();
				int endOffset = startOffset + prefixLength;
				return createRange(startOffset, endOffset, document);
			}
		}
		return null;
	}

	public static Range selectAttributeLocalPartFromGivenNameAt(String attrName, int offset, DOMDocument document) {
		if (attrName == null) {
			return null;
		}
		DOMNode element = document.findNodeAt(offset);
		int colonIndex = attrName.indexOf(':');
		if (colonIndex < 0) {
			return null;
		}
		if (element != null && element.hasAttributes()) {
			DOMAttr attr = element.getAttributeNode(attrName);
			if (attr != null) {
				int startOffset = attr.getNodeAttrName().getStart() + colonIndex + 1;
				int endOffset = attr.getNodeAttrName().getEnd();
				return createRange(startOffset, endOffset, document);
			}
		}
		return null;
	}

	private static Range createAttrNameRange(DOMAttr attr, DOMDocument document) {
		int startOffset = attr.getNodeAttrName().getStart();
		int endOffset = attr.getNodeAttrName().getEnd();
		return createRange(startOffset, endOffset, document);
	}

	public static Range selectAttributeFromGivenNameAt(String attrName, int offset, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null && element.hasAttributes()) {
			DOMAttr attr = element.getAttributeNode(attrName);
			if (attr != null) {
				return createAttrRange(attr, document);
			}
		}
		return null;
	}

	/**
	 * Returns the range of the attribute value of a specific child node, if it
	 * exists
	 *
	 * @param childNodeName the tag name of the child node/tag
	 * @param attrName      the attribute name
	 * @param offset        text offset from beginning of document
	 * @param document      the DOM document.
	 * @return the child node attribute value range and null otherwise.
	 */
	public static Range selectChildNodeAttributeValueFromGivenNameAt(String childNodeName, String attrName, int offset,
			DOMDocument document) {
		DOMNode parent = document.findNodeAt(offset);
		if (!parent.hasChildNodes()) {
			return null;
		}
		for (DOMNode domNode : parent.children()) {
			if (domNode.getNodeName().equals(childNodeName) && domNode.hasAttributes()) {
				for (DOMAttr attr : domNode.attributes()) {
					if (attrName.equals(attr.getName())) {
						return createAttrValueRange(attr, document);
					}
				}
			}
		}
		return null;
	}

	public static Range selectAllAttributes(int offset, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null && element.hasAttributes()) {
			int startOffset = -1;
			int endOffset = 0;
			for (DOMAttr attr : element.attributes()) {
				if (startOffset == -1) {
					startOffset = attr.getStart();
					endOffset = attr.getEnd();
				} else {
					startOffset = Math.min(attr.getStart(), startOffset);
					endOffset = Math.min(attr.getEnd(), startOffset);
				}
			}
			if (startOffset != -1) {
				return createRange(startOffset, endOffset, document);
			}
		}
		return null;
	}

	private static Range createAttrRange(DOMAttr attr, DOMDocument document) {
		int startOffset = attr.getStart();
		int endOffset = attr.getEnd();
		return createRange(startOffset, endOffset, document);
	}

	private static int adjustOffsetForAttribute(int offset, DOMDocument document) {
		// For attribute value, Xerces report the error offset after the spaces which
		// are after " of the attribute value
		// Here sample with offset marked with |
		// -> <a b="" b="" |>
		// -> <a b="" b=""|>
		// Remove spaces
		CharSequence text = document.getTextSequence();
		char c = text.charAt(offset);
		if (c == '>') {
			offset--;
			c = text.charAt(offset);
			if (c == '/') {
				offset--;
			}
		}
		while (offset >= 0) {
			if (Character.isWhitespace(c)) {
				offset--;
			} else {
				break;
			}
			c = text.charAt(offset);
		}
		return offset;
	}

	/**
	 * Returns true if the given position is within an attribute value, and false
	 * otherwise
	 *
	 * @param xmlDocument the model of the document
	 * @param position    the position to check
	 * @return true if the given position is within an attribute value, and false
	 *         otherwise
	 */
	public static boolean isInAttributeValue(DOMDocument xmlDocument, Position position) {
		try {
			int offset = xmlDocument.offsetAt(position);
			DOMNode node = DOMNode.findNodeOrAttrAt(xmlDocument, offset);
			if (!(node instanceof DOMAttr)) {
				return false;
			}
			DOMAttr attr = (DOMAttr) node;
			Range valueRange = XMLPositionUtility.selectAttributeValue(attr);
			if (valueRange == null) {
				return false;
			}
			int valueStart = xmlDocument.offsetAt(valueRange.getStart());
			int valueEnd = xmlDocument.offsetAt(valueRange.getEnd());
			return valueStart < offset && offset <= valueEnd;
		} catch (BadLocationException e) {
			LOGGER.log(Level.SEVERE, "Bad range when checking if a position is within an attribute value", e);
			return false;
		}
	}

	/**
	 * Finds the root element of the given document and returns the attribute value
	 * <code>Range</code> for the attribute <code>attrName</code>.
	 *
	 * If <code>attrName</code> is not declared then null is returned.
	 *
	 * @param attrName The name of the attribute to find the range of the value for
	 * @param document The document to use the root element of
	 * @return The range in <code>document</code> where the declared value of
	 *         attribute <code>attrName</code> resides (including quotations), or
	 *         null if the attriubte is not declared.
	 */
	public static Range selectRootAttributeValue(String attrName, DOMDocument document) {
		DOMNode root = document.getDocumentElement();
		if (root == null) {
			root = document.getChild(0);
		}
		if (root == null) {
			return null;
		}
		DOMAttr attr = root.getAttributeNode(attrName);
		if (attr == null) {
			return null;
		}
		return selectAttributeValue(attr);
	}

	// ------------ Element selection

	public static Range selectChildEndTag(String childTag, int offset, DOMDocument document) {
		DOMNode parent = document.findNodeAt(offset);
		if (parent == null || !parent.isElement() || !((DOMElement) parent).hasTagName()) {
			return null;
		}

		DOMNode curr = parent;
		DOMNode child;
		while (curr != null) {
			child = findUnclosedChildNode(childTag, curr.children());
			if (child == null) {
				curr = findUnclosedChildNode(curr.children());
			} else {
				return createRange(child.getStart() + 1, child.getStart() + 1 + childTag.length(), document);
			}
		}

		String parentName = ((DOMElement) parent).getTagName();
		return createRange(parent.getStart() + 2, parent.getStart() + 2 + parentName.length(), document);
	}

	private static DOMNode findUnclosedChildNode(Iterable<DOMNode> children) {
		for (DOMNode child : children) {
			if (!child.isClosed()) {
				return child;
			}
		}
		return null;
	}

	private static DOMNode findUnclosedChildNode(String childTag, Iterable<DOMNode> children) {
		for (DOMNode child : children) {
			if (child.isElement() && childTag != null && childTag.equals(((DOMElement) child).getTagName())
					&& !child.isClosed()) {
				return child;
			}
		}
		return null;
	}

	/**
		* Finds the nearest parent element that is not closed at the given offset.
		*
		* @param node   the starting node
		* @param offset the current cursor offset
		* @return the unclosed parent element, or null if none found
		*/
	public static DOMElement findUnclosedParentElement(DOMNode node, int offset) {
		DOMNode current = node;

		while (current != null) {
			if (current.isElement()) {
				DOMElement element = (DOMElement) current;
				// Check if the element is not self-closed and not fully closed
				if (!element.isSelfClosed() && !element.isClosed()) {
					// Check if we're after the start tag but before any end tag
					int startTagEnd = element.getStartTagCloseOffset();
					int endTagStart = element.hasEndTag() ? element.getEndTagOpenOffset() : -1;

					// If we're after the start tag close and either there's no end tag or we're
					// before it
					if (startTagEnd != -1 && offset > startTagEnd
							&& (endTagStart == -1 || offset < endTagStart)) {
						return element;
					}
				}
			}
			current = current.getParentNode();
		}

		return null;
	}

	/**
		* Returns the range of the root start tag (excludes the '<') of the given
	 * <code>document</code> and null otherwise.
	 *
	 * @param document the DOM document.
	 * @return the range of the root start tag (excludes the '<') of the given
	 *         <code>document</code> and null otherwise.
	 */
	public static Range selectRootStartTag(DOMDocument document) {
		DOMNode root = document.getDocumentElement();
		if (root == null) {
			root = document.getChild(0);
		}
		if (root == null) {
			return null;
		}
		return selectStartTagName(root);
	}

	public static Range selectStartTagName(int offset, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null) {
			return selectStartTagName(element);
		}
		return null;
	}

	/**
	 * Returns the range of the start tag name (excludes the '<') of the given
	 * <code>element</code> and null otherwise.
	 *
	 * @param element the DOM element
	 * @return the range of the start tag of the given <code>element</code> and null
	 *         otherwise.
	 */
	public static Range selectStartTagName(DOMNode element) {
		return selectStartTagName(element, false);
	}

	/**
	 * Returns the range of a tag's local name. If the tag does not have a prefix,
	 * implying it doesn't have a local name, it will return null.
	 *
	 * @param element
	 * @return
	 */
	public static Range selectStartTagLocalName(DOMNode element) {
		return selectStartTagName(element, true);
	}

	/**
	 * Returns the range of the start tag name (excludes the '<') of the given
	 * <code>element</code> and null otherwise.
	 *
	 * If suffixOnly is true then it will try to return the range of the
	 * localName/suffix. Else it will return null.
	 *
	 * @param element    the DOM element
	 * @param suffixOnly select the suffix portion, only when a prefix exists
	 * @return the range of the start tag of the given <code>element</code> and null
	 *         otherwise.
	 */
	private static Range selectStartTagName(DOMNode element, boolean localNameOnly) {
		int initialStartOffset = element.getStart() + 1; // <
		int finalStartOffset = initialStartOffset;
		if (localNameOnly) {
			String prefix = element.getPrefix();
			if (prefix != null) {
				finalStartOffset += prefix.length() + 1; // skips prefix name and ':'
			} else {
				return null;
			}
		}

		int endOffset = initialStartOffset + getStartTagLength(element);
		if (element.isProcessingInstruction() || element.isProlog()) {
			// in the case of prolog or processing instruction, tag is equals to "xml"
			// without '?' -> <?xml
			// increment end offset to select '?xml' instead of selecting '?xm'
			endOffset++;
		}
		DOMDocument document = element.getOwnerDocument();
		return createRange(finalStartOffset, endOffset, document);
	}

	private static int getStartTagLength(DOMNode node) {
		if (node.isElement()) {
			DOMElement element = (DOMElement) node;
			return element.hasTagName() ? element.getTagName().length() : 0;
		} else if (node.isProcessingInstruction() || node.isProlog()) {
			DOMProcessingInstruction element = (DOMProcessingInstruction) node;
			return element.getTarget() != null ? element.getTarget().length() : 0;
		}
		return 0;
	}

	public static int selectCurrentTagOffset(int offset, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null) {
			return element.getStart(); // <

		}
		return -1;
	}

	public static Range selectEndTagName(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node != null && node.isElement()) {
			DOMElement element = (DOMElement) node;
			return selectEndTagName(element);
		}
		return null;
	}

	/**
	 * Returns the range of the end tag of the given <code>element</code> name and
	 * null otherwise.
	 *
	 * @param element the DOM element
	 * @return the range of the end tag of the given <code>element</code> and null
	 *         otherwise.
	 */
	public static Range selectEndTagName(DOMElement element) {
		return selectEndTagName(element, false);
	}

	/**
	 * Returns the range of the end tag of the given LOCAL <code>element</code> name
	 * and null otherwise.
	 *
	 * @param element the DOM element
	 * @return the range of the end tag of the given <code>element</code> and null
	 *         otherwise.
	 */
	public static Range selectEndTagLocalName(DOMElement element) {
		return selectEndTagName(element, true);
	}

	/**
	 * Returns the range of the end tag of the given <code>element</code> and null
	 * otherwise.
	 *
	 * @param element the DOM element
	 * @return the range of the end tag of the given <code>element</code> and null
	 *         otherwise.
	 */
	public static Range selectEndTagName(DOMElement element, boolean localNameOnly) {
		if (element.hasEndTag()) {
			int initialStartOffset = element.getEndTagOpenOffset() + 2; // <\
			int finalStartOffset = initialStartOffset;
			if (localNameOnly) {
				String prefix = element.getPrefix();
				if (prefix != null) {
					finalStartOffset += prefix.length() + 1; // skips prefix and ':'
				} else {
					return null;
				}
			}
			int endOffset = initialStartOffset + getStartTagLength(element);
			return createRange(finalStartOffset, endOffset, element.getOwnerDocument());
		}
		return null;
	}

	// ------------ Entities selection

	/**
	 * Returns the range of the entity reference in a text node (ex : &amp;) and
	 * null otherwise.
	 *
	 * @param offset   the offset
	 * @param document the document
	 * @return the range of the entity reference in a text node (ex : &amp;) and
	 *         null otherwise.
	 */
	public static EntityReferenceRange selectEntityReference(int offset, DOMDocument document) {
		return selectEntityReference(offset, document, true);
	}

	/**
	 * Returns the range of the entity reference in a text node (ex : &amp;) and
	 * null otherwise.
	 *
	 * @param offset            the offset
	 * @param document          the document
	 * @param endsWithSemicolon true if the entity reference must end with ';' and
	 *                          false otherwise.
	 * @return the range of the entity reference in a text node (ex : &amp;) and
	 *         null otherwise.
	 */
	public static EntityReferenceRange selectEntityReference(int offset, DOMDocument document,
			boolean endsWithSemicolon) {
		CharSequence text = document.getTextSequence();
		// Search '&' or '%' character on the left of the offset
		int entityReferenceStart = getEntityReferenceStartOffset(text, offset);
		if (entityReferenceStart == -1) {
			return null;
		}
		// Search ';' (or character on the right of the offset
		int entityReferenceEnd = getEntityReferenceEndOffset(text, offset);
		if (entityReferenceEnd == -1) {
			if (endsWithSemicolon) {
				return null;
			}
			entityReferenceEnd = offset;
		}
		String name = endsWithSemicolon ? StringUtils.getString(text, entityReferenceStart + 1, entityReferenceEnd - 1)
				: null;
		return new EntityReferenceRange(name, createRange(entityReferenceStart, entityReferenceEnd, document));
	}

	/**
	 * Returns the start offset of the entity reference (ex : &am|p;) from the left
	 * of the given offset and -1 if no entity reference.
	 *
	 * @param text   the XML content.
	 * @param offset the offset.
	 * @return the start offset of the entity reference (ex : &am|p;) from the left
	 *         of the given offset and -1 if no entity reference.
	 */
	public static int getEntityReferenceStartOffset(CharSequence text, int offset) {
		// adjust offset to get the left character of the offset
		offset--;
		if (offset < 0) {
			// case where offset is on the first character
			return -1;
		}
		char c = text.charAt(offset);
		if (c == '&' || c == '%') {
			// case with &|abcd or with %|abcd
			return offset;
		}
		if (offset == 0) {
			// case with a|bcd -> there are no '&'
			return -1;
		}
		int startEntityOffset = StringUtils.findStartWord(text, offset, ENTITY_NAME_PREDICATE);
		if (startEntityOffset <= 0) {
			return -1;
		}
		// check if the left character is '&' or '%'
		c = text.charAt(startEntityOffset - 1);
		if (c != '&' && c != '%') {
			return -1;
		}
		return startEntityOffset - 1;
	}

	/**
	 * Returns the end offset of the entity reference (ex : &am|p;) from the right
	 * of the given offset and -1 if no entity reference.
	 *
	 * @param text   the XML content.
	 * @param offset the offset.
	 * @return the end offset of the entity reference (ex : &am|p;) from the right
	 *         of the given offset and -1 if no entity reference.
	 */
	public static int getEntityReferenceEndOffset(CharSequence text, int offset) {
		int endEntityOffset = StringUtils.findEndWord(text, offset, ENTITY_NAME_PREDICATE);
		if (endEntityOffset == -1) {
			return -1;
		}
		if (endEntityOffset >= text.length() || text.charAt(endEntityOffset) != ';') {
			return -1;
		}
		return endEntityOffset + 1;
	}

	// ------------ Text selection

	public static Range selectFirstNonWhitespaceText(int offset, DOMDocument document) {
		DOMNode element = document.findNodeAt(offset);
		if (element != null) {
			for (DOMNode node : element.children()) {
				if (node.isText() || node.isCDATA()) {
					DOMCharacterData data = (DOMCharacterData) node;
					int start = data.getStartContent();
					Integer end = null;
					CharSequence text = document.getTextSequence();
					for (int i = start; i < data.getEndContent(); i++) {
						char c = text.charAt(i);
						if (end == null) {
							if (Character.isWhitespace(c)) {
								start++;
							} else {
								end = start;
							}
						} else {
							if (!Character.isWhitespace(c)) {
								end++;
							} else {
								break;
							}
						}
					}
					if (end != null) {
						end++;
						return createRange(start, end, document);
					}
				}
			}
		}
		return null;
	}

	/**
	 * Returns the text content range and null otherwise.
	 *
	 * @param text the DOM text node..
	 * @return the text content range and null otherwise.
	 */
	public static Range selectText(DOMText text) {
		return selectText(text, text.getOwnerDocument());
	}

	private static Range selectText(DOMText text, DOMDocument document) {
		return createRange(text.getStartContent(), text.getEndContent(), document);
	}

	public static Range selectContent(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node != null) {
			if (node.isElement()) {
				DOMElement element = (DOMElement) node;
				if (node.hasChildNodes()) {
					return createRange(element.getStartTagCloseOffset() + 1, element.getEndTagOpenOffset(), document);
				}
				// node has NO content (ex: <root></root>, select the start tag
				return selectStartTagName(node);
			} else if (node.isText()) {
				DOMText text = (DOMText) node;
				return selectText(text, document);
			}
		}
		return null;
	}

	/**
	 * Returns the range covering the trimmed text belonging to the node located at
	 * offset.
	 *
	 * This method assumes that the node located at offset only contains text.
	 *
	 * For example, if the node located at offset is:
	 *
	 * <a> hello
	 *
	 * </a>
	 *
	 * the returned range will cover only "hello".
	 *
	 * @param offset
	 * @param document
	 * @return range covering the trimmed text belonging to the node located at
	 *         offset
	 */
	public static Range selectTrimmedText(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node == null || !node.isElement()) {
			return null;
		}

		DOMElement element = (DOMElement) node;

		if (DOMUtils.containsTextOnly(element)) {
			DOMNode textNode = (DOMNode) element.getFirstChild();
			String text = element.getFirstChild().getTextContent();

			int startOffset = textNode.getStart();
			int endOffset = textNode.getEnd();

			if (!StringUtils.isWhitespace(text)) {
				startOffset += StringUtils.getFrontWhitespaceLength(text);
				endOffset -= StringUtils.getTrailingWhitespaceLength(text);
			}

			try {
				Position startPosition = document.positionAt(startOffset);
				Position endPosition = document.positionAt(endOffset);
				return new Range(startPosition, endPosition);
			} catch (BadLocationException e) {
				return null;
			}
		}

		return null;
	}

	// ------------ DTD selection

	public static Range selectDTDElementDeclAt(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node != null && node.isDTDElementDecl()) {
			return createRange(node.getStart(), node.getEnd(), document);
		}
		return null;
	}

	/**
	 * Will give the range for the last VALID DTD Decl parameter at 'offset'. An
	 * unrecognized Parameter is not considered VALID,
	 *
	 * eg: "<!ELEMENT elementName (content) UNRECOGNIZED_CONTENT" will give the
	 * range of 1 character length, after '(content)'
	 */
	public static Range getLastValidDTDDeclParameter(int offset, DOMDocument document, boolean selectWholeParameter) {
		DOMNode node = document.findNodeAt(offset);
		if (node instanceof DTDDeclNode) {
			DTDDeclNode decl = (DTDDeclNode) node;
			List<DTDDeclParameter> params = decl.getParameters();
			DTDDeclParameter finalParam;
			if (params == null || params.isEmpty()) {
				return createRange(decl.declType.getStart(), decl.declType.getEnd(), document);
			}
			if (decl.unrecognized != null && decl.unrecognized.equals(params.get(params.size() - 1))) {
				if (params.size() > 1) { // not only an unrecognized parameter
					finalParam = params.get(params.size() - 2);
				} else {
					finalParam = decl.declType; // no valid parameters
				}
			} else {
				finalParam = params.get(params.size() - 1);
			}
			if (selectWholeParameter) {
				return createRange(finalParam.getStart(), finalParam.getEnd(), document);
			}
			return createRange(finalParam.getEnd(), finalParam.getEnd() + 1, document);
		}
		return null;
	}

	public static Range getLastValidDTDDeclParameter(int offset, DOMDocument document) {
		return getLastValidDTDDeclParameter(offset, document, false);
	}

	/**
	 * Will give the range for the last VALID DTD Decl parameter at 'offset'. An
	 * unrecognized Parameter is not considered VALID,
	 *
	 * eg: <!ELEMENT elementName (content) UNRECOGNIZED_CONTENT will give the range
	 * 1 character after '(content)'
	 */
	public static Range getLastValidDTDDeclParameterOrUnrecognized(int offset, DOMDocument document) {
		return getLastValidDTDDeclParameterOrUnrecognized(offset, document, false);
	}

	public static Range getLastValidDTDDeclParameterOrUnrecognized(int offset, DOMDocument document,
			boolean selectWholeParameter) {
		DOMNode node = document.findNodeBefore(offset);
		if (node instanceof DTDDeclNode) {
			DTDDeclNode decl = (DTDDeclNode) node;
			if (decl instanceof DTDAttlistDecl) {
				DTDAttlistDecl attlist = (DTDAttlistDecl) decl;
				List<DTDAttlistDecl> internal = attlist.getInternalChildren();
				if (internal != null && !internal.isEmpty()) {
					decl = internal.get(internal.size() - 1); // get last internal decl
				}
			}
			List<DTDDeclParameter> params = decl.getParameters();
			if (params == null || params.isEmpty()) {
				return createRange(decl.declType.getStart(), decl.declType.getEnd(), document);
			}
			DTDDeclParameter finalParam = params.get(params.size() - 1);
			if (decl.unrecognized != null && decl.unrecognized.equals(finalParam)) {
				return createRange(finalParam.getStart(), finalParam.getEnd(), document);
			}
			if (selectWholeParameter) {
				return createRange(finalParam.getStart(), finalParam.getEnd(), document);
			}
			return createRange(finalParam.getEnd(), finalParam.getEnd() + 1, document);
		}
		return null;
	}

	/**
	 * Will give the range for the last DTD Decl parameter at 'offset'. An
	 * unrecognized Parameter is considered as well.
	 *
	 * eg: <!ELEMENT elementName (content) UNRECOGNIZED_CONTENT will give the range
	 * 1 character after '(content)'
	 */
	public static Range getLastDTDDeclParameter(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node instanceof DTDDeclNode) {
			DTDDeclNode decl = (DTDDeclNode) node;
			List<DTDDeclParameter> params = decl.getParameters();
			DTDDeclParameter lastParam;
			if (params != null && !params.isEmpty()) {
				lastParam = params.get(params.size() - 1);
				return createRange(lastParam.getStart(), lastParam.getEnd(), document);
			}
		}
		return null;
	}

	public static Range selectDTDDeclTagNameAt(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node instanceof DTDDeclNode) {
			DTDDeclNode declNode = (DTDDeclNode) node;
			if (declNode.declType != null) {
				return createRange(declNode.declType.getStart(), declNode.declType.getEnd(), document);
			}
		}
		return null;
	}

	/**
	 * Returns the range of the declared name (e.g. 'root' in
	 * {@code <!ELEMENT root ...>}) for the DTD declaration node at the given
	 * offset.
	 *
	 * @param offset   the offset within the DTD declaration.
	 * @param document the DOM document.
	 * @return the range of the declared name, or null if not found.
	 */
	public static Range selectDTDDeclNameAt(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node instanceof DTDDeclNode) {
			DTDDeclNode declNode = (DTDDeclNode) node;
			DTDDeclParameter nameParam = declNode.getNameParameter();
			if (nameParam != null) {
				return createRange(nameParam.getStart(), nameParam.getEnd(), document);
			}
		}
		return null;
	}

	/**
	 * Returns the range of the given attribute name within the ATTLIST declaration
	 * at the given offset, searching both the root declaration and its internal
	 * children.
	 *
	 * @param attrName the attribute name to find.
	 * @param offset   the offset within the ATTLIST declaration.
	 * @param document the DOM document.
	 * @return the range of the matching attribute name, or null if not found.
	 */
	public static Range selectAttlistAttributeAt(String attrName, int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node instanceof DTDAttlistDecl) {
			DTDAttlistDecl attlist = (DTDAttlistDecl) node;
			if (attrName.equals(attlist.getAttributeName()) && attlist.attributeName != null) {
				return createRange(attlist.attributeName.getStart(), attlist.attributeName.getEnd(), document);
			}
			List<DTDAttlistDecl> internalChildren = attlist.getInternalChildren();
			if (internalChildren != null) {
				for (DTDAttlistDecl child : internalChildren) {
					if (attrName.equals(child.getAttributeName()) && child.attributeName != null) {
						return createRange(child.attributeName.getStart(), child.attributeName.getEnd(), document);
					}
				}
			}
		}
		return null;
	}

	/**
	 * Returns the range of the attribute value (e.g. {@code "four"}) in the
	 * ATTLIST declaration at the given offset.
	 *
	 * <p>
	 * Example: {@code <!ATTLIST root status (one|two|three) "four">} →
	 * highlights {@code "four"}.
	 * </p>
	 *
	 * @param offset   the offset within the ATTLIST declaration.
	 * @param document the DOM document.
	 * @return the range of the attribute value, or null if not found.
	 */
	public static Range selectAttlistAttributeValueAt(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node instanceof DTDAttlistDecl) {
			DTDAttlistDecl attlist = (DTDAttlistDecl) node;
			if (attlist.attributeValue != null) {
				return createRange(attlist.attributeValue.getStart(), attlist.attributeValue.getEnd(), document);
			}
			List<DTDAttlistDecl> internalChildren = attlist.getInternalChildren();
			if (internalChildren != null) {
				for (DTDAttlistDecl child : internalChildren) {
					if (child.attributeValue != null) {
						return createRange(child.attributeValue.getStart(), child.attributeValue.getEnd(), document);
					}
				}
			}
		}
		return null;
	}

	/**
	 * Returns the range of the second (duplicate) occurrence of a token in an
	 * ATTLIST enumeration type, including the preceding {@code |} for clean
	 * removal.
	 *
	 * <p>
	 * Example: {@code (one|two|one)} with tokenName {@code "one"} → highlights
	 * {@code |one} (the duplicate).
	 * </p>
	 *
	 * @param tokenName the duplicate token name to find.
	 * @param offset    the offset within the ATTLIST declaration.
	 * @param document  the DOM document.
	 * @return the range of the duplicate token, or null if not found.
	 */
	public static Range selectDuplicateEnumTokenAt(String tokenName, int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (!(node instanceof DTDAttlistDecl)) {
			return null;
		}
		DTDAttlistDecl attlist = (DTDAttlistDecl) node;
		List<DTDAttlistDecl> children = attlist.getInternalChildren();
		if (children != null) {
			for (DTDAttlistDecl child : children) {
				Range r = findDuplicateTokenInType(child, tokenName, document);
				if (r != null) {
					return r;
				}
			}
		}
		return findDuplicateTokenInType(attlist, tokenName, document);
	}

	/**
	 * Scans the attribute type text of the given ATTLIST declaration for the
	 * second occurrence of {@code tokenName}, returning a range that includes
	 * the preceding {@code |} delimiter.
	 */
	private static Range findDuplicateTokenInType(DTDAttlistDecl attlist, String tokenName, DOMDocument document) {
		if (attlist.attributeType == null) {
			return null;
		}
		CharSequence text = document.getTextSequence();
		int start = attlist.attributeType.getStart();
		int end = attlist.attributeType.getEnd();
		int found = 0;
		int wordStart = -1;
		for (int i = start; i < end; i++) {
			char c = text.charAt(i);
			if (c == '(' || c == '|' || c == ')' || c == ' ') {
				if (wordStart != -1) {
					int wordLen = i - wordStart;
					if (wordLen == tokenName.length()) {
						boolean match = true;
						for (int j = 0; j < wordLen; j++) {
							if (text.charAt(wordStart + j) != tokenName.charAt(j)) {
								match = false;
								break;
							}
						}
						if (match) {
							found++;
							if (found >= 2) {
								// Include the preceding '|' for clean removal
								int rangeStart = wordStart;
								if (rangeStart > start && text.charAt(rangeStart - 1) == '|') {
									rangeStart--;
								}
								return createRange(rangeStart, i, document);
							}
						}
					}
					wordStart = -1;
				}
			} else {
				if (wordStart == -1) {
					wordStart = i;
				}
			}
		}
		return null;
	}

	/**
	 * Returns the range of the second (duplicate) occurrence of
	 * {@code typeName} in a mixed content model, including the preceding
	 * {@code |} separator.
	 *
	 * <pre>
	 * &lt;!ELEMENT root (#PCDATA|item|item)*&gt;
	 *                              |--| ← returned range (without preceding '|')
	 * </pre>
	 *
	 * @param typeName    the duplicate element type name (e.g. {@code "item"}).
	 * @param elementDecl the {@code <!ELEMENT>} declaration containing the
	 *                    mixed content model.
	 * @param document    the DOM document.
	 * @return the range covering {@code |typeName} for the second occurrence,
	 *         or {@code null} if not found.
	 */
	public static Range selectDuplicateMixedContentType(String typeName, DTDElementDecl elementDecl,
			DOMDocument document) {
		if (elementDecl.content == null) {
			return null;
		}
		CharSequence text = document.getTextSequence();
		int start = elementDecl.content.getStart();
		int end = elementDecl.content.getEnd();
		int found = 0;
		int wordStart = -1;
		for (int i = start; i < end; i++) {
			char c = text.charAt(i);
			if (c == '(' || c == '|' || c == ')' || c == '*' || c == ' ' || c == '#') {
				if (wordStart != -1) {
					int wordLen = i - wordStart;
					if (wordLen == typeName.length()) {
						boolean match = true;
						for (int j = 0; j < wordLen; j++) {
							if (text.charAt(wordStart + j) != typeName.charAt(j)) {
								match = false;
								break;
							}
						}
						if (match) {
							found++;
							if (found >= 2) {
								return createRange(wordStart, i, document);
							}
						}
					}
					wordStart = -1;
				}
			} else {
				if (wordStart == -1) {
					wordStart = i;
				}
			}
		}
		return null;
	}

	/**
	 * Returns the range of the last content parameter in a {@code <!ELEMENT>}
	 * declaration. For single-parameter declarations, returns the element name;
	 * for multi-parameter declarations, returns the content model.
	 *
	 * <p>
	 * Example: {@code <!ELEMENT root (bar>} → highlights {@code (bar}.
	 * </p>
	 */
	public static Range getElementDeclMissingContentOrCategory(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node instanceof DTDElementDecl) {
			DTDElementDecl declNode = (DTDElementDecl) node;
			List<DTDDeclParameter> params = declNode.getParameters();
			if (params.isEmpty()) {
				return null;
			}
			if (params.size() == 1) {
				DTDDeclParameter param = params.get(0);
				return createRange(param.getStart(), param.getEnd(), document);
			} else {
				return createRange(params.get(1).getStart(), params.get(1).getEnd(), document);
			}
		}
		return null;
	}
	
	public static Range selectParameterNameFromGivenName(String parameterName, DTDDeclNode declNode) {
		List<DTDDeclParameter> parameters = declNode.getParameters();
		for (DTDDeclParameter parameter : parameters) {
			if (parameterName.equals(parameter.getParameter())) {
				return createRange(parameter.getStart(), parameter.getEnd(), declNode.getOwnerDocument());
			}
		}
		return null;
	}

	// ------------ Other selection

	/**
	 * Returns the range for the given <code>node</code>.
	 *
	 * @param node the node
	 * @return the range for the given <code>node</code>.
	 */
	public static Range createRange(DOMRange range) {
		return createRange(range.getStart(), range.getEnd(), range.getOwnerDocument());
	}

	public static Range createRange(int startOffset, int endOffset, DOMDocument document) {
		try {
			return new Range(document.positionAt(startOffset), document.positionAt(endOffset));
		} catch (BadLocationException e) {
			LOGGER.log(Level.SEVERE, "While creating Range the Offset was a BadLocation", e);
			return null;
		}
	}

	/**
	 * Returns the location link for the given <code>origin</code> and
	 * <code>target</code> nodes.
	 *
	 * @param origin the origin node.
	 * @param target the target node.
	 * @return the location link for the given <code>origin</code> and
	 *         <code>target</code> nodes.
	 */
	public static LocationLink createLocationLink(DOMRange origin, DOMRange target) {
		Range originSelectionRange = createSelectionRange(origin);
		return createLocationLink(originSelectionRange, target);
	}

	/**
	 * Returns the selection range for the given <code>origin</code> node.
	 *
	 * @param origin the origin node.
	 * @return the selection range for the given <code>origin</code> node.
	 */
	public static Range createSelectionRange(DOMRange origin) {
		if (origin instanceof DOMElement) {
			return selectStartTagName((DOMElement) origin);
		}
		return XMLPositionUtility.createRange(origin);
	}

	/**
	 * Returns the location link for the given <code>origin</code> and
	 * <code>target</code> nodes.
	 *
	 * @param origin the origin node.
	 * @param target the target node.
	 * @return the location link for the given <code>origin</code> and
	 *         <code>target</code> nodes.
	 */
	public static LocationLink createLocationLink(Range origin, DOMRange target) {
		Range targetRange = XMLPositionUtility.createRange(target);
		Range targetSelectionRange = targetRange;
		DOMDocument targetDocument = target.getOwnerDocument();
		return new LocationLink(targetDocument.getDocumentURI(), targetRange, targetSelectionRange, origin);
	}

	/**
	 * Returns the location link for the given <code>origin</code> and
	 * <code>target</code> nodes.
	 *
	 * @param origin the origin node.
	 * @param target the target node.
	 * @return the location link for the given <code>origin</code> and
	 *         <code>target</code> nodes.
	 */
	public static LocationLink createLocationLink(Range origin, TargetRange target) {
		Range targetRange = target.getTargetRange();
		Range targetSelectionRange = targetRange;
		return new LocationLink(target.getTargetURI(), targetRange, targetSelectionRange, origin);
	}

	/**
	 * Returns the location for the given <code>target</code> node.
	 *
	 * @param target the target node.
	 * @return the location for the given <code>target</code> node.
	 */
	public static Location createLocation(DOMRange target) {
		DOMDocument targetDocument = target.getOwnerDocument();
		Range targetRange = XMLPositionUtility.createRange(target.getStart(), target.getEnd(), targetDocument);
		return new Location(targetDocument.getDocumentURI(), targetRange);
	}

	/**
	 * Create a document link
	 *
	 * @param target   The range in the document that should be the link
	 * @param location URI where the link should point
	 * @param adjust   <code>true</code> means the first and last character of
	 *                 <code>target</code> will not be a part of the link.
	 * @return A DocumentLink over the range <code>target</code> that points to
	 *         <code>location</code>.
	 * @throws BadLocationException if <code>target</code> is out of the bounds of
	 *                              the document
	 */
	public static DocumentLink createDocumentLink(DOMRange target, String location, boolean adjust)
			throws BadLocationException {
		DOMDocument document = target.getOwnerDocument();
		int startOffset = target.getStart() + (adjust ? 1 : 0);
		int endOffset = target.getEnd() - (adjust ? 1 : 0);
		if (startOffset == endOffset) {
			throw new IllegalArgumentException("empty range");
		}
		Position start = document.positionAt(startOffset);
		Position end = document.positionAt(endOffset);
		return new DocumentLink(new Range(start, end), location);
	}

	/**
	 * Returns the range covering the first child of the node located at offset.
	 *
	 * Returns null if node is not a DOMElement, or if a node does not exist at
	 * offset.
	 *
	 * @param offset
	 * @param document
	 * @return range covering the first child of the node located at offset
	 */
	public static Range selectFirstChild(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node == null || !node.isElement()) {
			return null;
		}

		DOMElement element = (DOMElement) node;
		DOMNode child = element.getFirstChild();

		if (child == null) {
			return null;
		}

		int startOffset = child.getStart();
		int endOffset = child.getEnd();

		try {
			Position startPosition = document.positionAt(startOffset);
			Position endPosition = document.positionAt(endOffset);
			return new Range(startPosition, endPosition);
		} catch (BadLocationException e) {
			return null;
		}
	}

	public static Range selectWholeTag(int offset, DOMDocument document) {
		DOMNode node = document.findNodeAt(offset);
		if (node != null) {
			return createRange(node.getStart(), node.getEnd(), document);
		}
		return null;
	}

	public static boolean doesTagCoverPosition(Range startTagRange, Range endTagRange, Position position) {
		return startTagRange != null && covers(startTagRange, position)
				|| endTagRange != null && covers(endTagRange, position);
	}

	public static boolean covers(Range range, Position position) {
		return isBeforeOrEqual(range.getStart(), position) && isBeforeOrEqual(position, range.getEnd());
	}

	public static boolean isBeforeOrEqual(Position pos1, Position pos2) {
		return pos1.getLine() < pos2.getLine()
				|| (pos1.getLine() == pos2.getLine() && pos1.getCharacter() <= pos2.getCharacter());
	}

	public static Range getTagNameRange(TokenType tokenType, int startOffset, DOMDocument xmlDocument) {

		Scanner scanner = XMLScanner.createScanner(xmlDocument.getTextSequence(), startOffset);

		TokenType token = scanner.scan();
		while (token != TokenType.EOS && token != tokenType) {
			token = scanner.scan();
		}
		if (token != TokenType.EOS) {
			try {
				return new Range(xmlDocument.positionAt(scanner.getTokenOffset()),
						xmlDocument.positionAt(scanner.getTokenEnd()));
			} catch (BadLocationException e) {
				LOGGER.log(Level.SEVERE,
						"While creating Range in XMLHighlighting the Scanner's Offset was a BadLocation", e);
				return null;
			}
		}
		return null;
	}

	public static Location toLocation(LocationLink locationLink) {
		return new Location(locationLink.getTargetUri(), locationLink.getTargetRange());
	}

	public static Position getMatchingTagPosition(DOMDocument xmlDocument, Position position) {
		try {
			int offset = xmlDocument.offsetAt(position);
			DOMNode node = xmlDocument.findNodeAt(offset);

			if (node.isElement()) {
				DOMElement element = (DOMElement) node;

				if (!element.hasEndTag() || element.isSelfClosed() || !element.hasStartTag()) {
					return null;
				}
				int tagNameLength = element.getTagName().length();
				int startTagNameStart = element.getStartTagOpenOffset() + 1;
				int startTagNameEnd = startTagNameStart + tagNameLength;
				int endTagNameStart = element.getEndTagOpenOffset() + 2;
				int endTagNameEnd = endTagNameStart + tagNameLength;

				if (offset <= startTagNameEnd && offset >= startTagNameStart) {
					int mirroredCursorOffset = endTagNameStart + (offset - startTagNameStart);
					return xmlDocument.positionAt(mirroredCursorOffset);
				} else {
					if (offset >= endTagNameStart && offset <= endTagNameEnd) {
						int mirroredCursorOffset = startTagNameStart + (offset - endTagNameStart);
						return xmlDocument.positionAt(mirroredCursorOffset);
					}
				}
			}
		} catch (BadLocationException e) {
			return null;
		}
		return null;
	}

	/**
	 * Select the value from the start/end node without quote.
	 *
	 * For the given attr value:
	 *
	 * <p>
	 * <element attr="value" />
	 * </p>
	 *
	 * it will return <element attr="|value|" /> range without ".
	 *
	 * @param node the DOM node.
	 *
	 * @return the value from the start/end node without quote.
	 */
	public static Range selectValueWithoutQuote(DOMRange node) {
		DOMDocument document = node.getOwnerDocument();
		return createRange(node.getStart() + 1, node.getEnd() - 1, document);
	}

}
