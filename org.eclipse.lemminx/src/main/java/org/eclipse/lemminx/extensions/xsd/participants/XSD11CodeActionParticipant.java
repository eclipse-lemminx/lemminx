/*******************************************************************************
* Copyright (c) 2026 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.extensions.xsd.participants;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.lemminx.commons.BadLocationException;
import org.eclipse.lemminx.commons.CodeActionFactory;
import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.extensions.contentmodel.model.ContentModelManager;
import org.eclipse.lemminx.extensions.contentmodel.settings.SchemaVersion;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLSchemaSettings;
import org.eclipse.lemminx.extensions.xsd.utils.XSDProcessingOptions;
import org.eclipse.lemminx.extensions.xsd.utils.XSDVersionUtils;
import org.eclipse.lemminx.services.extensions.codeaction.ICodeActionParticipant;
import org.eclipse.lemminx.services.extensions.codeaction.ICodeActionRequest;
import org.eclipse.lemminx.utils.DOMUtils;
import org.eclipse.lemminx.utils.XMLPositionUtility;
import org.eclipse.lsp4j.CodeAction;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.jsonrpc.CancelChecker;

/**
 * Code action which declares <code>vc:minVersion="1.1"</code> in an XML Schema
 * that uses XML Schema 1.1 constructs or built-in types, so that it is no
 * longer processed with XML Schema 1.0.
 */
public class XSD11CodeActionParticipant implements ICodeActionParticipant {

	private static final String TITLE = "Use XML Schema 1.1 (vc:minVersion=\"1.1\")";

	private static final Set<String> XSD11_ELEMENTS = Set.of("alternative", "assert", "assertion",
			"defaultOpenContent", "explicitTimezone", "openContent", "override");

	/**
	 * The attributes introduced by XML Schema 1.1, with the elements which accept
	 * them.
	 */
	private static final Map<String, Set<String>> XSD11_ATTRIBUTES = Map.of( //
			"defaultAttributes", Set.of("schema"), //
			"defaultAttributesApply", Set.of("complexType"), //
			"inheritable", Set.of("attribute"), //
			"notNamespace", Set.of("any", "anyAttribute"), //
			"notQName", Set.of("any", "anyAttribute"), //
			"ref", Set.of("key", "keyref", "unique"), //
			"targetNamespace", Set.of("attribute", "element"), //
			"xpathDefaultNamespace", Set.of("field", "schema", "selector"));

	private static final Set<String> XSD11_TYPES = Set.of("anyAtomicType", "dateTimeStamp", "dayTimeDuration",
			"error", "yearMonthDuration");

	private static final Set<String> TYPE_ATTRIBUTES = Set.of("base", "itemType", "memberTypes", "type");

	@Override
	public void doCodeAction(ICodeActionRequest request, List<CodeAction> codeActions, CancelChecker cancelChecker) {
		if (!XSDProcessingOptions.isXSD11Supported()) {
			return;
		}
		Diagnostic diagnostic = request.getDiagnostic();
		DOMDocument document = request.getDocument();
		if (diagnostic.getCode() == null || !diagnostic.getCode().isLeft()) {
			return;
		}
		String code = diagnostic.getCode().getLeft();
		// XML Schema 1.1 accepts any maxOccurs for the elements of xs:all
		boolean allMaxOccurs = XSDErrorCode.cos_all_limited_2.getCode().equals(code);
		// src-resolve is reported too, even twice
		boolean unresolved = XSDErrorCode.src_resolve_4_2.getCode().equals(code);
		if ((!allMaxOccurs && !unresolved && !code.startsWith("s4s-")) || !DOMUtils.isXSD(document)
				|| XSDVersionUtils.declaresXSD11(document)) {
			return;
		}
		DOMElement schema = document.getDocumentElement();
		if (schema == null || !isXSElement(schema, "schema") || isXSD10Forced(request)) {
			return;
		}
		try {
			if (allMaxOccurs
					|| (unresolved ? referencesXSD11Type(document, diagnostic) : usesXSD11(document, diagnostic))) {
				codeActions.add(createCodeAction(schema, document, diagnostic));
			}
		} catch (BadLocationException e) {
			// Do nothing
		}
	}

	/**
	 * Returns true if the settings force XML Schema 1.0, which ignores
	 * vc:minVersion.
	 */
	private static boolean isXSD10Forced(ICodeActionRequest request) {
		ContentModelManager contentModelManager = request.getComponent(ContentModelManager.class);
		XMLSchemaSettings schemaSettings = contentModelManager != null ? contentModelManager.getSchemaSettings()
				: null;
		return schemaSettings != null && schemaSettings.getVersion() == SchemaVersion.v1_0;
	}

	/**
	 * Returns true if the error of the schema for schemas is caused by an XML
	 * Schema 1.1 construct.
	 */
	private static boolean usesXSD11(DOMDocument document, Diagnostic diagnostic) throws BadLocationException {
		int offset = document.offsetAt(diagnostic.getRange().getStart());
		DOMNode node = document.findNodeAt(offset);
		if (!(node instanceof DOMElement)) {
			return false;
		}
		DOMElement element = (DOMElement) node;
		if (!XSDVersionUtils.XSD_NS.equals(element.getNamespaceURI())) {
			return false;
		}
		String localName = element.getLocalName();
		if (XSD11_ELEMENTS.contains(localName)) {
			return true;
		}
		DOMElement parent = element.getParentElement();
		// XML Schema 1.0 accepts only xs:element in xs:all
		if (("any".equals(localName) || "group".equals(localName)) && parent != null
				&& isXSElement(parent, "all")) {
			return true;
		}
		DOMAttr attr = element.findAttrAt(offset);
		if (attr == null) {
			return false;
		}
		Set<String> elements = XSD11_ATTRIBUTES.get(attr.getName());
		if (elements == null || !elements.contains(localName)) {
			return false;
		}
		// Only the local declarations accept targetNamespace
		return !"targetNamespace".equals(attr.getName()) || parent == null || !isXSElement(parent, "schema");
	}

	/**
	 * Returns true if the component which can't be resolved is a built-in type
	 * introduced by XML Schema 1.1.
	 */
	private static boolean referencesXSD11Type(DOMDocument document, Diagnostic diagnostic)
			throws BadLocationException {
		int offset = document.offsetAt(diagnostic.getRange().getStart());
		DOMNode node = document.findNodeAt(offset);
		DOMAttr attr = node != null ? node.findAttrAt(offset) : null;
		if (attr == null || attr.getValue() == null || !TYPE_ATTRIBUTES.contains(attr.getName())) {
			return false;
		}
		DOMElement element = attr.getOwnerElement();
		for (String name : attr.getValue().trim().split("\\s+")) {
			int index = name.indexOf(':');
			String prefix = index == -1 ? null : name.substring(0, index);
			if (XSD11_TYPES.contains(name.substring(index + 1))
					&& XSDVersionUtils.XSD_NS.equals(element.getNamespaceURI(prefix))) {
				return true;
			}
		}
		return false;
	}

	private static boolean isXSElement(DOMElement element, String localName) {
		return XSDVersionUtils.XSD_NS.equals(element.getNamespaceURI()) && localName.equals(element.getLocalName());
	}

	private static CodeAction createCodeAction(DOMElement schema, DOMDocument document, Diagnostic diagnostic)
			throws BadLocationException {
		String prefix = null;
		for (DOMAttr attr : schema.getAttributeNodes()) {
			// A default namespace doesn't apply to attributes
			if (attr.isXmlns() && !attr.isDefaultXmlns() && XSDVersionUtils.VC_NS.equals(attr.getValue())) {
				prefix = attr.extractPrefixFromXmlns();
			} else if ("minVersion".equals(attr.getLocalName()) && XSDVersionUtils.VC_NS.equals(attr.getNamespaceURI())
					&& attr.getNodeAttrValue() != null) {
				// vc:minVersion declares a version lower than 1.1
				return CodeActionFactory.replace(TITLE, XMLPositionUtility.createRange(
						attr.getNodeAttrValue().getStart(), attr.getNodeAttrValue().getEnd(), document), "\"1.1\"",
						document.getTextDocument(), diagnostic);
			}
		}
		StringBuilder insertText = new StringBuilder();
		if (prefix == null) {
			prefix = "vc";
			while (schema.getAttributeNode("xmlns:" + prefix) != null) {
				prefix += "1";
			}
			insertText.append(" xmlns:").append(prefix).append("=\"").append(XSDVersionUtils.VC_NS).append('"');
		}
		insertText.append(' ').append(prefix).append(":minVersion=\"1.1\"");
		// The root element has at least the declaration of the XML Schema namespace
		List<DOMAttr> attrs = schema.getAttributeNodes();
		Position position = document.positionAt(attrs.get(attrs.size() - 1).getEnd());
		return CodeActionFactory.insert(TITLE, position, insertText.toString(), document.getTextDocument(),
				diagnostic);
	}
}
