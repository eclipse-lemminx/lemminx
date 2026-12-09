/**
 *  Copyright (c) 2018 Angelo ZERR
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
package org.eclipse.lemminx.settings;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.lemminx.commons.config.ConfigurationScope;
import org.eclipse.lemminx.commons.config.Scope;
import org.eclipse.lemminx.dom.DOMElement;
import org.eclipse.lemminx.extensions.xsi.settings.XSISchemaLocationSplit;
import org.eclipse.lemminx.services.format.FormatElementCategory;
import org.eclipse.lsp4j.FormattingOptions;

/**
 * This class is the root of all formatting settings. It is necessary to update
 * this class for any new additions.
 *
 * All defaults should be set here to eventually be overridden if needed.
 */
public class XMLFormattingOptions extends org.eclipse.lemminx.settings.LSPFormattingOptions {

	public static final String DEFAULT_QUOTATION = "\"";

	public static final int DEFAULT_PRESERVER_NEW_LINES = 2;

	public static final int DEFAULT_TAB_SIZE = 2;

	public static final EnforceQuoteStyle DEFAULT_ENFORCE_QUOTE_STYLE = EnforceQuoteStyle.ignore;

	public static final boolean DEFAULT_PRESERVE_ATTR_LINE_BREAKS = true;

	public static final boolean DEFAULT_TRIM_TRAILING_SPACES = false;

	public static final int DEFAULT_SPLIT_ATTRIBUTES_INDENT_SIZE = 2;

	public static final int DEFAULT_CLOSING_BRACKET_INDENT_SIZE = -1;

	public static final String DEFAULT_XSI_SCHEMA_LOCATION_SPLIT = XSISchemaLocationSplit.onPair.name();

	public static final boolean DEFAULT_CLOSING_BRACKET_NEW_LINE = false;

	/**
	 * Controls how mixed content (text + child elements) is formatted.
	 *
	 * <ul>
	 * <li>{@link #normalize} (default) — backward-compatible behavior. Collapses
	 * whitespace (including newlines) to single spaces within text nodes. Line
	 * breaks in whitespace-only gaps between sibling elements are preserved with
	 * normalized indentation. No block/inline element distinction. Use case:
	 * {@code 
	 * <p>
	 * text\n  <b>bold</b>  more
	 * </p>
	 * } → {@code 
	 * <p>
	 * text <b>bold</b> more
	 * </p>
	 * } (newline in text joined). Use case: {@code 
	 * <p>
	 * \n  <b>bold</b>\n  <i>more</i>\n
	 * </p>
	 * } → line breaks between elements preserved.</li>
	 *
	 * <li>{@link #reflow} — smart wrapping. Collapses inline whitespace to a single
	 * space but preserves newlines within text nodes (unlike {@code normalize}
	 * which collapses them). When {@code maxLineWidth} is set, content soft-wraps
	 * at word and element boundaries. Block elements (those listed in
	 * {@code blockElements}) always start on their own line, and text after a block
	 * element starts on a new line. Use case: {@code 
	 * <p>
	 * text <b>bold</b> more
	 * </p>
	 * } with {@code maxLineWidth=40} → wraps overflowing content to new lines.</li>
	 *
	 * <li>{@link #expand} — always put each mixed content child on its own line
	 * (one child per line), regardless of {@code maxLineWidth}. Use case: {@code 
	 * <p>
	 * text <b>bold</b>
	 * </p>
	 * } → {@code 
	 * <p>
	 * \n  text\n  <b>bold</b>\n
	 * </p>
	 * }.</li>
	 *
	 * <li>{@link #preserve} — don't reformat mixed content at all. Use case:
	 * {@code 
	 * <p>
	 * text   <b>bold</b>  more
	 * </p>
	 * } → unchanged.</li>
	 * </ul>
	 */
	public static enum MixedContent {
		normalize, reflow, expand, preserve;
	}

	public static final List<String> DEFAULT_PRESERVE_SPACE = Arrays.asList("xsl:text", //
			"xsl:comment", //
			"xsl:processing-instruction", //
			"literallayout", //
			"programlisting", //
			"screen", //
			"synopsis", //
			"pre", //
			"xd:pre", //
			"style", //
			"script");

	@Scope(ConfigurationScope.RESOURCE)
	private boolean legacy;
	@Scope(ConfigurationScope.RESOURCE)
	private int maxLineWidth;

	/**
	 * Controls how attributes are wrapped across lines. Values follow the same
	 * naming convention as VS Code's {@code html.format.wrapAttributes} for
	 * consistency, so users familiar with HTML formatting will recognize the
	 * behavior.
	 *
	 * <p>
	 * Legacy values {@link #splitNewLine} and {@link #alignWithFirstAttr} are kept
	 * for backward compatibility but are deprecated in favor of the new names.
	 * </p>
	 */
	public static enum SplitAttributes {
		/**
		 * Keep existing attribute layout; only wrap when {@code maxLineWidth} is
		 * exceeded.
		 */
		preserve,

		/** @deprecated Use {@link #forceExpandMultiline} instead. */
		@Deprecated
		splitNewLine,

		/** @deprecated Use {@link #forceAligned} instead. */
		@Deprecated
		alignWithFirstAttr,

		/**
		 * Wrap when line exceeds {@code maxLineWidth}, indent with
		 * {@code splitAttributesIndentSize}.
		 */
		auto,

		/**
		 * Always wrap each attribute except the first, indent with
		 * {@code splitAttributesIndentSize}.
		 */
		force,

		/**
		 * Always wrap each attribute except the first, align with the first attribute.
		 */
		forceAligned("force-aligned"),

		/** Always wrap every attribute (including the first) onto its own line. */
		forceExpandMultiline("force-expand-multiline"),

		/**
		 * Wrap when line exceeds {@code maxLineWidth}, align with the first attribute.
		 */
		alignedMultiple("aligned-multiple"),

		/**
		 * Preserve existing line breaks but align wrapped attributes with the first
		 * attribute.
		 */
		preserveAligned("preserve-aligned");

		private final String alias;

		SplitAttributes() {
			this.alias = name();
		}

		SplitAttributes(String alias) {
			this.alias = alias;
		}

		private static final Map<String, SplitAttributes> VALUES = new HashMap<>();
		static {
			for (SplitAttributes sa : values()) {
				VALUES.put(sa.toString(), sa);
			}
		}

		@Override
		public String toString() {
			return alias;
		}

		/**
		 * Parse a string value into a {@link SplitAttributes}, supporting both
		 * camelCase enum names and hyphenated JSON names.
		 */
		public static SplitAttributes fromString(String value) {
			if (value == null) {
				return preserve;
			}
			SplitAttributes result = VALUES.get(value);
			return result != null ? result : preserve;
		}

		/**
		 * Returns true if attributes should always be split regardless of line width.
		 */
		public boolean isAlwaysSplit() {
			switch (this) {
			case splitNewLine:
			case alignWithFirstAttr:
			case force:
			case forceAligned:
			case forceExpandMultiline:
				return true;
			default:
				return false;
			}
		}

		/** Returns true if the first attribute should also be placed on a new line. */
		public boolean isExpandFirstAttribute() {
			return this == splitNewLine || this == forceExpandMultiline;
		}

		/** Returns true if attributes should align with the first attribute. */
		public boolean isAlignWithFirstAttr() {
			switch (this) {
			case alignWithFirstAttr:
			case forceAligned:
			case alignedMultiple:
			case preserveAligned:
				return true;
			default:
				return false;
			}
		}

		/** Returns true if this mode preserves existing line breaks. */
		public boolean isPreserve() {
			return this == preserve || this == preserveAligned;
		}

		/**
		 * Returns true if splitting is conditional on {@code maxLineWidth} overflow.
		 */
		public boolean isSplitOnOverflow() {
			return this == auto || this == alignedMultiple;
		}
	}

	@Scope(ConfigurationScope.RESOURCE)
	private String splitAttributes;
	@Scope(ConfigurationScope.RESOURCE)
	private boolean joinCDATALines;
	@Scope(ConfigurationScope.RESOURCE)
	private boolean formatComments;
	@Scope(ConfigurationScope.RESOURCE)
	private boolean joinCommentLines;
	@Scope(ConfigurationScope.RESOURCE)
	private boolean enabled;
	@Scope(ConfigurationScope.RESOURCE)
	private boolean spaceBeforeEmptyCloseTag;
	@Scope(ConfigurationScope.RESOURCE)
	private boolean joinContentLines;
	@Scope(ConfigurationScope.RESOURCE)
	private int preservedNewlines;
	@Scope(ConfigurationScope.RESOURCE)
	private String enforceQuoteStyle;

	@Scope(ConfigurationScope.RESOURCE)
	private boolean preserveAttributeLineBreaks;
	@Scope(ConfigurationScope.RESOURCE)
	private boolean preserveEmptyContent;
	@Scope(ConfigurationScope.RESOURCE)
	private int splitAttributesIndentSize;
	@Scope(ConfigurationScope.RESOURCE)
	private boolean closingBracketNewLine;
	@Scope(ConfigurationScope.RESOURCE)
	private int closingBracketIndentSize = DEFAULT_CLOSING_BRACKET_INDENT_SIZE;

	/**
	 * Options for formatting empty elements.
	 *
	 * <ul>
	 * <li>{@link #expand} : expand empty elements. With this option the following
	 * XML:
	 *
	 * <pre>
	 * {@code
	 * <example />
	 * }
	 * </pre>
	 *
	 * will be formatted to :
	 *
	 * <pre>
	 * {@code
	 * <example><example>
	 * }
	 * </pre>
	 *
	 * </li>
	 * <li>{@link #collapse} : collapse empty elements. With this option the
	 * following XML:
	 *
	 * <pre>
	 * {@code
	 * <example></example>
	 * }
	 * </pre>
	 *
	 * will be formatted to :
	 *
	 * <pre>
	 * {@code
	 * <example />
	 * }
	 * </pre>
	 *
	 * </li>
	 * <li>{@link #ignore} : keeps the original XML content for empty elements.</li>
	 * </ul>
	 *
	 */
	public static enum EmptyElements {
		expand, collapse, ignore;
	}

	@Scope(ConfigurationScope.RESOURCE)
	private String emptyElements;
	@Scope(ConfigurationScope.RESOURCE)
	private List<String> preserveSpace;
	@Scope(ConfigurationScope.RESOURCE)
	private List<String> blockElements;
	@Scope(ConfigurationScope.RESOURCE)
	private String mixedContent;

	@Scope(ConfigurationScope.RESOURCE)
	private boolean grammarAwareFormatting;

	@Scope(ConfigurationScope.RESOURCE)
	private String xsiSchemaLocationSplit;

	private List<XMLFormattingProfile> profiles;

	/**
	 * Create an XMLFormattingOptions instance with the option to initialize default
	 * values for all supported settings.
	 */
	public XMLFormattingOptions() {
		initializeDefaultSettings();
	}

	/**
	 * Necessary: Initialize default values in case client does not provide one
	 */
	private void initializeDefaultSettings() {
		this.setEnabled(true);
		super.setTabSize(DEFAULT_TAB_SIZE);
		super.setInsertSpaces(true);
		super.setTrimFinalNewlines(true);
		this.setSplitAttributes(SplitAttributes.preserve);
		this.setJoinCDATALines(false);
		this.setFormatComments(true);
		this.setJoinCommentLines(false);
		this.setJoinContentLines(false);
		this.setLegacy(false);
		this.setMaxLineWidth(100);
		this.setSpaceBeforeEmptyCloseTag(true);
		this.setPreserveEmptyContent(false);
		this.setPreservedNewlines(DEFAULT_PRESERVER_NEW_LINES);
		this.setEmptyElement(EmptyElements.ignore);
		this.setSplitAttributesIndentSize(DEFAULT_SPLIT_ATTRIBUTES_INDENT_SIZE);
		this.setXsiSchemaLocationSplit(DEFAULT_XSI_SCHEMA_LOCATION_SPLIT);
		this.setClosingBracketNewLine(DEFAULT_CLOSING_BRACKET_NEW_LINE);
		this.setClosingBracketIndentSize(DEFAULT_CLOSING_BRACKET_INDENT_SIZE);
		this.setPreserveAttributeLineBreaks(DEFAULT_PRESERVE_ATTR_LINE_BREAKS);
		this.setPreserveSpace(DEFAULT_PRESERVE_SPACE);
		this.setGrammarAwareFormatting(true);
	}

	public XMLFormattingOptions(int tabSize, boolean insertSpaces, boolean initializeDefaultSettings) {
		if (initializeDefaultSettings) {
			initializeDefaultSettings();
		}
		super.setTabSize(tabSize);
		super.setInsertSpaces(insertSpaces);
	}

	public XMLFormattingOptions(int tabSize, boolean insertSpaces) {
		this(tabSize, insertSpaces, true);
	}

	public XMLFormattingOptions(FormattingOptions options, boolean initializeDefaultSettings) {
		if (initializeDefaultSettings) {
			initializeDefaultSettings();
		}
		merge(options);
	}

	public XMLFormattingOptions(FormattingOptions options) {
		this(options, true);
	}

	public SplitAttributes getSplitAttributes() {
		return SplitAttributes.fromString(splitAttributes);
	}

	public void setSplitAttributes(SplitAttributes splitAttributes) {
		this.splitAttributes = splitAttributes.toString();
	}

	public boolean isJoinCDATALines() {
		return joinCDATALines;
	}

	public void setJoinCDATALines(final boolean joinCDATALines) {
		this.joinCDATALines = joinCDATALines;
	}

	public boolean isFormatComments() {
		return formatComments;
	}

	public void setFormatComments(final boolean formatComments) {
		this.formatComments = formatComments;
	}

	public boolean isJoinCommentLines() {
		return joinCommentLines;
	}

	public void setJoinCommentLines(final boolean joinCommentLines) {
		this.joinCommentLines = joinCommentLines;
	}

	public boolean isJoinContentLines() {
		return joinContentLines;
	}

	public void setJoinContentLines(final boolean joinContentLines) {
		this.joinContentLines = joinContentLines;
	}

	/**
	 * Returns true if the legacy formatter must be used and false otherwise.
	 * 
	 * @return true if the legacy formatter must be used and false otherwise.
	 */
	public boolean isLegacy() {
		return legacy;
	}

	/**
	 * Set true if the legacy formatter must be used and false otherwise.
	 * 
	 * @param legacy true if the legacy formatter must be used and false otherwise.
	 */
	public void setLegacy(final boolean legacy) {
		this.legacy = legacy;
	}

	/**
	 * Sets the value of max line width.
	 *
	 * @param maxLineWidth the new value for max line width.
	 */
	public void setMaxLineWidth(int maxLineWidth) {
		this.maxLineWidth = maxLineWidth;
	}

	/**
	 * Returns the value of max line width or zero if it was set to a negative value
	 *
	 * @return the value of max line width or zero if it was set to a negative value
	 */
	public int getMaxLineWidth() {
		return maxLineWidth < 0 ? 0 : maxLineWidth;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(final boolean enabled) {
		this.enabled = enabled;
	}

	public void setSpaceBeforeEmptyCloseTag(final boolean spaceBeforeEmptyCloseTag) {
		this.spaceBeforeEmptyCloseTag = spaceBeforeEmptyCloseTag;
	}

	public boolean isSpaceBeforeEmptyCloseTag() {
		return spaceBeforeEmptyCloseTag;
	}

	public void setPreserveEmptyContent(final boolean preserveEmptyContent) {
		this.preserveEmptyContent = preserveEmptyContent;
	}

	public boolean isPreserveEmptyContent() {
		return preserveEmptyContent;
	}

	public void setPreservedNewlines(final int preservedNewlines) {
		this.preservedNewlines = preservedNewlines;
	}

	public int getPreservedNewlines() {
		return preservedNewlines;
	}

	public void setEmptyElement(EmptyElements emptyElement) {
		this.emptyElements = emptyElement.name();
	}

	public EmptyElements getEmptyElements() {
		String value = emptyElements;
		if ((value != null)) {
			try {
				return EmptyElements.valueOf(value);
			} catch (Exception e) {
			}
		}
		return EmptyElements.ignore;
	}

	public void setEnforceQuoteStyle(EnforceQuoteStyle enforce) {
		this.enforceQuoteStyle = enforce.name();
	}

	public EnforceQuoteStyle getEnforceQuoteStyle() {
		String value = this.enforceQuoteStyle;
		EnforceQuoteStyle enforceStyle = null;

		try {
			enforceStyle = value == null ? null : EnforceQuoteStyle.valueOf(value);
		} catch (IllegalArgumentException e) {
			return DEFAULT_ENFORCE_QUOTE_STYLE;
		}

		return enforceStyle == null ? DEFAULT_ENFORCE_QUOTE_STYLE : enforceStyle;
	}

	/**
	 * Sets the value of preserveAttrLineBreaks
	 */
	public void setPreserveAttributeLineBreaks(final boolean preserveAttributeLineBreaks) {
		this.preserveAttributeLineBreaks = preserveAttributeLineBreaks;
	}

	/**
	 * Returns the value of preserveAttrLineBreaks.
	 *
	 * <p>
	 * Only effective when {@code splitAttributes} is a preserve mode
	 * ({@code preserve} or {@code preserve-aligned}). Force/auto modes control line
	 * breaks themselves and override this setting.
	 * </p>
	 *
	 * <p>
	 * Use case ({@code preserve} + {@code preserveAttributeLineBreaks=true}):
	 * </p>
	 *
	 * <pre>
	 * &lt;foo attr1="a"
	 *   attr2="b"&gt;  → line breaks preserved, indented with level+1
	 * </pre>
	 *
	 * <p>
	 * Use case ({@code preserve-aligned} +
	 * {@code preserveAttributeLineBreaks=true}):
	 * </p>
	 *
	 * <pre>
	 * &lt;foo attr1="a"
	 *      attr2="b"&gt;  → line breaks preserved, aligned with first attr
	 * </pre>
	 *
	 * @return the value of preserveAttrLineBreaks
	 */
	public boolean isPreserveAttributeLineBreaks() {
		if (!this.getSplitAttributes().isPreserve()) {
			// Non-preserve splitAttributes modes override preserveAttrLineBreaks.
			// Use case: splitAttributes=force → always wraps, ignores existing breaks.
			return false;
		}
		return preserveAttributeLineBreaks;
	}

	/**
	 * Sets the value of splitAttributesIndentSize
	 *
	 * @param splitAttributesIndentSize the new value for splitAttributesIndentSize
	 */
	public void setSplitAttributesIndentSize(int splitAttributesIndentSize) {
		this.splitAttributesIndentSize = splitAttributesIndentSize;
	}

	/**
	 * Returns the value of splitAttributesIndentSize or zero if it was set to a
	 * negative value
	 *
	 * @return the value of splitAttributesIndentSize or zero if it was set to a
	 *         negative value
	 */
	public int getSplitAttributesIndentSize() {
		int splitAttributesIndentSize = this.splitAttributesIndentSize;
		return splitAttributesIndentSize < 0 ? 0 : splitAttributesIndentSize;
	}

	/**
	 * Returns the value of closingBracketNewLine or false if it was set to null
	 * 
	 * A setting for enabling the XML formatter to move the closing bracket of a tag
	 * with at least 2 attributes to a new line.
	 *
	 * @return the value of closingBracketNewLine or false if it was set to null
	 */
	public boolean getClosingBracketNewLine() {
		return closingBracketNewLine;
	}

	/**
	 * Sets the value of closingBracketNewLine
	 *
	 * @param closingBracketNewLine the new value for closingBracketNewLine
	 */
	public void setClosingBracketNewLine(final boolean closingBracketNewLine) {
		this.closingBracketNewLine = closingBracketNewLine;
	}

	/**
	 * Returns the additional indentation levels of the closing bracket.
	 *
	 * @return the additional indentation levels, or zero if negative.
	 */
	public int getClosingBracketIndentSize() {
		return closingBracketIndentSize < 0 ? 0 : closingBracketIndentSize;
	}

	/**
	 * Returns true if the closing bracket indentation size was explicitly configured.
	 *
	 * @return true if the setting was configured.
	 */
	public boolean isClosingBracketIndentSizeSet() {
		return closingBracketIndentSize >= 0;
	}

	/**
	 * Sets the indentation level of the closing bracket.
	 *
	 * @param closingBracketIndentSize the additional indentation levels.
	 */
	public void setClosingBracketIndentSize(int closingBracketIndentSize) {
		this.closingBracketIndentSize = closingBracketIndentSize;
	}

	/**
	 * Sets the element name list which must preserve space.
	 *
	 * @param preserveSpace the element name list which must preserve space.
	 */
	public void setPreserveSpace(List<String> preserveSpace) {
		this.preserveSpace = preserveSpace;
	}

	/**
	 * Returns the element name list which must preserve space.
	 *
	 * @return the element name list which must preserve space.
	 */
	public List<String> getPreserveSpace() {
		return preserveSpace;
	}

	/**
	 * Returns the mixed content formatting mode.
	 *
	 * <p>
	 * Use case: {@code xml.format.mixedContent=preserve} keeps {@code 
	 * <p>
	 * text  <b>bold</b>  more
	 * </p>
	 * } unchanged.
	 * </p>
	 *
	 * @return the mixed content mode (defaults to {@code normalize}).
	 */
	public MixedContent getMixedContent() {
		String value = mixedContent;
		if (value != null) {
			try {
				return MixedContent.valueOf(value);
			} catch (Exception e) {
			}
		}
		return MixedContent.normalize;
	}

	/**
	 * Sets the mixed content formatting mode.
	 *
	 * @param mixedContent the mode to set.
	 */
	public void setMixedContent(MixedContent mixedContent) {
		this.mixedContent = mixedContent != null ? mixedContent.name() : null;
	}

	/**
	 * Returns the element name list treated as block in mixed content.
	 *
	 * <p>
	 * Use case: with {@code blockElements=["div","set"]}, {@code 
	 * <p>
	 * text <div>block</div>
	 * </p>
	 * } puts {@code <div>} on its own line, while {@code <b>} stays inline.
	 * </p>
	 *
	 * <p>
	 * When {@code null} or empty, no elements are block — all elements are inline
	 * (backward-compatible default).
	 * </p>
	 *
	 * @return the block element name list, or {@code null} if no elements are
	 *         block.
	 */
	public List<String> getBlockElements() {
		return blockElements;
	}

	/**
	 * Sets the element name list treated as block in mixed content.
	 *
	 * @param blockElements the element name list, or {@code null} to treat all
	 *                      elements as inline (default).
	 */
	public void setBlockElements(List<String> blockElements) {
		this.blockElements = blockElements;
	}

	/**
	 * Returns {@code true} if the given element name is a block element in mixed
	 * content.
	 *
	 * <p>
	 * When {@link #getBlockElements()} is {@code null} or empty, no elements are
	 * block — all are inline (backward-compatible behavior). {@code null} and
	 * {@code []} are equivalent — both mean "not configured".
	 * </p>
	 *
	 * <p>
	 * Only effective in {@code reflow} mode. In {@code normalize} mode, the
	 * block/inline distinction is not used.
	 * </p>
	 *
	 * <p>
	 * Use cases (with {@code mixedContent=reflow}):
	 * </p>
	 * <ul>
	 * <li>{@code blockElements=null} or {@code []}: no block elements → {@code 
	 * <p>
	 * text <b>bold</b> <div>x</div>
	 * </p>
	 * } stays on one line.</li>
	 * <li>{@code blockElements=["div"]}: only {@code <div>} is block →
	 * {@code <div>} gets its own line, {@code <b>} stays inline.</li>
	 * </ul>
	 *
	 * @param tagName the element tag name to check.
	 * @return {@code true} if the element is block.
	 */
	public boolean isBlockElement(String tagName) {
		if (blockElements == null || blockElements.isEmpty() || tagName == null || tagName.isEmpty()) {
			return false;
		}
		for (String name : blockElements) {
			if (tagName.equals(name)) {
				return true;
			}
		}
		return false;
	}

	public boolean isGrammarAwareFormatting() {
		return grammarAwareFormatting;
	}

	public void setGrammarAwareFormatting(boolean grammarAwareFormatting) {
		this.grammarAwareFormatting = grammarAwareFormatting;
	}

	/**
	 * Returns the formatting profiles for per-document settings overrides.
	 *
	 * <p>
	 * Use case: a workspace with DocBook and Maven POM files can define profiles
	 * with different format settings for each document type. The first matching
	 * profile wins.
	 * </p>
	 *
	 * @return the profiles, or {@code null} if none are configured.
	 * @see XMLFormattingProfile
	 */
	public List<XMLFormattingProfile> getProfiles() {
		return profiles;
	}

	/**
	 * Sets the formatting profiles.
	 *
	 * @param profiles the profiles.
	 */
	public void setProfiles(List<XMLFormattingProfile> profiles) {
		this.profiles = profiles;
	}

	public String getXsiSchemaLocationSplit() {
		return xsiSchemaLocationSplit;
	}

	public void setXsiSchemaLocationSplit(String xsiSchemaLocationSplit) {
		this.xsiSchemaLocationSplit = xsiSchemaLocationSplit;
	}

	public XMLFormattingOptions merge(XMLFormattingOptions formattingOptions) {
		setTabSize(formattingOptions.getTabSize());
		setInsertFinalNewline(formattingOptions.isInsertFinalNewline());
		setInsertSpaces(formattingOptions.isInsertSpaces());
		setTrimFinalNewlines(formattingOptions.isTrimFinalNewlines());
		setTrimTrailingWhitespace(formattingOptions.isTrimTrailingWhitespace());
		setLegacy(formattingOptions.isLegacy());
		setMaxLineWidth(formattingOptions.getMaxLineWidth());
		this.splitAttributes = formattingOptions.splitAttributes;
		setJoinCDATALines(formattingOptions.isJoinCDATALines());
		setFormatComments(formattingOptions.isFormatComments());
		setJoinCommentLines(formattingOptions.isJoinCommentLines());
		setEnabled(formattingOptions.isEnabled());
		setSpaceBeforeEmptyCloseTag(formattingOptions.isSpaceBeforeEmptyCloseTag());
		setJoinContentLines(formattingOptions.isJoinContentLines());
		setPreservedNewlines(formattingOptions.getPreservedNewlines());
		this.enforceQuoteStyle = formattingOptions.enforceQuoteStyle;
		setPreserveAttributeLineBreaks(formattingOptions.preserveAttributeLineBreaks);
		setPreserveEmptyContent(formattingOptions.isPreserveEmptyContent());
		setSplitAttributesIndentSize(formattingOptions.getSplitAttributesIndentSize());
		setClosingBracketNewLine(formattingOptions.getClosingBracketNewLine());
		this.closingBracketIndentSize = formattingOptions.closingBracketIndentSize;
		this.emptyElements = formattingOptions.emptyElements;
		setXsiSchemaLocationSplit(formattingOptions.getXsiSchemaLocationSplit());
		// New formatter settings
		setPreserveSpace(formattingOptions.getPreserveSpace());
		this.mixedContent = formattingOptions.mixedContent;
		setBlockElements(formattingOptions.getBlockElements());
		setGrammarAwareFormatting(formattingOptions.isGrammarAwareFormatting());
		setMaxLineWidth(formattingOptions.getMaxLineWidth());
		setProfiles(formattingOptions.getProfiles());
		return this;
	}

	public XMLFormattingOptions merge(FormattingOptions formattingOptions) {
		setTabSize(formattingOptions.getTabSize());
		setInsertFinalNewline(formattingOptions.isInsertFinalNewline());
		setInsertSpaces(formattingOptions.isInsertSpaces());
		setTrimFinalNewlines(formattingOptions.isTrimFinalNewlines());
		setTrimTrailingWhitespace(formattingOptions.isTrimTrailingWhitespace());
		return this;
	}

	public FormatElementCategory getFormatElementCategory(DOMElement element) {
		if (preserveSpace != null) {
			for (String elementName : preserveSpace) {
				if (elementName.equals(element.getTagName())) {
					return FormatElementCategory.PreserveSpace;
				}
			}
		}
		return null;
	}
}
