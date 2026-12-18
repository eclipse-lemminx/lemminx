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
package org.eclipse.lemminx.xpath;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Singleton catalog of XPath built-in functions, operators, axes, kind tests,
 * and atomic types loaded from JSON resource files on the classpath.
 *
 * <h3>Function files</h3>
 * <ul>
 *   <li>{@code functions-1.0.json} — XPath 1.0 functions</li>
 *   <li>{@code functions-2.0.json} — XPath 2.0 additions</li>
 *   <li>{@code functions-3.0.json} — XPath 3.0 additions</li>
 * </ul>
 *
 * <h3>Operator files</h3>
 * <ul>
 *   <li>{@code operators-1.0.json} — XPath 1.0 operators</li>
 *   <li>{@code operators-2.0.json} — XPath 2.0 operators</li>
 *   <li>{@code operators-3.0.json} — XPath 3.0 operators</li>
 * </ul>
 *
 * <h3>Axis files</h3>
 * <ul>
 *   <li>{@code axes-1.0.json} — XPath 1.0 axes</li>
 * </ul>
 *
 * <h3>Kind-test files</h3>
 * <ul>
 *   <li>{@code kind-tests-1.0.json} — XPath 1.0 kind tests</li>
 *   <li>{@code kind-tests-2.0.json} — XPath 2.0 additions</li>
 *   <li>{@code kind-tests-3.0.json} — XPath 3.0 additions</li>
 * </ul>
 *
 * <h3>Atomic-type files</h3>
 * <ul>
 *   <li>{@code atomic-types-2.0.json} — XPath 2.0 atomic types</li>
 * </ul>
 *
 * <p>Entries from earlier versions are included in later versions
 * (cumulative). {@link #getFunctions(XPathVersion)},
 * {@link #getOperators(XPathVersion)}, {@link #getAxes(XPathVersion)},
 * {@link #getKindTests(XPathVersion)}, and {@link #getAtomicTypes(XPathVersion)}
 * therefore return all entries valid up to and including the given version.</p>
 */
public class XPathFunctionCatalog {

	private static final Logger LOGGER = Logger.getLogger(XPathFunctionCatalog.class.getName());

	private static volatile XPathFunctionCatalog INSTANCE;

	/** All functions keyed by name for O(1) hover lookup. */
	private final Map<String, XPathFunction> byName;

	/** Cumulative function lists: index 0=1.0, 1=2.0, 2=3.0. */
	private final List<List<XPathFunction>> functionsByVersion;

	/** All operators keyed by keyword for O(1) hover lookup. */
	private final Map<String, XPathOperator> operatorsByKeyword;

	/** Cumulative operator lists: index 0=1.0, 1=2.0, 2=3.0. */
	private final List<List<XPathOperator>> operatorsByVersion;

	/** All axes keyed by keyword for O(1) hover lookup. */
	private final Map<String, XPathAxis> axesByKeyword;

	/** Cumulative axis lists: index 0=1.0, 1=2.0, 2=3.0. */
	private final List<List<XPathAxis>> axesByVersion;

	/** All kind tests keyed by keyword for O(1) hover lookup. */
	private final Map<String, XPathKindTestEntry> kindTestsByKeyword;

	/** Cumulative kind-test lists: index 0=1.0, 1=2.0, 2=3.0. */
	private final List<List<XPathKindTestEntry>> kindTestsByVersion;

	/** All atomic types keyed by keyword for O(1) hover lookup. */
	private final Map<String, XPathAtomicType> atomicTypesByKeyword;

	/** Cumulative atomic-type lists: index 0=1.0, 1=2.0, 2=3.0. */
	private final List<List<XPathAtomicType>> atomicTypesByVersion;

	private XPathFunctionCatalog() {
		Map<String, XPathFunction> nameMap = new LinkedHashMap<>();
		List<List<XPathFunction>> fnLists = new ArrayList<>();
		Map<String, XPathOperator> opMap = new LinkedHashMap<>();
		List<List<XPathOperator>> opLists = new ArrayList<>();
		Map<String, XPathAxis> axMap = new LinkedHashMap<>();
		List<List<XPathAxis>> axLists = new ArrayList<>();
		Map<String, XPathKindTestEntry> ktMap = new LinkedHashMap<>();
		List<List<XPathKindTestEntry>> ktLists = new ArrayList<>();
		Map<String, XPathAtomicType> atMap = new LinkedHashMap<>();
		List<List<XPathAtomicType>> atLists = new ArrayList<>();

		String[] versions = { "1.0", "2.0", "3.0" };
		List<XPathFunction> cumulativeFn = new ArrayList<>();
		List<XPathOperator> cumulativeOp = new ArrayList<>();
		List<XPathAxis> cumulativeAx = new ArrayList<>();
		List<XPathKindTestEntry> cumulativeKt = new ArrayList<>();
		List<XPathAtomicType> cumulativeAt = new ArrayList<>();

		for (String ver : versions) {
			// --- functions ---
			List<XPathFunction> fns = loadFunctions("functions-" + ver + ".json", ver);
			cumulativeFn = new ArrayList<>(cumulativeFn);
			cumulativeFn.addAll(fns);
			fnLists.add(Collections.unmodifiableList(new ArrayList<>(cumulativeFn)));
			for (XPathFunction fn : fns) {
				nameMap.put(fn.getName(), fn);
			}

			// --- operators ---
			List<XPathOperator> ops = loadOperators("operators-" + ver + ".json", ver);
			cumulativeOp = new ArrayList<>(cumulativeOp);
			cumulativeOp.addAll(ops);
			opLists.add(Collections.unmodifiableList(new ArrayList<>(cumulativeOp)));
			for (XPathOperator op : ops) {
				opMap.put(op.getKeyword(), op);
			}

			// --- axes ---
			List<XPathAxis> axes = loadAxes("axes-" + ver + ".json", ver);
			cumulativeAx = new ArrayList<>(cumulativeAx);
			cumulativeAx.addAll(axes);
			axLists.add(Collections.unmodifiableList(new ArrayList<>(cumulativeAx)));
			for (XPathAxis ax : axes) {
				axMap.put(ax.getKeyword(), ax);
			}

			// --- kind tests ---
			List<XPathKindTestEntry> kts = loadKindTests("kind-tests-" + ver + ".json", ver);
			cumulativeKt = new ArrayList<>(cumulativeKt);
			cumulativeKt.addAll(kts);
			ktLists.add(Collections.unmodifiableList(new ArrayList<>(cumulativeKt)));
			for (XPathKindTestEntry kt : kts) {
				ktMap.put(kt.getKeyword(), kt);
			}

			// --- atomic types ---
			List<XPathAtomicType> ats = loadAtomicTypes("atomic-types-" + ver + ".json", ver);
			cumulativeAt = new ArrayList<>(cumulativeAt);
			cumulativeAt.addAll(ats);
			atLists.add(Collections.unmodifiableList(new ArrayList<>(cumulativeAt)));
			for (XPathAtomicType at : ats) {
				atMap.put(at.getKeyword(), at);
			}
		}

		this.byName = Collections.unmodifiableMap(nameMap);
		this.functionsByVersion = Collections.unmodifiableList(fnLists);
		this.operatorsByKeyword = Collections.unmodifiableMap(opMap);
		this.operatorsByVersion = Collections.unmodifiableList(opLists);
		this.axesByKeyword = Collections.unmodifiableMap(axMap);
		this.axesByVersion = Collections.unmodifiableList(axLists);
		this.kindTestsByKeyword = Collections.unmodifiableMap(ktMap);
		this.kindTestsByVersion = Collections.unmodifiableList(ktLists);
		this.atomicTypesByKeyword = Collections.unmodifiableMap(atMap);
		this.atomicTypesByVersion = Collections.unmodifiableList(atLists);
	}

	public static XPathFunctionCatalog getInstance() {
		if (INSTANCE == null) {
			synchronized (XPathFunctionCatalog.class) {
				if (INSTANCE == null) {
					INSTANCE = new XPathFunctionCatalog();
				}
			}
		}
		return INSTANCE;
	}

	// -------------------------------------------------------------------------
	// Public API
	// -------------------------------------------------------------------------

	/** Returns the function with the given name, or {@code null} if unknown. */
	public XPathFunction getFunction(String name) {
		return byName.get(name);
	}

	/** Returns all functions available for the given XPath version (cumulative). */
	public List<XPathFunction> getFunctions(XPathVersion version) {
		return functionsByVersion.get(versionIndex(version));
	}

	/**
	 * Returns the operator with the given keyword, or {@code null} if unknown.
	 * The keyword is the full label, e.g. {@code "instance of"} or {@code "or"}.
	 */
	public XPathOperator getOperator(String keyword) {
		return operatorsByKeyword.get(keyword);
	}

	/**
	 * Checks if the specified range in the text matches an operator keyword,
	 * without creating a String allocation.
	 * 
	 * @param text the character sequence to check
	 * @param start the start index (inclusive)
	 * @param end the end index (exclusive)
	 * @return true if the range matches an operator keyword
	 */
	public boolean isOperator(CharSequence text, int start, int end) {
		if (start < 0 || end > text.length() || start >= end) {
			return false;
		}
		int length = end - start;
		// Check each operator keyword
		for (String keyword : operatorsByKeyword.keySet()) {
			if (keyword.length() == length) {
				boolean matches = true;
				for (int i = 0; i < length; i++) {
					if (text.charAt(start + i) != keyword.charAt(i)) {
						matches = false;
						break;
					}
				}
				if (matches) {
					return true;
				}
			}
		}
		return false;
	}

	/** Returns all operators available for the given XPath version (cumulative). */
	public List<XPathOperator> getOperators(XPathVersion version) {
		return operatorsByVersion.get(versionIndex(version));
	}

	/**
	 * Returns the axis with the given keyword (e.g. {@code "child::"}),
	 * or {@code null} if unknown.
	 */
	public XPathAxis getAxis(String keyword) {
		return axesByKeyword.get(keyword);
	}

	/** Returns all axes available for the given XPath version (cumulative). */
	public List<XPathAxis> getAxes(XPathVersion version) {
		return axesByVersion.get(versionIndex(version));
	}

	/**
	 * Returns the kind test catalog entry with the given keyword (e.g. {@code "element()"}),
	 * or {@code null} if unknown.
	 */
	public XPathKindTestEntry getKindTest(String keyword) {
		return kindTestsByKeyword.get(keyword);
	}

	/** Returns all kind test catalog entries available for the given XPath version (cumulative). */
	public List<XPathKindTestEntry> getKindTests(XPathVersion version) {
		return kindTestsByVersion.get(versionIndex(version));
	}

	/**
	 * Returns the atomic type with the given keyword (e.g. {@code "xs:string"}),
	 * or {@code null} if unknown.
	 */
	public XPathAtomicType getAtomicType(String keyword) {
		return atomicTypesByKeyword.get(keyword);
	}

	/** Returns all atomic types available for the given XPath version (cumulative). */
	public List<XPathAtomicType> getAtomicTypes(XPathVersion version) {
		return atomicTypesByVersion.get(versionIndex(version));
	}

	// -------------------------------------------------------------------------
	// Loaders
	// -------------------------------------------------------------------------

	private List<XPathFunction> loadFunctions(String resource, String minVersion) {
		JsonArray array = loadJson(resource);
		if (array == null) {
			return Collections.emptyList();
		}
		List<XPathFunction> result = new ArrayList<>();
		for (JsonElement el : array) {
			JsonObject obj = el.getAsJsonObject();
			String signature   = obj.has("signature")   ? obj.get("signature").getAsString()   : "";
			String description = obj.has("description") ? obj.get("description").getAsString() : "";
			String specUrl     = obj.has("specUrl")     ? obj.get("specUrl").getAsString()     : "";
			if (signature.isEmpty()) {
				continue;
			}
			XPathFunctionSignatureParser.ParsedSignature parsed =
					XPathFunctionSignatureParser.parse(signature);
			result.add(new XPathFunction(parsed.name, parsed.params, parsed.returnType,
					description, specUrl, minVersion));
		}
		return result;
	}

	private List<XPathOperator> loadOperators(String resource, String minVersion) {
		JsonArray array = loadJson(resource);
		if (array == null) {
			return Collections.emptyList();
		}
		List<XPathOperator> result = new ArrayList<>();
		for (JsonElement el : array) {
			JsonObject obj = el.getAsJsonObject();
			String keyword     = obj.has("keyword")     ? obj.get("keyword").getAsString()     : "";
			String description = obj.has("description") ? obj.get("description").getAsString() : "";
			String specUrl     = obj.has("specUrl")     ? obj.get("specUrl").getAsString()     : "";
			String snippet     = obj.has("snippet")     ? obj.get("snippet").getAsString()     : null;
			List<String> params = null;
			if (obj.has("params")) {
				params = new ArrayList<>();
				for (JsonElement p : obj.getAsJsonArray("params")) {
					params.add(p.getAsString());
				}
			}
			if (keyword.isEmpty()) {
				continue;
			}
			result.add(new XPathOperator(keyword, params, snippet, description, specUrl, minVersion));
		}
		return result;
	}

	private List<XPathAxis> loadAxes(String resource, String minVersion) {
		JsonArray array = loadJson(resource);
		if (array == null) {
			return Collections.emptyList();
		}
		List<XPathAxis> result = new ArrayList<>();
		for (JsonElement el : array) {
			JsonObject obj = el.getAsJsonObject();
			String keyword     = obj.has("keyword")     ? obj.get("keyword").getAsString()     : "";
			String defaultTest = obj.has("defaultTest") ? obj.get("defaultTest").getAsString() : "";
			String description = obj.has("description") ? obj.get("description").getAsString() : "";
			String specUrl     = obj.has("specUrl")     ? obj.get("specUrl").getAsString()     : "";
			if (keyword.isEmpty()) {
				continue;
			}
			result.add(new XPathAxis(keyword, defaultTest, description, specUrl, minVersion));
		}
		return result;
	}

	private List<XPathKindTestEntry> loadKindTests(String resource, String minVersion) {
		JsonArray array = loadJson(resource);
		if (array == null) {
			return Collections.emptyList();
		}
		List<XPathKindTestEntry> result = new ArrayList<>();
		for (JsonElement el : array) {
			JsonObject obj = el.getAsJsonObject();
			String keyword     = obj.has("keyword")     ? obj.get("keyword").getAsString()     : "";
			String snippet     = obj.has("snippet")     ? obj.get("snippet").getAsString()     : null;
			String description = obj.has("description") ? obj.get("description").getAsString() : "";
			String specUrl     = obj.has("specUrl")     ? obj.get("specUrl").getAsString()     : "";
			if (keyword.isEmpty()) {
				continue;
			}
			result.add(new XPathKindTestEntry(keyword, snippet, description, specUrl, minVersion));
		}
		return result;
	}

	private List<XPathAtomicType> loadAtomicTypes(String resource, String minVersion) {
		JsonArray array = loadJson(resource);
		if (array == null) {
			return Collections.emptyList();
		}
		List<XPathAtomicType> result = new ArrayList<>();
		for (JsonElement el : array) {
			JsonObject obj = el.getAsJsonObject();
			String keyword     = obj.has("keyword")     ? obj.get("keyword").getAsString()     : "";
			String description = obj.has("description") ? obj.get("description").getAsString() : "";
			String specUrl     = obj.has("specUrl")     ? obj.get("specUrl").getAsString()     : "";
			if (keyword.isEmpty()) {
				continue;
			}
			result.add(new XPathAtomicType(keyword, description, specUrl, minVersion));
		}
		return result;
	}

	private JsonArray loadJson(String resource) {
		try (InputStream is = XPathFunctionCatalog.class.getResourceAsStream(resource)) {
			if (is == null) {
				LOGGER.warning("XPath catalog resource not found: " + resource);
				return null;
			}
			try (Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
				return JsonParser.parseReader(reader).getAsJsonArray();
			}
		} catch (Exception e) {
			LOGGER.log(Level.WARNING, "Failed to load XPath catalog: " + resource, e);
			return null;
		}
	}

	// -------------------------------------------------------------------------

	private static int versionIndex(XPathVersion version) {
		if (version == null || version == XPathVersion.XPath_1_0) {
			return 0;
		}
		if (version == XPathVersion.XPath_2_0) {
			return 1;
		}
		// XPath 3.0 and 3.1 both map to index 2
		return 2;
	}
}
