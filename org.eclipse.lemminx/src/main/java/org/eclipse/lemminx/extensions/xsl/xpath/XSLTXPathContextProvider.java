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
package org.eclipse.lemminx.extensions.xsl.xpath;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.eclipse.lemminx.dom.DOMAttr;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.dom.DOMNode;
import org.eclipse.lemminx.dom.DOMProcessingInstruction;
import org.eclipse.lemminx.dom.DOMRange;
import org.eclipse.lemminx.dom.NoNamespaceSchemaLocation;
import org.eclipse.lemminx.dom.SchemaLocation;
import org.eclipse.lemminx.dom.SchemaLocationHint;
import org.eclipse.lemminx.extensions.index.WorkspaceIndex;
import org.eclipse.lemminx.extensions.xsd.utils.XSDNavigator;
import org.eclipse.lemminx.extensions.xsl.settings.XSLTSettings;
import org.eclipse.lemminx.services.IXMLDocumentProvider;
import org.eclipse.lemminx.utils.DOMUtils;
import org.eclipse.lemminx.utils.URIUtils;
import org.eclipse.lemminx.xpath.IXPathContextProvider;
import org.eclipse.lemminx.xpath.IXPathFunctionCollector;
import org.eclipse.lemminx.xpath.IXPathVariableCollector;
import org.eclipse.lemminx.xpath.XPathFunction;
import org.eclipse.lemminx.xpath.XPathFunctionParameter;
import org.eclipse.lemminx.xpath.XPathVariable;
import org.eclipse.lemminx.xpath.XPathVersion;

/**
 * {@link IXPathContextProvider} for XSLT XPath expressions.
 *
 * <p>
 * Recognises XPath-valued attributes on XSLT elements (xsl:value-of/@select,
 * xsl:template/@match, xsl:if/@test, etc.) and provides:
 * <ol>
 * <li>Variable and parameter name completions by traversing the XSLT document
 * structure.</li>
 * <li>Element/attribute completions and hover from the XSD of the XML document
 * being transformed, when a source document association is configured via
 * {@code xml.xslt.sourceDocuments} or auto-detected via the workspace index
 * ({@code <?xml-stylesheet href="...">} PI).</li>
 * </ol>
 *
 * <p>
 * The XPath version is derived from {@code xsl:stylesheet/@version}: 1.0 →
 * XPath 1.0, 2.0 → XPath 2.0, 3.0 → XPath 3.1.
 * </p>
 *
 * <p>
 * Source document resolution follows this priority:
 * <ol>
 * <li>{@code xml.xslt.sourceDocuments} setting (manual association)</li>
 * <li>Workspace index auto-detection via
 * {@code <?xml-stylesheet href="...">}</li>
 * </ol>
 * </p>
 */
public class XSLTXPathContextProvider implements IXPathContextProvider {

	private static final String XSL_NAMESPACE = "http://www.w3.org/1999/XSL/Transform";

	private final IXMLDocumentProvider documentProvider;
	private final Supplier<WorkspaceIndex> workspaceIndexSupplier;
	private volatile XSLTSettings xsltSettings;

	/**
	 * Creates a provider without source document resolution capability. Equivalent
	 * to
	 * {@code new XSLTXPathContextProvider(null, (Supplier<WorkspaceIndex>) null)}.
	 */
	public XSLTXPathContextProvider() {
		this(null, (Supplier<WorkspaceIndex>) null);
	}

	/**
	 * Creates a provider with optional source document resolution.
	 *
	 * @param documentProvider       used to load XML and XSD documents; may be
	 *                               {@code null}
	 * @param workspaceIndexSupplier supplier for the workspace index (resolved
	 *                               lazily); may be {@code null}
	 */
	public XSLTXPathContextProvider(IXMLDocumentProvider documentProvider,
			Supplier<WorkspaceIndex> workspaceIndexSupplier) {
		this.documentProvider = documentProvider;
		this.workspaceIndexSupplier = workspaceIndexSupplier;
	}

	private WorkspaceIndex workspaceIndex() {
		return workspaceIndexSupplier != null ? workspaceIndexSupplier.get() : null;
	}

	/** Updates the XSLT settings (called when {@code xml.xslt.*} changes). */
	public void setXsltSettings(XSLTSettings xsltSettings) {
		this.xsltSettings = xsltSettings;
	}

	@Override
	public boolean canProvide(DOMAttr attr) {
		if (attr == null) {
			return false;
		}
		String localName = attr.getLocalName();
		if (localName == null) {
			return false;
		}
		DOMElement owner = attr.getOwnerElement();
		if (owner == null) {
			return false;
		}
		String ns = owner.getNamespaceURI();
		if (!XSL_NAMESPACE.equals(ns)) {
			return false;
		}
		switch (localName) {
		case "select": // xsl:value-of/@select, xsl:for-each/@select, xsl:apply-templates/@select
		case "match": // xsl:template/@match, xsl:key/@match
		case "use": // xsl:key/@use
		case "test": // xsl:if/@test, xsl:when/@test
		case "group-by": // xsl:for-each-group/@group-by
		case "count": // xsl:number/@count
		case "from": // xsl:number/@from
			return true;
		default:
			return false;
		}
	}

	@Override
	public XPathVersion getXPathVersion(DOMAttr attr) {
		DOMElement owner = attr.getOwnerElement();
		if (owner == null) {
			return XPathVersion.XPath_2_0;
		}
		DOMDocument doc = owner.getOwnerDocument();
		if (doc == null) {
			return XPathVersion.XPath_2_0;
		}
		DOMElement root = doc.getDocumentElement();
		if (root == null) {
			return XPathVersion.XPath_2_0;
		}
		// Standard stylesheet: <xsl:stylesheet version="..."> or <xsl:transform
		// version="...">
		String rootLocal = root.getLocalName();
		String version;
		if ("stylesheet".equals(rootLocal) || "transform".equals(rootLocal)) {
			version = root.getAttribute("version");
		} else {
			// Simplified stylesheet: a literal result element with xsl:version attribute
			// The attribute name is "{xsl-namespace}version" but stored under the XSL
			// prefix.
			version = root.getAttributeNS(XSL_NAMESPACE, "version");
		}
		if (version == null) {
			return XPathVersion.XPath_2_0;
		}
		switch (version.trim()) {
		case "1.0":
			return XPathVersion.XPath_1_0;
		case "2.0":
			return XPathVersion.XPath_2_0;
		case "3.0":
			return XPathVersion.XPath_3_1; // XSLT 3.0 uses XPath 3.1
		default:
			return XPathVersion.XPath_2_0;
		}
	}

	/**
	 * Collects in-scope XSLT variable/parameter names (always) and, when a source
	 * document is configured, element names from the XSD (or the XML instance) at
	 * the current context.
	 */
	@Override
	public void collectElementNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector) {
		// For 'match' attribute with no path prefix, collect all element names since
		// XPath patterns can match elements at any depth in the document.
		if ("match".equals(attr.getLocalName()) && xpathPrefix.isEmpty()) {
			DOMDocument xsdDoc = resolveSourceXsd(attr);
			if (xsdDoc != null) {
				XSDNavigator.collectAllElementNames(xsdDoc, collector);
				return;
			}
			DOMDocument xmlDoc = resolveSourceXmlDoc(attr);
			if (xmlDoc != null) {
				collectAllXmlElementNames(xmlDoc.getDocumentElement(), collector, new HashSet<>());
			}
			return;
		}

		String fullPrefix = computeFullPrefix(attr, xpathPrefix);

		// Check if the path contains descendant-or-self axis (//)
		// IMPORTANT: Check AFTER computing fullPrefix so we can detect // in context
		if (fullPrefix != null && fullPrefix.contains("//")) {
			// For //, collect all elements from the entire schema
			DOMDocument xsdDoc = resolveSourceXsd(attr);
			if (xsdDoc != null) {
				XSDNavigator.collectAllElementNames(xsdDoc, collector);
				return;
			}
			DOMDocument xmlDoc = resolveSourceXmlDoc(attr);
			if (xmlDoc != null) {
				collectAllXmlElementNames(xmlDoc.getDocumentElement(), collector, new HashSet<>());
			}
			return;
		}

		// Try XSD navigation first
		DOMDocument xsdDoc = resolveSourceXsd(attr);
		if (xsdDoc != null) {
			DOMElement contextType = XSDNavigator.resolveTypeContextFromXsd(xsdDoc, fullPrefix);
			if (contextType != null) {
				XSDNavigator.collectElementNamesFrom(contextType, collector);
				return;
			}
		}

		// Fall back to XML instance navigation (no XSD, or path not found in XSD)
		DOMDocument xmlDoc = resolveSourceXmlDoc(attr);
		if (xmlDoc != null) {
			collectNamesFromXmlInstance(xmlDoc, fullPrefix, collector, false);
		}
	}

	/**
	 * Collects in-scope XSLT variable/parameter names (always) and, when a source
	 * document is configured, attribute names from the XSD (or the XML instance) at
	 * the current context.
	 */
	@Override
	public void collectAttributeNames(DOMAttr attr, String xpathPrefix, Consumer<String> collector) {
		String fullPrefix = computeFullPrefix(attr, xpathPrefix);

		// Try XSD navigation first
		DOMDocument xsdDoc = resolveSourceXsd(attr);
		if (xsdDoc != null) {
			DOMElement contextType = XSDNavigator.resolveTypeContextFromXsd(xsdDoc, fullPrefix);
			if (contextType != null) {
				XSDNavigator.collectAttributeNamesFrom(contextType, collector);
				return;
			}
		}

		// Fall back to XML instance navigation
		DOMDocument xmlDoc = resolveSourceXmlDoc(attr);
		if (xmlDoc != null) {
			collectNamesFromXmlInstance(xmlDoc, fullPrefix, collector, true);
		}
	}

	@Override
	public void collectFunctions(DOMAttr attr, IXPathFunctionCollector collector) {
		DOMDocument doc = attr.getOwnerDocument();
		if (doc == null) {
			return;
		}

		DOMElement root = doc.getDocumentElement();
		if (root == null || !XSL_NAMESPACE.equals(root.getNamespaceURI())) {
			return;
		}

		for (DOMNode child : root.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			if ("function".equals(elem.getLocalName()) && XSL_NAMESPACE.equals(elem.getNamespaceURI())) {
				XPathFunction func = buildXPathFunction(elem);
				if (func != null) {
					if (!collector.accept(func)) {
						return; // Stop collecting if collector returns false
					}
				}
			}
		}
	}

	@Override
	public void collectVariables(DOMAttr attr, IXPathVariableCollector collector) {
		DOMElement owner = attr.getOwnerElement();
		if (owner == null) {
			return;
		}

		// Walk up the ancestor chain collecting in-scope variables/params
		DOMNode ancestor = owner.getParentNode();
		while (ancestor != null) {
			if (ancestor.isElement()) {
				for (DOMNode child : ancestor.children()) {
					if (!child.isElement()) {
						continue;
					}
					DOMElement childElem = (DOMElement) child;
					String local = childElem.getLocalName();
					if (XSL_NAMESPACE.equals(childElem.getNamespaceURI())
							&& ("variable".equals(local) || "param".equals(local))) {
						String name = childElem.getAttribute("name");
						String type = childElem.getAttribute("as");
						if (name != null && !name.isEmpty()) {
							XPathVariable var = new XPathVariable(name, type, null, childElem);
							if (!collector.accept(var)) {
								return; // Stop collecting if collector returns false
							}
						}
					}
				}
			}
			ancestor = ancestor.getParentNode();
		}
	}

	@Override
	public String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute) {
		return getStepHover(attr, xpathPrefix, stepName, isAttribute, false);
	}

	@Override
	public String getStepHover(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute,
			boolean markdown) {
		if (stepName.startsWith("$")) {
			return null; // variable — no XSD hover
		}

		// XSLT function hover (only if no path prefix, since functions are global)
		if ((xpathPrefix == null || xpathPrefix.isEmpty()) && !isAttribute) {
			DOMElement funcDecl = findFunctionDecl(attr.getOwnerElement(), stepName);
			if (funcDecl != null) {
				return buildFunctionHover(funcDecl, markdown);
			}
		}

		DOMDocument xsdDoc = resolveSourceXsd(attr);
		if (xsdDoc == null) {
			return null;
		}
		DOMElement contextType = XSDNavigator.resolveTypeContextFromXsd(xsdDoc, computeFullPrefix(attr, xpathPrefix));
		if (contextType == null) {
			return null;
		}
		return XSDNavigator.getStepHoverFrom(contextType, stepName, isAttribute, xsdDoc, markdown);
	}

	@Override
	public void findDefinition(DOMAttr attr, String xpathPrefix, String stepName, boolean isAttribute,
			Consumer<DOMRange> collector) {
		if (stepName.startsWith("$")) {
			// Variable lookup
			String varName = stepName.substring(1);
			DOMElement decl = findVariableDecl(attr.getOwnerElement(), varName);
			if (decl != null) {
				DOMAttr nameAttr = decl.getAttributeNode("name");
				if (nameAttr != null) {
					DOMRange nameValue = nameAttr.getNodeAttrValue();
					if (nameValue != null) {
						collector.accept(nameValue);
					}
				}
			}
			return;
		}

		// XSLT function lookup (only if no path prefix, since functions are global)
		if (xpathPrefix == null || xpathPrefix.isEmpty()) {
			DOMElement funcDecl = findFunctionDecl(attr.getOwnerElement(), stepName);
			if (funcDecl != null) {
				DOMAttr nameAttr = funcDecl.getAttributeNode("name");
				if (nameAttr != null) {
					DOMRange nameValue = nameAttr.getNodeAttrValue();
					if (nameValue != null) {
						collector.accept(nameValue);
						return;
					}
				}
			}
		}

		// XSD element/attribute definition
		String fullPrefix = computeFullPrefix(attr, xpathPrefix);
		DOMDocument xsdDoc = resolveSourceXsd(attr);
		if (xsdDoc != null) {
			DOMElement contextType = XSDNavigator.resolveTypeContextFromXsd(xsdDoc, fullPrefix);
			DOMRange defRange = contextType != null
					? XSDNavigator.findDefinitionRange(contextType, stepName, isAttribute)
					: null;
			if (defRange == null) {
				// Context-based lookup failed (e.g. match="billingAddress" where the element
				// is not global) — search the entire XSD as fallback.
				defRange = XSDNavigator.findDefinitionRangeAnywhere(xsdDoc, stepName, isAttribute);
			}
			if (defRange != null) {
				collector.accept(defRange);
				return;
			}
		}
		// No XSD (or not found in XSD) — navigate to the first occurrence of the
		// element
		// in the XML source document, respecting the XPath context.
		if (!isAttribute) {
			DOMDocument xmlDoc = resolveSourceXmlDoc(attr);
			if (xmlDoc != null) {
				// 1. Navigate to the context element using the full prefix.
				// resolveXmlContextElement expects a path starting from the root element,
				// so for non-root match contexts (e.g. match="billing") it may return null.
				DOMElement contextElement = resolveXmlContextElement(xmlDoc, fullPrefix);
				DOMElement found = null;
				if (contextElement != null) {
					// 2. Look for stepName as a direct child of the context element.
					found = findFirstChildByName(contextElement, stepName);
				}
				if (found == null) {
					// 3. Fallback: search the entire document (handles non-root match contexts
					// and the case where the step is the root element itself).
					found = findFirstElementAnywhere(xmlDoc.getDocumentElement(), stepName);
				}
				if (found != null) {
					collector.accept(found);
				}
			}
		}
	}

	// -------------------------------------------------------------------------
	// XPath function building
	// -------------------------------------------------------------------------

	private XPathFunction buildXPathFunction(DOMElement funcDecl) {
		String funcName = funcDecl.getAttribute("name");
		if (funcName == null || funcName.isEmpty()) {
			return null;
		}

		// Collect parameters
		List<XPathFunctionParameter> params = new java.util.ArrayList<>();
		for (DOMNode child : funcDecl.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement elem = (DOMElement) child;
			if ("param".equals(elem.getLocalName()) && XSL_NAMESPACE.equals(elem.getNamespaceURI())) {
				String paramName = elem.getAttribute("name");
				String paramAs = elem.getAttribute("as");
				if (paramName != null && !paramName.isEmpty()) {
					// Parse type and occurrence indicator
					String baseType = "item()*"; // default
					String occurrence = "";
					if (paramAs != null && !paramAs.isEmpty()) {
						baseType = extractBaseType(paramAs);
						occurrence = extractOccurrence(paramAs);
					}
					params.add(new XPathFunctionParameter(paramName, baseType, occurrence));
				}
			}
		}

		// Extract return type
		String returnType = "item()*"; // default
		String asAttr = funcDecl.getAttribute("as");
		if (asAttr != null && !asAttr.isEmpty()) {
			returnType = asAttr;
		}

		return new XPathFunction(funcName, params, returnType, null, null, "3.0");
	}

	private static String extractBaseType(String typeString) {
		if (typeString == null || typeString.isEmpty()) {
			return "item()";
		}
		// Remove occurrence indicators from the end
		int len = typeString.length();
		while (len > 0 && "?*+".indexOf(typeString.charAt(len - 1)) >= 0) {
			len--;
		}
		return typeString.substring(0, len);
	}

	private static String extractOccurrence(String typeString) {
		if (typeString == null || typeString.isEmpty()) {
			return "";
		}
		int len = typeString.length();
		int occStart = len;
		while (occStart > 0 && "?*+".indexOf(typeString.charAt(occStart - 1)) >= 0) {
			occStart--;
		}
		return typeString.substring(occStart);
	}

	// -------------------------------------------------------------------------
	// Source document resolution
	// -------------------------------------------------------------------------

	/**
	 * Describes how a source XML document was associated with an XSLT file.
	 */
	public enum SourceDocumentKind {
		/** Explicit association via {@code xml.xslt.sourceDocuments} settings. */
		SETTINGS,
		/**
		 * Auto-detected from a {@code <?xml-stylesheet href="...">} PI in the workspace
		 * index.
		 */
		XML_STYLESHEET_PI
	}

	/**
	 * Returns the configured source XML path for the given XSL URI, or {@code null}
	 * if none is found (settings or workspace index).
	 */
	public String getSourceXmlForUri(String xslUri) {
		if (xslUri == null) {
			return null;
		}
		XSLTSettings settings = this.xsltSettings;
		if (settings != null) {
			String sourceXml = settings.findSourceXml(xslUri);
			if (sourceXml != null) {
				return sourceXml;
			}
		}
		return getIndexSourceXmlForUri(xslUri);
	}

	/**
	 * Returns the source XML path from explicit settings only, or {@code null}.
	 */
	public String getSettingsSourceXmlForUri(String xslUri) {
		if (xslUri == null) {
			return null;
		}
		XSLTSettings settings = this.xsltSettings;
		return settings != null ? settings.findSourceXml(xslUri) : null;
	}

	/**
	 * Returns the source XML path from workspace index auto-detection only, or
	 * {@code null}. Validates each candidate by inspecting its
	 * {@code <?xml-stylesheet href="...">} PI and comparing the resolved href with
	 * {@code xslUri}.
	 */
	public String getIndexSourceXmlForUri(String xslUri) {
		WorkspaceIndex idx = workspaceIndex();
		if (xslUri == null || idx == null) {
			return null;
		}
		String xslFileName = xslUri.substring(xslUri.lastIndexOf('/') + 1);
		List<String> candidates = idx.findReferencingFiles(xslFileName);
		for (String candidateUri : candidates) {
			DOMDocument candidateDoc = loadOrGetDocument(candidateUri, null);
			if (hasStylesheetReference(candidateDoc, xslUri)) {
				return candidateUri;
			}
		}
		return null;
	}

	/**
	 * Returns the detection kind for the given XSL URI, or {@code null} if no
	 * source is found.
	 */
	public SourceDocumentKind getSourceDocumentKind(String xslUri) {
		if (getSettingsSourceXmlForUri(xslUri) != null) {
			return SourceDocumentKind.SETTINGS;
		}
		if (getIndexSourceXmlForUri(xslUri) != null) {
			return SourceDocumentKind.XML_STYLESHEET_PI;
		}
		return null;
	}

	/**
	 * Resolves the absolute URI of the source XML document for the given XSL URI,
	 * checking settings then workspace index. Returns {@code null} if none is
	 * found.
	 *
	 * <p>
	 * This is the same logic as {@link #resolveSourceXmlUri(DOMAttr)} but callable
	 * without a DOM attribute (e.g. from the CodeLens participant).
	 * </p>
	 */
	public String resolveAbsoluteSourceXmlUri(String xslUri) {
		if (xslUri == null) {
			return null;
		}
		// 1. Settings
		String sourceXml = getSettingsSourceXmlForUri(xslUri);
		if (sourceXml == null) {
			// 2. Workspace index
			sourceXml = getIndexSourceXmlForUri(xslUri);
		}
		if (sourceXml == null) {
			return null;
		}
		if (sourceXml.startsWith("file:") || sourceXml.startsWith("http:") || sourceXml.startsWith("https:")) {
			return sourceXml;
		}
		String resolved = URIUtils.resolve(xslUri, sourceXml);
		return resolved != null ? resolved : sourceXml;
	}

	/** Builds the full XPath prefix: template/for-each context + inline prefix. */
	private static String computeFullPrefix(DOMAttr attr, String xpathPrefix) {
		String templateContext = buildTemplateContextPath(attr.getOwnerElement());
		return chainPaths(templateContext, xpathPrefix);
	}

	/**
	 * Resolves the absolute URI of the source XML document for the given XSLT
	 * attribute, checking settings then workspace index.
	 *
	 * @return absolute URI string, or {@code null} if none configured
	 */
	private String resolveSourceXmlUri(DOMAttr attr) {
		DOMDocument xslDoc = attr.getOwnerDocument();
		if (xslDoc == null) {
			return null;
		}
		String xslUri = xslDoc.getDocumentURI();
		if (xslUri == null) {
			return null;
		}

		String sourceXml = null;
		// 1. Try settings
		XSLTSettings settings = this.xsltSettings;
		if (settings != null) {
			sourceXml = settings.findSourceXml(xslUri);
		}

		// 2. Try workspace index auto-detection
		if (sourceXml == null) {
			WorkspaceIndex idx = workspaceIndex();
			if (idx != null && documentProvider != null) {
				String xslFileName = xslUri.substring(xslUri.lastIndexOf('/') + 1);
				List<String> candidates = idx.findReferencingFiles(xslFileName);
				for (String candidateUri : candidates) {
					DOMDocument candidateDoc = documentProvider.getDocument(candidateUri);
					if (hasStylesheetReference(candidateDoc, xslUri)) {
						sourceXml = candidateUri;
						break;
					}
				}
			}
		}

		if (sourceXml == null) {
			return null;
		}

		// 3. Resolve to absolute URI
		if (sourceXml.startsWith("file:") || sourceXml.startsWith("http:") || sourceXml.startsWith("https:")) {
			return sourceXml;
		}
		return URIUtils.resolve(xslUri, sourceXml);
	}

	/**
	 * Loads the source XML document, trying the document provider first (for open
	 * documents) then falling back to parsing from disk.
	 */
	private DOMDocument resolveSourceXmlDoc(DOMAttr attr) {
		String xmlUri = resolveSourceXmlUri(attr);
		if (xmlUri == null) {
			return null;
		}
		DOMDocument xslDoc = attr.getOwnerDocument();
		return loadOrGetDocument(xmlUri, xslDoc);
	}

	/**
	 * Resolves the XSD document for the XML being transformed.
	 *
	 * <ol>
	 * <li>Checks {@code xml.xslt.sourceDocuments} settings for a manual
	 * association.</li>
	 * <li>Falls back to workspace index auto-detection via
	 * {@code <?xml-stylesheet href="...">} PIs.</li>
	 * <li>From the XML, reads {@code xsi:noNamespaceSchemaLocation} or
	 * {@code xsi:schemaLocation} to locate the XSD.</li>
	 * </ol>
	 */
	private DOMDocument resolveSourceXsd(DOMAttr attr) {
		DOMDocument xslDoc = attr.getOwnerDocument();

		// Strategy 1: Check for xsl:import-schema in the XSLT document itself
		DOMDocument xsdFromImport = resolveXsdFromImportSchema(xslDoc);
		if (xsdFromImport != null) {
			return xsdFromImport;
		}

		// Strategy 2: Resolve via source XML document (xsi:schemaLocation)
		String xmlUri = resolveSourceXmlUri(attr);
		if (xmlUri == null) {
			return null;
		}
		DOMDocument xmlDoc = loadOrGetDocument(xmlUri, xslDoc);
		if (xmlDoc == null) {
			return null;
		}
		return resolveXsdFromXml(xmlDoc, xmlUri);
	}

	/**
	 * Resolves XSD from xsl:import-schema elements in the XSLT document. Looks for
	 * {@code <xsl:import-schema schema-location="..." namespace="..."/>}.
	 * 
	 * @param xslDoc the XSLT document
	 * @return the XSD document if found, null otherwise
	 */
	private DOMDocument resolveXsdFromImportSchema(DOMDocument xslDoc) {
		if (xslDoc == null) {
			return null;
		}

		DOMElement root = xslDoc.getDocumentElement();
		if (root == null || !XSL_NAMESPACE.equals(root.getNamespaceURI())) {
			return null;
		}

		// Search for xsl:import-schema elements
		for (DOMNode child : root.children()) {
			if (child.isElement()) {
				DOMElement elem = (DOMElement) child;
				if ("import-schema".equals(elem.getLocalName()) && XSL_NAMESPACE.equals(elem.getNamespaceURI())) {

					String schemaLocation = elem.getAttribute("schema-location");
					if (schemaLocation != null && !schemaLocation.isEmpty()) {
						return resolveAndLoadSchema(schemaLocation, xslDoc.getDocumentURI(), xslDoc);
					}
				}
			}
		}

		return null;
	}

	/**
	 * Returns the document from the provider (open files, cached, or loads from
	 * disk).
	 * 
	 * <p>
	 * This method delegates to {@link IXMLDocumentProvider#getOrLoadDocument}
	 * which:
	 * <ol>
	 * <li>Checks if document is open</li>
	 * <li>Checks the cache for closed documents</li>
	 * <li>Loads from disk if necessary and caches the result</li>
	 * </ol>
	 * </p>
	 * 
	 * @param uri        the URI of the document to load
	 * @param contextDoc the context document (used to get the
	 *                   URIResolverExtensionManager), may be null
	 */
	private DOMDocument loadOrGetDocument(String uri, DOMDocument contextDoc) {
		if (documentProvider != null) {
			// Use getOrLoadDocument which handles caching automatically
			return documentProvider.getOrLoadDocument(uri,
					contextDoc != null ? contextDoc.getResolverExtensionManager() : null);
		}

		// Fallback: load directly if no provider
		return DOMUtils.loadDocument(uri, contextDoc != null ? contextDoc.getResolverExtensionManager() : null);
	}

	/**
	 * Returns {@code true} if {@code xmlDoc} contains an {@code <?xml-stylesheet?>}
	 * processing instruction whose {@code href} resolves to {@code xslUri}. This
	 * guards against Bloom-filter false-positives and same-filename collisions.
	 */
	private static boolean hasStylesheetReference(DOMDocument xmlDoc, String xslUri) {
		if (xmlDoc == null || xslUri == null) {
			return false;
		}
		String xmlDocUri = xmlDoc.getDocumentURI();
		for (DOMNode child : xmlDoc.children()) {
			if (!child.isProcessingInstruction()) {
				continue;
			}
			DOMProcessingInstruction pi = (DOMProcessingInstruction) child;
			if (!"xml-stylesheet".equals(pi.getTarget())) {
				continue;
			}
			String href = extractHrefFromPIData(pi.getData());
			if (href == null) {
				continue;
			}
			String resolved;
			if (href.startsWith("file:") || href.startsWith("http:") || href.startsWith("https:")) {
				resolved = href;
			} else {
				resolved = URIUtils.resolve(xmlDocUri, href);
			}
			if (xslUri.equals(resolved)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Extracts the {@code href} pseudo-attribute value from a PI data string by
	 * scanning attribute-by-attribute (skipping quoted values of other attributes
	 * so that an {@code href} occurring inside a quoted value is not mistaken for
	 * the real {@code href} pseudo-attribute name).
	 */
	private static String extractHrefFromPIData(String data) {
		if (data == null) {
			return null;
		}
		int pos = 0;
		int len = data.length();
		while (pos < len) {
			while (pos < len && Character.isWhitespace(data.charAt(pos))) {
				pos++;
			}
			if (pos >= len) {
				break;
			}
			int nameStart = pos;
			while (pos < len && data.charAt(pos) != '=' && !Character.isWhitespace(data.charAt(pos))) {
				pos++;
			}
			String name = data.substring(nameStart, pos);
			while (pos < len && Character.isWhitespace(data.charAt(pos))) {
				pos++;
			}
			if (pos >= len || data.charAt(pos) != '=') {
				break;
			}
			pos++; // skip '='
			while (pos < len && Character.isWhitespace(data.charAt(pos))) {
				pos++;
			}
			if (pos >= len) {
				break;
			}
			char q = data.charAt(pos);
			if (q != '"' && q != '\'') {
				break;
			}
			int valStart = pos + 1;
			int valEnd = data.indexOf(q, valStart);
			if (valEnd < 0) {
				break;
			}
			if ("href".equals(name)) {
				return data.substring(valStart, valEnd);
			}
			pos = valEnd + 1;
		}
		return null;
	}

	/**
	 * Finds the XSD document referenced by {@code xsi:noNamespaceSchemaLocation} or
	 * {@code xsi:schemaLocation} on the XML document, using the namespace-aware
	 * DOMDocument API so that any XSI prefix (not just "xsi:") is handled.
	 */
	private DOMDocument resolveXsdFromXml(DOMDocument xmlDoc, String xmlUri) {
		// Try xsi:noNamespaceSchemaLocation first (any prefix, namespace-aware)
		NoNamespaceSchemaLocation nnsl = xmlDoc.getNoNamespaceSchemaLocation();
		if (nnsl != null) {
			String schemaLoc = nnsl.getLocation();
			if (schemaLoc != null && !schemaLoc.isEmpty()) {
				return resolveAndLoadSchema(schemaLoc, xmlUri, xmlDoc);
			}
		}

		// Try xsi:schemaLocation — take the first location hint
		SchemaLocation sl = xmlDoc.getSchemaLocation();
		if (sl != null) {
			for (SchemaLocationHint hint : sl.getSchemaLocationHints()) {
				String schemaLoc = hint.getHint();
				if (schemaLoc != null && !schemaLoc.isEmpty()) {
					return resolveAndLoadSchema(schemaLoc, xmlUri, xmlDoc);
				}
			}
		}

		return null;
	}

	private DOMDocument resolveAndLoadSchema(String schemaLoc, String xmlUri, DOMDocument xmlDoc) {
		String xsdUri;
		if (schemaLoc.startsWith("file:") || schemaLoc.startsWith("http:") || schemaLoc.startsWith("https:")) {
			xsdUri = schemaLoc;
		} else {
			xsdUri = URIUtils.resolve(xmlUri, schemaLoc);
			if (xsdUri == null) {
				return null;
			}
		}
		return loadOrGetDocument(xsdUri, xmlDoc);
	}

	// -------------------------------------------------------------------------
	// XML instance navigation (fallback when no XSD is available)
	// -------------------------------------------------------------------------

	/**
	 * Recursively collects all distinct element local-names from the XML instance
	 * DOM. Used for {@code match} attribute completion where patterns can target
	 * elements at any depth.
	 */
	private static void collectAllXmlElementNames(DOMElement element, Consumer<String> collector, Set<String> seen) {
		if (element == null) {
			return;
		}
		String name = element.getLocalName();
		if (name != null && seen.add(name)) {
			collector.accept(name);
		}
		for (DOMNode child : element.children()) {
			if (child.isElement()) {
				collectAllXmlElementNames((DOMElement) child, collector, seen);
			}
		}
	}

	/**
	 * Returns the first direct child element of {@code parent} whose local name
	 * equals {@code name}.
	 */
	private static DOMElement findFirstChildByName(DOMElement parent, String name) {
		for (DOMNode child : parent.children()) {
			if (child.isElement() && name.equals(((DOMElement) child).getLocalName())) {
				return (DOMElement) child;
			}
		}
		return null;
	}

	/**
	 * Returns the first element (DFS) anywhere under {@code root} whose local name
	 * equals {@code name}.
	 */
	private static DOMElement findFirstElementAnywhere(DOMElement root, String name) {
		if (root == null) {
			return null;
		}
		if (name.equals(root.getLocalName())) {
			return root;
		}
		for (DOMNode child : root.children()) {
			if (child.isElement()) {
				DOMElement found = findFirstElementAnywhere((DOMElement) child, name);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	/**
	 * Collects element or attribute names from the XML instance DOM at the given
	 * absolute XPath prefix. Used when no XSD is associated with the source XML.
	 *
	 * @param xmlDoc              the source XML instance document
	 * @param absoluteXpathPrefix absolute XPath like {@code "/order/lines/line"}
	 * @param collector           receives the names
	 * @param attributes          {@code true} to collect attribute names,
	 *                            {@code false} for elements
	 */
	private static void collectNamesFromXmlInstance(DOMDocument xmlDoc, String absoluteXpathPrefix,
			Consumer<String> collector, boolean attributes) {
		// A document-node context ("/") should offer the root element name, not its
		// children. resolveXmlContextElement("/") returns the root element, so we
		// detect the pure "/" prefix and emit the root element name directly.
		if ("/".equals(absoluteXpathPrefix) && !attributes) {
			DOMElement root = xmlDoc.getDocumentElement();
			if (root != null) {
				String name = root.getLocalName();
				if (name != null) {
					collector.accept(name);
				}
			}
			return;
		}
		DOMElement contextElement = resolveXmlContextElement(xmlDoc, absoluteXpathPrefix);
		if (contextElement == null) {
			return;
		}
		Set<String> seen = new HashSet<>();
		if (attributes) {
			for (DOMAttr a : contextElement.attributes()) {
				String name = a.getLocalName();
				if (name != null && !name.startsWith("xmlns") && seen.add(name)) {
					collector.accept(name);
				}
			}
		} else {
			for (DOMNode child : contextElement.children()) {
				if (child.isElement()) {
					String name = ((DOMElement) child).getLocalName();
					if (name != null && seen.add(name)) {
						collector.accept(name);
					}
				}
			}
		}
	}

	/**
	 * Navigates the XML instance DOM following the absolute XPath prefix steps and
	 * returns the element at the end of the path.
	 *
	 * <p>
	 * For example, {@code "/order/lines/line"} navigates to the first
	 * {@code <line>} element inside {@code <lines>} inside the root
	 * {@code <order>}.
	 * </p>
	 *
	 * @return the context element, or {@code null} if the path cannot be resolved
	 */
	private static DOMElement resolveXmlContextElement(DOMDocument xmlDoc, String absoluteXpathPrefix) {
		if (xmlDoc == null) {
			return null;
		}
		DOMElement root = xmlDoc.getDocumentElement();
		if (root == null) {
			return null;
		}
		if (absoluteXpathPrefix == null || absoluteXpathPrefix.isEmpty()) {
			return root;
		}

		String[] steps = absoluteXpathPrefix.split("/");
		int i = 0;
		while (i < steps.length && steps[i].trim().isEmpty()) {
			i++;
		}
		if (i >= steps.length) {
			return root;
		}

		String rootStep = stripPredicatesFromPath(steps[i].trim());
		if (!rootStep.equals(root.getLocalName())) {
			return null;
		}

		DOMElement current = root;
		for (i = i + 1; i < steps.length; i++) {
			String step = stripPredicatesFromPath(steps[i].trim());
			if (step.isEmpty() || step.startsWith("@") || step.startsWith("*")) {
				continue;
			}
			int colonColon = step.indexOf("::");
			if (colonColon >= 0) {
				step = step.substring(colonColon + 2).trim();
			}
			if (step.isEmpty()) {
				continue;
			}
			DOMElement next = null;
			for (DOMNode child : current.children()) {
				if (child.isElement() && step.equals(((DOMElement) child).getLocalName())) {
					next = (DOMElement) child;
					break;
				}
			}
			if (next == null) {
				return null;
			}
			current = next;
		}
		return current;
	}

	// -------------------------------------------------------------------------
	// XSLT context path computation
	// -------------------------------------------------------------------------

	/**
	 * Walks up the XSLT DOM from {@code attrOwner} to build the XPath prefix
	 * representing the current node context.
	 *
	 * <p>
	 * Collects {@code xsl:template/@match} (root context) and
	 * {@code xsl:for-each/@select} (nested contexts), then chains them into a
	 * single XPath prefix. Predicates are stripped for simpler type navigation.
	 * </p>
	 *
	 * <p>
	 * Examples:
	 * <ul>
	 * <li>{@code <xsl:template match="/order">} → {@code "/order"}</li>
	 * <li>{@code <xsl:template match="/order"> <xsl:for-each select="lines/line">}
	 * → {@code "/order/lines/line"}</li>
	 * </ul>
	 * </p>
	 */
	private static String buildTemplateContextPath(DOMElement attrOwner) {
		Deque<String> pathParts = new ArrayDeque<>();
		DOMNode ancestor = attrOwner != null ? attrOwner.getParentNode() : null;
		while (ancestor != null) {
			if (ancestor.isElement()) {
				DOMElement elem = (DOMElement) ancestor;
				String local = elem.getLocalName();
				String ns = elem.getNamespaceURI();
				if (XSL_NAMESPACE.equals(ns)) {
					if ("template".equals(local)) {
						String match = elem.getAttribute("match");
						if (match != null && !match.isEmpty()) {
							pathParts.addFirst(stripPredicatesFromPath(match.trim()));
							break; // template match defines the root context
						}
					} else if ("for-each".equals(local) || "for-each-group".equals(local)) {
						String select = elem.getAttribute("select");
						if (select != null && !select.isEmpty()) {
							String stripped = stripPredicatesFromPath(select.trim());
							pathParts.addFirst(stripped);
							if (stripped.startsWith("/")) {
								break; // absolute select resets the context
							}
						}
					}
				}
			}
			ancestor = ancestor.getParentNode();
		}
		if (pathParts.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		for (String part : pathParts) {
			if (sb.length() > 0 && !part.startsWith("/")) {
				sb.append("/");
			}
			sb.append(part);
		}
		return sb.toString();
	}

	/**
	 * Strips XPath predicates from every step in a path expression. Example:
	 * {@code "lines[@type='x']/line[1]"} → {@code "lines/line"}.
	 */
	private static String stripPredicatesFromPath(String path) {
		StringBuilder sb = new StringBuilder();
		int depth = 0;
		char inQuote = 0;
		for (int i = 0; i < path.length(); i++) {
			char c = path.charAt(i);
			if (inQuote != 0) {
				// Inside a string literal within a predicate: skip until closing quote.
				// This prevents ']' inside 'like[@type=']']' from closing the predicate early.
				if (c == inQuote) {
					inQuote = 0;
				}
			} else if ((c == '\'' || c == '"') && depth > 0) {
				inQuote = c;
			} else if (c == '[') {
				depth++;
			} else if (c == ']') {
				if (depth > 0) {
					depth--;
				}
			} else if (depth == 0) {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	/**
	 * Chains a base XPath prefix and a relative suffix. If the suffix starts with
	 * {@code /} it is treated as absolute and replaces the base.
	 */
	private static String chainPaths(String base, String suffix) {
		if (base == null || base.isEmpty()) {
			return suffix != null ? suffix : "";
		}
		if (suffix == null || suffix.isEmpty()) {
			return base;
		}
		if (suffix.startsWith("/")) {
			return suffix; // absolute suffix overrides
		}
		return base.endsWith("/") ? base + suffix : base + "/" + suffix;
	}

	// -------------------------------------------------------------------------
	// Function hover documentation
	// -------------------------------------------------------------------------

	private static String buildFunctionHover(DOMElement funcDecl, boolean markdown) {
		if (funcDecl == null) {
			return null;
		}
		StringBuilder sb = new StringBuilder();
		String funcName = funcDecl.getAttribute("name");
		if (funcName == null || funcName.isEmpty()) {
			return null;
		}

		if (markdown) {
			sb.append("```xsl\n");
		}
		sb.append("<xsl:function name=\"").append(funcName).append("\"");

		// Add return type if present
		String asAttr = funcDecl.getAttribute("as");
		if (asAttr != null && !asAttr.isEmpty()) {
			sb.append("\n  as=\"").append(asAttr).append("\"");
		}
		sb.append(">\n");

		// Collect parameter information
		int paramCount = 0;
		for (DOMNode child : funcDecl.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement childElem = (DOMElement) child;
			if ("param".equals(childElem.getLocalName()) && XSL_NAMESPACE.equals(childElem.getNamespaceURI())) {
				String paramName = childElem.getAttribute("name");
				String paramAs = childElem.getAttribute("as");
				sb.append("  <xsl:param name=\"").append(paramName != null ? paramName : "param" + paramCount)
						.append("\"");
				if (paramAs != null && !paramAs.isEmpty()) {
					sb.append(" as=\"").append(paramAs).append("\"");
				}
				sb.append("/>\n");
				paramCount++;
			}
		}

		sb.append("</xsl:function>");
		if (markdown) {
			sb.append("\n```");
		}

		return sb.toString();
	}

	// -------------------------------------------------------------------------
	// Variable / parameter / function collection
	// -------------------------------------------------------------------------

	/**
	 * Walks up the ancestor chain to find the first {@code xsl:function} whose
	 * {@code @name} equals {@code funcName}.
	 */
	private static DOMElement findFunctionDecl(DOMElement startElem, String funcName) {
		if (startElem == null) {
			return null;
		}
		DOMDocument doc = startElem.getOwnerDocument();
		if (doc == null) {
			return null;
		}
		DOMElement root = doc.getDocumentElement();
		if (root == null || !XSL_NAMESPACE.equals(root.getNamespaceURI())) {
			return null;
		}
		// Search at stylesheet root level for xsl:function
		for (DOMNode child : root.children()) {
			if (!child.isElement()) {
				continue;
			}
			DOMElement childElem = (DOMElement) child;
			if ("function".equals(childElem.getLocalName()) && XSL_NAMESPACE.equals(childElem.getNamespaceURI())
					&& funcName.equals(childElem.getAttribute("name"))) {
				return childElem;
			}
		}
		return null;
	}

	/**
	 * Walks up the ancestor chain of {@code startElem} to find the first
	 * {@code xsl:variable} or {@code xsl:param} whose {@code @name} equals
	 * {@code varName}.
	 */
	private static DOMElement findVariableDecl(DOMElement startElem, String varName) {
		DOMNode ancestor = startElem != null ? startElem.getParentNode() : null;
		while (ancestor != null) {
			if (ancestor.isElement()) {
				for (DOMNode child : ancestor.children()) {
					if (!child.isElement()) {
						continue;
					}
					DOMElement childElem = (DOMElement) child;
					String local = childElem.getLocalName();
					if (XSL_NAMESPACE.equals(childElem.getNamespaceURI())
							&& ("variable".equals(local) || "param".equals(local))
							&& varName.equals(childElem.getAttribute("name"))) {
						return childElem;
					}
				}
			}
			ancestor = ancestor.getParentNode();
		}
		return null;
	}
}
