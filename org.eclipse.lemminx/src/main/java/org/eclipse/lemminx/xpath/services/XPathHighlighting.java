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

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lemminx.xpath.XPathContextManager;
import org.eclipse.lsp4j.DocumentHighlight;
import org.eclipse.lsp4j.DocumentHighlightKind;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * XPath document-highlighting feature.
 *
 * <ul>
 * <li>XPath → XSD: cursor on a step name highlights the schema
 * declaration.</li>
 * <li>XSD → XPath: cursor on {@code name=} of xs:element/xs:attribute
 * highlights XPath usages.</li>
 * </ul>
 */
public class XPathHighlighting {

	private final XPathContextManager contextManager;

	public XPathHighlighting(XPathContextManager contextManager) {
		this.contextManager = contextManager;
	}

	public List<DocumentHighlight> findDocumentHighlights(DOMNode node, int offset, CancelChecker cancelChecker) {
		DOMDocument doc = node != null ? node.getOwnerDocument() : null;
		if (doc == null) {
			return Collections.emptyList();
		}

		// Direction 4: XSLT function declaration → XPath function calls
		DOMAttr xslFuncNameAttr = extractXSLFunctionDeclNameAttr(node, offset);
		if (xslFuncNameAttr != null) {
			String funcName = xslFuncNameAttr.getValue();
			List<DocumentHighlight> results = new ArrayList<>();
			// Highlight the declaration itself (Write kind)
			Range declRange = XMLPositionUtility.selectAttributeValue(xslFuncNameAttr, true);
			results.add(new DocumentHighlight(declRange, DocumentHighlightKind.Write));
			// Highlight all calls to this function in XPath expressions
			results.addAll(findFunctionCallsInXPath(funcName, doc));
			return results;
		}

		// Direction 3: XSLT variable/parameter declaration → XPath references
		DOMAttr xslVarNameAttr = extractXSLVarDeclNameAttr(node, offset);
		if (xslVarNameAttr != null) {
			String varName = xslVarNameAttr.getValue();
			List<DocumentHighlight> results = new ArrayList<>();
			// Highlight the declaration itself (Write kind)
			Range declRange = XMLPositionUtility.selectAttributeValue(xslVarNameAttr, true);
			results.add(new DocumentHighlight(declRange, DocumentHighlightKind.Write));
			// Highlight all references to this variable in XPath expressions
			results.addAll(findVariableReferencesInXPath(varName, doc));
			return results;
		}

		// Direction 2: XSD (xs:element/@name, xs:attribute/@name) → XPath
		DOMAttr nameAttr = extractXSDDeclNameAttr(node, offset);
		if (nameAttr != null) {
			List<DocumentHighlight> results = new ArrayList<>();
			// Highlight attribute name (ex: <xs:element name="[price]"
			Range declRange = XMLPositionUtility.selectAttributeValue(nameAttr, true);
			results.add(new DocumentHighlight(declRange, DocumentHighlightKind.Write));
			// Highlight all founded XPath section name (ex : /order/[price])
			String xsdDeclName = nameAttr.getValue();
			findXPathUsages(xsdDeclName, doc, results);
			return results;
		}

		// Direction 1: XPath → XSD/XSLT variable
		DOMAttr attr = findAttrAt(node, offset);
		return doHighlight(attr, offset);
	}

	private static DOMAttr extractXSLFunctionDeclNameAttr(DOMNode node, int offset) {
		DOMAttr nameAttr = null;
		DOMElement elem = null;

		if (node.isAttribute() && "name".equals(((DOMAttr) node).getLocalName())) {
			nameAttr = (DOMAttr) node;
			elem = (DOMElement) nameAttr.getOwnerElement();
		} else if (node.isElement()) {
			elem = (DOMElement) node;
			DOMAttr candidate = elem.getAttributeNode("name");
			if (candidate != null) {
				DOMRange r = candidate.getNodeAttrValue();
				if (r != null && offset >= r.getStart() && offset < r.getEnd()) {
					nameAttr = candidate;
				}
			}
		}

		if (nameAttr == null || elem == null) {
			return null;
		}

		String localName = elem.getLocalName();
		if (!"function".equals(localName)) {
			return null;
		}
		String xslNs = "http://www.w3.org/1999/XSL/Transform";
		if (!xslNs.equals(elem.getNamespaceURI())) {
			return null;
		}
		return nameAttr;
	}

	private static DOMAttr extractXSLVarDeclNameAttr(DOMNode node, int offset) {
		DOMAttr nameAttr = null;
		DOMElement elem = null;

		if (node.isAttribute() && "name".equals(((DOMAttr) node).getLocalName())) {
			nameAttr = (DOMAttr) node;
			elem = (DOMElement) nameAttr.getOwnerElement();
		} else if (node.isElement()) {
			elem = (DOMElement) node;
			DOMAttr candidate = elem.getAttributeNode("name");
			if (candidate != null) {
				DOMRange r = candidate.getNodeAttrValue();
				if (r != null && offset >= r.getStart() && offset < r.getEnd()) {
					nameAttr = candidate;
				}
			}
		}

		if (nameAttr == null || elem == null) {
			return null;
		}

		String localName = elem.getLocalName();
		if (!"variable".equals(localName) && !"param".equals(localName)) {
			return null;
		}
		String xslNs = "http://www.w3.org/1999/XSL/Transform";
		if (!xslNs.equals(elem.getNamespaceURI())) {
			return null;
		}
		return nameAttr;
	}

	private static DOMAttr extractXSDDeclNameAttr(DOMNode node, int offset) {
		DOMAttr nameAttr = null;
		DOMElement elem = null;

		if (node.isAttribute() && "name".equals(((DOMAttr) node).getLocalName())) {
			nameAttr = (DOMAttr) node;
			elem = (DOMElement) nameAttr.getOwnerElement();
		} else if (node.isElement()) {
			elem = (DOMElement) node;
			DOMAttr candidate = elem.getAttributeNode("name");
			if (candidate != null) {
				DOMRange r = candidate.getNodeAttrValue();
				if (r != null && offset >= r.getStart() && offset < r.getEnd()) {
					nameAttr = candidate;
				}
			}
		}

		if (nameAttr == null || elem == null) {
			return null;
		}

		String localName = elem.getLocalName();
		if (!"element".equals(localName) && !"attribute".equals(localName)) {
			return null;
		}
		String xsdNs = "http://www.w3.org/2001/XMLSchema";
		if (!xsdNs.equals(elem.getNamespaceURI())) {
			return null;
		}
		return nameAttr;
	}

	private static DOMAttr findAttrAt(DOMNode node, int offset) {
		if (node.isAttribute()) {
			return (DOMAttr) node;
		}
		if (node.isElement()) {
			DOMAttr a = node.findAttrAt(offset);
			if (a != null) {
				return a;
			}
		}
		DOMNode parent = node.getParentNode();
		if (parent != null && parent.isElement()) {
			return parent.findAttrAt(offset);
		}
		return null;
	}

	private List<DocumentHighlight> doHighlight(DOMAttr attr, int offset) {
		DOMDocument doc = attr != null ? attr.getOwnerDocument() : null;
		if (doc == null || contextManager.getProvider(attr) == null) {
			return Collections.emptyList();
		}

		XPathSymbol symbol = XPathSymbol.findAt(attr, offset);
		if (symbol == null) {
			return Collections.emptyList();
		}

		List<DocumentHighlight> results = new ArrayList<>();

		// Handle function highlighting
		if (symbol.getKind() == XPathSymbol.Kind.FUNCTION) {
			// Add clicked range (Read) first for functions
			int rangeStart = symbol.getStart();
			Range clickedRange = XMLPositionUtility.createRange(rangeStart, symbol.getEnd(), doc);
			results.add(new DocumentHighlight(clickedRange, DocumentHighlightKind.Read));
			highlightFunctionReferences(attr, doc, symbol.getLocalName(), results);
			return results;
		}

		// Handle variable/parameter highlighting
		if (symbol.getKind() == XPathSymbol.Kind.VARIABLE) {
			// Add clicked range (Read) first for variables
			int rangeStart = symbol.getFullStart();
			Range clickedRange = XMLPositionUtility.createRange(rangeStart, symbol.getEnd(), doc);
			results.add(new DocumentHighlight(clickedRange, DocumentHighlightKind.Read));
			highlightVariableReferences(attr, doc, symbol.getLocalName(), results);
			return results;
		}

		// For elements/attributes: add all XPath usages (Read), then declaration
		// (Write)
		String stepName = symbol.getLocalName();
		String xpathPrefix = symbol.getPathPrefix();
		boolean isAttribute = symbol.getKind() == XPathSymbol.Kind.ATTRIBUTE;

		// Add all XPath usages (Read kind) - includes the clicked one first
		findXPathUsages(stepName, doc, results);

		// Then find declaration (Write kind - XSD declaration)
		contextManager.findDefinition(attr, xpathPrefix, stepName, isAttribute, range -> {
			if (range.getOwnerDocument() == doc) {
				Range lspRange = XMLPositionUtility.createRange(range.getStart(), range.getEnd(), doc);
				results.add(new DocumentHighlight(lspRange, DocumentHighlightKind.Write));
			}
		});

		return results;
	}

	private void highlightFunctionReferences(DOMAttr attr, DOMDocument doc, String funcName,
			List<DocumentHighlight> results) {
		// Find the function definition in XSLT provider
		contextManager.findDefinition(attr, "", funcName, false, range -> {
			if (range.getOwnerDocument() == doc) {
				Range lspRange = XMLPositionUtility.createRange(range.getStart(), range.getEnd(), doc);
				results.add(new DocumentHighlight(lspRange, DocumentHighlightKind.Write));
			}
		});

		// Highlight all references to this function in XPath attributes
		collectFunctionUsages(doc, funcName, results);
	}

	private void collectFunctionUsages(DOMNode node, String funcName, List<DocumentHighlight> results) {
		if (node == null) {
			return;
		}
		if (node.isElement()) {
			for (DOMAttr attr : node.attributes()) {
				if (contextManager.getProvider(attr) != null) {
					XPathSymbol.visit(attr, EnumSet.of(XPathSymbol.Kind.FUNCTION), symbol -> {
						if (funcName.equals(symbol.getLocalName()) || funcName.equals(symbol.getQualifiedName())) {
							DOMDocument doc = attr.getOwnerDocument();
							if (doc != null) {
								Range range = XMLPositionUtility.createRange(symbol.getStart(), symbol.getEnd(), doc);
								results.add(new DocumentHighlight(range, DocumentHighlightKind.Read));
							}
						}
						return true;
					});
				}
			}
		}
		DOMNode child = node.getFirstChild();
		while (child != null) {
			collectFunctionUsages(child, funcName, results);
			child = child.getNextSibling();
		}
	}

	private void highlightVariableReferences(DOMAttr attr, DOMDocument doc, String varName,
			List<DocumentHighlight> results) {
		// Find the variable/parameter definition in XSLT provider
		contextManager.findDefinition(attr, "", "$" + varName, false, range -> {
			if (range.getOwnerDocument() == doc) {
				Range lspRange = XMLPositionUtility.createRange(range.getStart(), range.getEnd(), doc);
				results.add(new DocumentHighlight(lspRange, DocumentHighlightKind.Write));
			}
		});

		// Highlight all references to this variable in XPath attributes
		collectVariableUsages(doc, varName, results);
	}

	private void collectVariableUsages(DOMNode node, String varName, List<DocumentHighlight> results) {
		if (node == null) {
			return;
		}
		if (node.isElement()) {
			for (DOMAttr attr : node.attributes()) {
				if (contextManager.getProvider(attr) != null) {
					XPathSymbol.visit(attr, EnumSet.of(XPathSymbol.Kind.VARIABLE), symbol -> {
						if (varName.equals(symbol.getLocalName())) {
							DOMDocument doc = attr.getOwnerDocument();
							if (doc != null) {
								// Include $ in the range
								Range range = XMLPositionUtility.createRange(symbol.getFullStart(), symbol.getEnd(),
										doc);
								results.add(new DocumentHighlight(range, DocumentHighlightKind.Read));
							}
						}
						return true;
					});
				}
			}
		}
		DOMNode child = node.getFirstChild();
		while (child != null) {
			collectVariableUsages(child, varName, results);
			child = child.getNextSibling();
		}
	}

	private void collectFunctionCalls(DOMNode node, String funcName, List<DocumentHighlight> results) {
		if (node == null) {
			return;
		}
		if (node.isElement()) {
			for (DOMAttr attr : node.attributes()) {
				if (contextManager.getProvider(attr) != null) {
					XPathSymbol.visit(attr, EnumSet.of(XPathSymbol.Kind.FUNCTION), symbol -> {
						if (funcName.equals(symbol.getLocalName()) || funcName.equals(symbol.getQualifiedName())) {
							DOMDocument doc = attr.getOwnerDocument();
							if (doc != null) {
								Range range = XMLPositionUtility.createRange(symbol.getStart(), symbol.getEnd(), doc);
								results.add(new DocumentHighlight(range, DocumentHighlightKind.Read));
							}
						}
						return true;
					});
				}
			}
		}
		DOMNode child = node.getFirstChild();
		while (child != null) {
			collectFunctionCalls(child, funcName, results);
			child = child.getNextSibling();
		}
	}

	private List<DocumentHighlight> findFunctionCallsInXPath(String funcName, DOMDocument doc) {
		if (funcName == null || funcName.isEmpty() || doc == null) {
			return Collections.emptyList();
		}
		List<DocumentHighlight> results = new ArrayList<>();
		collectFunctionCalls(doc, funcName, results);
		return results;
	}

	private List<DocumentHighlight> findVariableReferencesInXPath(String varName, DOMDocument doc) {
		if (varName == null || varName.isEmpty() || doc == null) {
			return Collections.emptyList();
		}
		List<DocumentHighlight> results = new ArrayList<>();
		collectVariableUsages(doc, varName, results);
		return results;
	}

	private void findXPathUsages(String name, DOMDocument doc, List<DocumentHighlight> results) {
		if (name == null || name.isEmpty() || doc == null) {
			return;
		}
		// First add the XSD declaration (Write) - will be added by plugin
		// Then add XPath usages (Read)
		collectElementUsages(doc, name, results);
	}

	private void collectElementUsages(DOMNode node, String name, List<DocumentHighlight> results) {
		if (node == null) {
			return;
		}
		if (node.isElement()) {
			for (DOMAttr attr : node.attributes()) {
				if (contextManager.getProvider(attr) != null) {
					XPathSymbol.visit(attr, EnumSet.of(XPathSymbol.Kind.ELEMENT, XPathSymbol.Kind.ATTRIBUTE),
							symbol -> {
								if (name.equals(symbol.getLocalName())) {
									DOMDocument doc = attr.getOwnerDocument();
									if (doc != null) {
										// Include @ for attributes
										int rangeStart = symbol.getKind() == XPathSymbol.Kind.ATTRIBUTE
												? symbol.getFullStart()
												: symbol.getStart();
										Range range = XMLPositionUtility.createRange(rangeStart, symbol.getEnd(), doc);
										results.add(new DocumentHighlight(range, DocumentHighlightKind.Read));
									}
								}
								return true;
							});
				}
			}
		}
		DOMNode child = node.getFirstChild();
		while (child != null) {
			collectElementUsages(child, name, results);
			child = child.getNextSibling();
		}
	}
}
