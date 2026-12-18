/*******************************************************************************
* Copyright (c) 2018 Red Hat Inc. and others.
* All rights reserved. This program and the accompanying materials
* which accompanies this distribution, and is available at
* http://www.eclipse.org/legal/epl-v20.html
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*     Red Hat Inc. - initial API and implementation
*******************************************************************************/
package org.eclipse.lemminx.utils;

/**
 * URIUtils
 */
public class URIUtils {

	private URIUtils() {
	}

	/**
	 * Returns <code>true</code> if the given URL is a file resource,
	 * <code>false</code> otherwise.
	 * 
	 * @param resourceURI
	 * @return <code>true</code> if the given URL is a file resource, false
	 *         otherwise.
	 */
	public static boolean isFileResource(String resourceURI) {
		return resourceURI != null && (resourceURI.startsWith("file:"));
	}

	/**
	 * Resolves a relative URI reference against a base URI by string manipulation,
	 * preserving the URI prefix (including {@code file:///} triple-slash).
	 *
	 * <p>Java's {@link java.net.URI#resolve(String)} loses the empty authority of
	 * {@code file:///} URIs, turning {@code file:///path/file.xml} into
	 * {@code file:/path/file.xml}. This method avoids that by stripping the
	 * filename component of {@code baseUri} and appending {@code relative}.</p>
	 *
	 * @param baseUri  the absolute base URI (e.g. {@code file:///workspace/order.xsl})
	 * @param relative the relative reference (e.g. {@code order.xml})
	 * @return the resolved absolute URI string, or {@code relative} if {@code baseUri}
	 *         contains no {@code /}
	 */
	public static String resolve(String baseUri, String relative) {
		int lastSlash = baseUri != null ? baseUri.lastIndexOf('/') : -1;
		return lastSlash >= 0 ? baseUri.substring(0, lastSlash + 1) + relative : relative;
	}

	/**
	 * Returns a well folder URI which ends with '/' according the URI specification
	 * https://tools.ietf.org/html/rfc3986#section-6 which is used with Xerces
	 * XMLEntityManager#expandSystemId
	 *
	 * @param uri
	 * @return a well folder URI which ends with '/'
	 */
	public static String sanitizingUri(String uri) {
		if (StringUtils.isEmpty(uri)) {
			return uri;
		}
		if (uri.charAt(uri.length() - 1) != '/') {
			return uri + "/";
		}
		return uri;
	}

}