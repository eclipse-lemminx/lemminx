/**
 *  Copyright (c) 2018 Angelo ZERR.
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
package org.eclipse.lemminx.extensions.xsd.contentmodel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.xerces.impl.Constants;
import org.apache.xerces.impl.xs.XMLSchemaLoader;
import org.apache.xerces.impl.xs.XSLoaderImpl;
import org.apache.xerces.xs.XSModel;
import org.eclipse.lemminx.dom.DOMDocument;
import org.eclipse.lemminx.dom.NoNamespaceSchemaLocation;
import org.eclipse.lemminx.dom.SchemaLocation;
import org.eclipse.lemminx.dom.SchemaLocationHint;
import org.eclipse.lemminx.extensions.contentmodel.model.CMDocument;
import org.eclipse.lemminx.extensions.contentmodel.model.ContentModelManager;
import org.eclipse.lemminx.extensions.contentmodel.model.ContentModelProvider;
import org.eclipse.lemminx.extensions.contentmodel.settings.XMLSchemaSettings;
import org.eclipse.lemminx.extensions.xerces.AbstractLSPErrorReporter;
import org.eclipse.lemminx.extensions.xerces.LSPXMLEntityManager;
import org.eclipse.lemminx.extensions.xerces.ReflectionUtils;
import org.eclipse.lemminx.extensions.xsd.utils.XSDProcessingOptions;
import org.eclipse.lemminx.extensions.xsd.utils.XSDVersionUtils;
import org.eclipse.lemminx.extensions.contentmodel.model.InvalidGrammarException;
import org.eclipse.lemminx.uriresolver.CacheResourceDownloadingException;
import org.eclipse.lemminx.uriresolver.URIResolverExtensionManager;
import org.eclipse.lemminx.utils.DOMUtils;
import org.eclipse.lemminx.utils.StringUtils;
import org.w3c.dom.DOMError;
import org.w3c.dom.DOMErrorHandler;

/**
 * XSD content model provider.
 */
public class CMXSDContentModelProvider implements ContentModelProvider {

	private static final Logger LOGGER = Logger.getLogger(CMXSDContentModelProvider.class.getName());

	private static final String XSI_SCHEMA_LOCATION_BINDING_KIND = "xsi:schemaLocation";

	private static final String XSI_NO_NAMESPACE_SCHEMA_LOCATION_BINDING_KIND = "xsi:noNamespaceSchemaLocation";
	private final URIResolverExtensionManager resolverExtensionManager;

	private final ContentModelManager contentModelManager;

	public CMXSDContentModelProvider(URIResolverExtensionManager resolverExtensionManager) {
		this(resolverExtensionManager, null);
	}

	/**
	 * @param resolverExtensionManager the URI resolver.
	 * @param contentModelManager      the content model manager which provides
	 *                                 the XML Schema settings, or null to use the
	 *                                 default ones.
	 */
	public CMXSDContentModelProvider(URIResolverExtensionManager resolverExtensionManager,
			ContentModelManager contentModelManager) {
		this.resolverExtensionManager = resolverExtensionManager;
		this.contentModelManager = contentModelManager;
	}

	@Override
	public boolean adaptFor(DOMDocument document, boolean internal) {
		if (internal) {
			return false;
		}
		return document.hasSchemaLocation() || document.hasNoNamespaceSchemaLocation();
	}

	@Override
	public boolean adaptFor(String uri) {
		return DOMUtils.isXSD(uri);
	}

	@Override
	public Collection<Identifier> getIdentifiers(DOMDocument xmlDocument, String namespaceURI) {
		Collection<Identifier> identifiers = new ArrayList<>();
		SchemaLocation schemaLocation = xmlDocument.getSchemaLocation();
		if (schemaLocation != null) {
			if (namespaceURI == null) {
				for (SchemaLocationHint locationHint : schemaLocation.getSchemaLocationHints()) {
					String location = locationHint.getHint();
					if (!StringUtils.isEmpty(location)) {
						identifiers.add(new Identifier(null, location, locationHint, XSI_SCHEMA_LOCATION_BINDING_KIND));
					}
				}
			} else {
				SchemaLocationHint locationHint = schemaLocation.getLocationHint(namespaceURI);
				if (locationHint != null) {
					String location = locationHint.getHint();
					if (!StringUtils.isEmpty(location)) {
						identifiers.add(new Identifier(null, location, locationHint, XSI_SCHEMA_LOCATION_BINDING_KIND));
					}
				}
			}
		} else {
			NoNamespaceSchemaLocation noNamespaceSchemaLocation = xmlDocument.getNoNamespaceSchemaLocation();
			if (noNamespaceSchemaLocation != null) {
				if (namespaceURI == null) {
					// xsi:noNamespaceSchemaLocation doesn't define namespaces
					String location = noNamespaceSchemaLocation.getLocation();
					if (!StringUtils.isEmpty(location)) {
						identifiers.add(
								new Identifier(null, location, noNamespaceSchemaLocation.getAttr().getNodeAttrValue(),
										XSI_NO_NAMESPACE_SCHEMA_LOCATION_BINDING_KIND));
					}
				}
			}
		}
		return identifiers;
	}

	@Override
	public CMDocument createCMDocument(String key, boolean resolveExternalEntities) {
		List<String> errors = new ArrayList<>();
		XSDProcessingOptions xsdOptions = createXSDProcessingOptions(key);
		XSLoaderImpl loader = getLoader(errors, xsdOptions);
		XSModel model = loader.loadURI(key);
		if (model != null) {
			return new CMXSDDocument(model, loader, xsdOptions.isXSD11(), contentModelManager);
		}
		if (!errors.isEmpty()) {
			throw new InvalidGrammarException(errors);
		}
		return null;
	}

	@Override
	public CMDocument createInternalCMDocument(DOMDocument xmlDocument, boolean resolveExternalEntities) {
		return null;
	}

	public XSLoaderImpl getLoader() {
		return getLoader(null, createXSDProcessingOptions(null));
	}

	/**
	 * @param uri the URI of the XML Schema to load, used to detect its version, or
	 *            null.
	 */
	private XSDProcessingOptions createXSDProcessingOptions(String uri) {
		XMLSchemaSettings schemaSettings = contentModelManager != null ? contentModelManager.getSchemaSettings()
				: null;
		return XSDProcessingOptions.create(schemaSettings, () -> uri != null && XSDVersionUtils.declaresXSD11(uri));
	}

	/**
	 * @param errors     the list which collects the errors, or null.
	 * @param xsdOptions the options used to load the XML Schemas.
	 */
	private XSLoaderImpl getLoader(List<String> errors, XSDProcessingOptions xsdOptions) {
		LSPXMLEntityManager entityManager = new LSPXMLEntityManager(null, null);
		entityManager.setEntityResolver(resolverExtensionManager);

		XSLoaderImpl loader = new XSLoaderImpl();
		loader.setParameter("http://apache.org/xml/properties/internal/entity-resolver", resolverExtensionManager);
		loader.setParameter("http://apache.org/xml/properties/internal/entity-manager", entityManager);
		loader.setParameter(Constants.DOM_ERROR_HANDLER, new DOMErrorHandler() {

			@Override
			public boolean handleError(DOMError error) {
				if (error.getRelatedException() instanceof CacheResourceDownloadingException) {
					throw ((CacheResourceDownloadingException) error.getRelatedException());
				}
				if (errors != null && error.getMessage() != null) {
					errors.add(error.getMessage());
				}
				return false;
			}
		});

		try {
			XMLSchemaLoader schemaLoader = ReflectionUtils.getFieldValue(loader, "fSchemaLoader");
			AbstractLSPErrorReporter.initializeReporter(schemaLoader, null, entityManager);
			// After initializeReporter(), which replaces the schema parser that receives
			// some options
			xsdOptions.applyTo(schemaLoader);
		} catch (Exception e) {
			LOGGER.log(Level.SEVERE, "Error while initializing XML Schema loader for content model.", e);
		}

		return loader;
	}

}
