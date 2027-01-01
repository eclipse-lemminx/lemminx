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

/**
 * AST node representing an XPath kind test: {@code node()}, {@code element(...)},
 * {@code attribute(...)}, {@code document-node(...)}, {@code text()},
 * {@code comment()}, {@code namespace-node()},
 * {@code processing-instruction(...)}, {@code schema-element(...)},
 * {@code schema-attribute(...)}, or {@code item()}.
 *
 * <p>Produced by {@link org.eclipse.lemminx.xpath.parser.XPathParser}.</p>
 */
public class XPathKindTest extends XPathNode {

	/**
	 * Discriminator for the specific kind-test variant.
	 */
	public enum KindTestKind {
		AnyKind,
		Text,
		Comment,
		NamespaceNode,
		Item,
		Element,
		Attribute,
		DocumentNode,
		SchemaElement,
		SchemaAttribute,
		PI
	}

	private final KindTestKind kind;
	private int openParenOffset = -1;
	private int closeParenOffset = -1;
	private boolean wildcardName;

	/** EQName offsets for the element/attribute/schema name: prefixStart, prefixEnd, localStart, localEnd. */
	private int namePrefixStart = -1, namePrefixEnd = -1, nameLocalStart = -1, nameLocalEnd = -1;

	/** EQName offsets for the type name in element/attribute tests. */
	private int typePrefixStart = -1, typePrefixEnd = -1, typeLocalStart = -1, typeLocalEnd = -1;

	private boolean typeNillable;

	/** PI target offsets. */
	private int piTargetStart = -1, piTargetEnd = -1;
	private boolean piTargetString;

	public XPathKindTest(int start, int end, KindTestKind kind) {
		super(start, end);
		this.kind = kind;
	}

	public KindTestKind getKind() {
		return kind;
	}

	public void setOpenParenOffset(int offset) {
		this.openParenOffset = offset;
	}

	public int getOpenParenOffset() {
		return openParenOffset;
	}

	public void setCloseParenOffset(int offset) {
		this.closeParenOffset = offset;
	}

	public int getCloseParenOffset() {
		return closeParenOffset;
	}

	public void setWildcardName(boolean wildcard) {
		this.wildcardName = wildcard;
	}

	public boolean isWildcardName() {
		return wildcardName;
	}

	/** Sets the EQName offsets for the element/attribute/schema name. */
	public void setNameOffsets(int prefixStart, int prefixEnd, int localStart, int localEnd) {
		this.namePrefixStart = prefixStart;
		this.namePrefixEnd = prefixEnd;
		this.nameLocalStart = localStart;
		this.nameLocalEnd = localEnd;
	}

	public int getNamePrefixStart() { return namePrefixStart; }
	public int getNamePrefixEnd()   { return namePrefixEnd; }
	public int getNameLocalStart()  { return nameLocalStart; }
	public int getNameLocalEnd()    { return nameLocalEnd; }

	/** Sets the EQName offsets for the type annotation. */
	public void setTypeOffsets(int prefixStart, int prefixEnd, int localStart, int localEnd) {
		this.typePrefixStart = prefixStart;
		this.typePrefixEnd = prefixEnd;
		this.typeLocalStart = localStart;
		this.typeLocalEnd = localEnd;
	}

	public int getTypePrefixStart() { return typePrefixStart; }
	public int getTypePrefixEnd()   { return typePrefixEnd; }
	public int getTypeLocalStart()  { return typeLocalStart; }
	public int getTypeLocalEnd()    { return typeLocalEnd; }

	public void setTypeNillable(boolean nillable) {
		this.typeNillable = nillable;
	}

	public boolean isTypeNillable() {
		return typeNillable;
	}

	/** Sets the processing-instruction target span. */
	public void setPITarget(int start, int end, boolean isString) {
		this.piTargetStart = start;
		this.piTargetEnd = end;
		this.piTargetString = isString;
	}

	public int getPITargetStart() { return piTargetStart; }
	public int getPITargetEnd()   { return piTargetEnd; }
	public boolean isPITargetString() { return piTargetString; }

	// -------------------------------------------------------------------------
	// Convenience accessors used by tests and language features
	// -------------------------------------------------------------------------

	/** Returns true if this kind test has a name or wildcard name argument. */
	public boolean hasName() {
		return wildcardName || nameLocalStart != -1;
	}

	/**
	 * Returns the name argument as a string (e.g. {@code "foo"}, {@code "a:foo"},
	 * or {@code "*"} for a wildcard), or {@code null} if no name is present.
	 */
	public String getName() {
		if (wildcardName) {
			return "*";
		}
		if (nameLocalStart == -1) {
			return null;
		}
		XPathExpression doc = getOwnerDocument();
		if (doc == null) {
			return null;
		}
		if (namePrefixStart != -1) {
			return doc.getText(namePrefixStart, namePrefixEnd) + ":" + doc.getText(nameLocalStart, nameLocalEnd);
		}
		return doc.getText(nameLocalStart, nameLocalEnd);
	}

	/** Returns true if this kind test has a type annotation argument. */
	public boolean hasType() {
		return typeLocalStart != -1;
	}

	/**
	 * Returns the type annotation argument as a string (e.g. {@code "xs:string"}),
	 * or {@code null} if no type is present.
	 */
	public String getTypeName() {
		if (typeLocalStart == -1) {
			return null;
		}
		XPathExpression doc = getOwnerDocument();
		if (doc == null) {
			return null;
		}
		if (typePrefixStart != -1) {
			return doc.getText(typePrefixStart, typePrefixEnd) + ":" + doc.getText(typeLocalStart, typeLocalEnd);
		}
		return doc.getText(typeLocalStart, typeLocalEnd);
	}

	/** Returns true if this processing-instruction test has a target argument. */
	public boolean hasPITarget() {
		return piTargetStart != -1;
	}

	/**
	 * Returns the processing-instruction target as a string,
	 * or {@code null} if no target is present.
	 */
	public String getPITarget() {
		if (piTargetStart == -1) {
			return null;
		}
		XPathExpression doc = getOwnerDocument();
		if (doc == null) {
			return null;
		}
		return doc.getText(piTargetStart, piTargetEnd);
	}

	@Override
	public XPathNodeType getNodeType() {
		return XPathNodeType.KindTest;
	}
}
