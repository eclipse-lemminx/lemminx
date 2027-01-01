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
package org.eclipse.lemminx.services;

import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.eclipse.lemminx.dom.DOMDocument;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.RemovalListener;
import com.google.common.cache.RemovalNotification;

/**
 * Cache for closed (non-open) DOM documents using Guava Cache.
 * 
 * <p>
 * This cache stores parsed documents that are not currently open in the editor
 * to avoid re-parsing them repeatedly during operations like XPath completion.
 * Documents are automatically evicted based on:
 * <ul>
 * <li>Maximum size (LRU eviction when limit reached)</li>
 * <li>Time-based expiration (after 5 minutes of inactivity)</li>
 * </ul>
 * </p>
 * 
 * <p>
 * Thread-safe implementation using Guava's concurrent cache.
 * </p>
 * 
 * <p>
 * The cache is automatically invalidated when documents are opened, closed, 
 * or modified to ensure consistency.
 * </p>
 */
public class ClosedDocumentCache {

	private static final Logger LOGGER = Logger.getLogger(ClosedDocumentCache.class.getName());

	/**
	 * Default maximum number of cached documents.
	 */
	private static final int DEFAULT_MAX_SIZE = 50;

	/**
	 * Default expiration time after last access (in minutes).
	 */
	private static final int DEFAULT_EXPIRE_AFTER_ACCESS_MINUTES = 5;

	private final Cache<String, DOMDocument> cache;

	/**
	 * Creates a cache with default settings:
	 * <ul>
	 * <li>Maximum size: 50 documents</li>
	 * <li>Expiration: 5 minutes after last access</li>
	 * </ul>
	 */
	public ClosedDocumentCache() {
		this(DEFAULT_MAX_SIZE, DEFAULT_EXPIRE_AFTER_ACCESS_MINUTES);
	}

	/**
	 * Creates a cache with the specified maximum size and default expiration time.
	 * 
	 * @param maxSize maximum number of documents to cache
	 */
	public ClosedDocumentCache(int maxSize) {
		this(maxSize, DEFAULT_EXPIRE_AFTER_ACCESS_MINUTES);
	}

	/**
	 * Creates a cache with the specified maximum size and expiration time.
	 * 
	 * @param maxSize                   maximum number of documents to cache
	 * @param expireAfterAccessMinutes  expiration time in minutes after last access
	 */
	public ClosedDocumentCache(int maxSize, int expireAfterAccessMinutes) {
		this.cache = CacheBuilder.newBuilder()
				.maximumSize(maxSize)
				.expireAfterAccess(expireAfterAccessMinutes, TimeUnit.MINUTES)
				.removalListener(new RemovalListener<String, DOMDocument>() {
					@Override
					public void onRemoval(RemovalNotification<String, DOMDocument> notification) {
						LOGGER.fine("Evicting document from cache: " + notification.getKey() 
								+ " (cause: " + notification.getCause() + ")");
					}
				})
				.build();
	}

	/**
	 * Gets a document from the cache.
	 * 
	 * @param uri the document URI
	 * @return the cached document, or null if not in cache
	 */
	public DOMDocument get(String uri) {
		if (uri == null) {
			return null;
		}
		return cache.getIfPresent(uri);
	}

	/**
	 * Puts a document in the cache.
	 * 
	 * @param uri      the document URI
	 * @param document the document to cache
	 */
	public void put(String uri, DOMDocument document) {
		if (uri != null && document != null) {
			cache.put(uri, document);
			LOGGER.fine("Cached document: " + uri + " (cache size: " + cache.size() + ")");
		}
	}

	/**
	 * Removes a document from the cache.
	 * 
	 * @param uri the document URI
	 */
	public void remove(String uri) {
		if (uri != null) {
			cache.invalidate(uri);
			LOGGER.fine("Removed document from cache: " + uri);
		}
	}

	/**
	 * Clears all documents from the cache.
	 */
	public void clear() {
		long size = cache.size();
		cache.invalidateAll();
		LOGGER.fine("Cleared document cache (" + size + " documents)");
	}

	/**
	 * Returns the approximate number of cached documents.
	 * 
	 * @return the cache size
	 */
	public long size() {
		return cache.size();
	}

	/**
	 * Performs maintenance operations on the cache (cleanup of expired entries).
	 * This is called automatically by Guava but can be invoked manually if needed.
	 */
	public void cleanUp() {
		cache.cleanUp();
	}
}