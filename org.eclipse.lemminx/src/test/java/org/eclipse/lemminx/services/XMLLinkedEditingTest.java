/*******************************************************************************
* Copyright (c) 2021 Red Hat Inc. and others.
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

import static org.eclipse.lemminx.XMLAssert.le;
import static org.eclipse.lemminx.XMLAssert.r;
import static org.eclipse.lemminx.XMLAssert.testLinkedEditingFor;
import static org.eclipse.lemminx.XMLAssert.testLinkedEditingTypeChar;

import org.eclipse.lemminx.commons.BadLocationException;
import org.junit.jupiter.api.Test;

/**
 * Test for XML linked editing.
 * 
 * @author Angelo ZERR
 *
 */
public class XMLLinkedEditingTest {

	@Test
	public void linkedEditingWithEmptyTag() throws BadLocationException {
		testLinkedEditingFor("<|></>", le(r(0, 1, 0, 1), r(0, 4, 0, 4)));
		testLinkedEditingFor("<|>abcd</>", le(r(0, 1, 0, 1), r(0, 8, 0, 8)));
	}

	@Test
	public void linkedEditingWithOrpheanEndTag() throws BadLocationException {
		testLinkedEditingFor("<div></|", null);
		testLinkedEditingFor("<di|v></", null);
		testLinkedEditingFor("<|></", null);
	}

	@Test
	public void linkedEditingWithSelfClosingTag() throws BadLocationException {
		testLinkedEditingFor("<foo|/>", null);
		testLinkedEditingFor("<foo|/></foo>", null);
	}

	@Test
	public void linkedEditingWordPatternExcludesSlash() throws BadLocationException {
		// Cursor right after the start tag name, before '>'. Typing '/' here turns
		// the element into a self-closed tag: <foo/></foo>.
		// The word pattern must exclude '/' otherwise the editor mirrors the typed
		// '/' into the end tag name range too, producing <foo/></foo/> instead of
		// <foo/></foo>.
		testLinkedEditingFor("<foo|></foo>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));
	}

	/**
	 * These tests emulate what an LSP client does with the ranges/word pattern
	 * returned by the server: mirror the typed character into every linked
	 * range when it matches the word pattern, otherwise apply it only at the
	 * cursor. They protect against regressions that only show up once a client
	 * actually types, which {@link #linkedEditing()} (ranges-only assertions)
	 * cannot catch.
	 */
	@Test
	public void linkedEditingTypeChar() throws BadLocationException {
		// Typing '/' right after the tag name must self-close the start tag only,
		// not mirror into the end tag name (regression test for the bug where
		// <foo|></foo> + '/' produced <foo/></foo/> instead of <foo/></foo>).
		testLinkedEditingTypeChar("<foo|></foo>", '/', "<foo/></foo>");

		// A regular name character still mirrors into both tag names.
		testLinkedEditingTypeChar("<fo|o></foo>", 'x', "<foxo></foxo>");

		// '.' must keep mirroring (needed to rename <foo.bar></foo.bar>).
		testLinkedEditingTypeChar("<fo|o></foo>", '.', "<fo.o></fo.o>");

		// A space ends the tag name, so it must not mirror either.
		testLinkedEditingTypeChar("<foo|></foo>", ' ', "<foo ></foo>");
	}

	@Test
	public void linkedEditingTypeCharEdgeCases() throws BadLocationException {
		// Mirroring also works starting from the end tag side (symmetric to
		// linkedEditingTypeChar()'s start-tag-side case).
		testLinkedEditingTypeChar("<foo></fo|o>", 'x', "<foxo></foxo>");

		// Typing '/' right after the end tag name must not mirror back into the
		// (already valid) start tag either.
		testLinkedEditingTypeChar("<foo></foo|>", '/', "<foo></foo/>");

		// Same slash regression, but with attributes after the start tag name:
		// typing '/' must only affect the start tag, not the end tag name.
		testLinkedEditingTypeChar("<foo| id='x'></foo>", '/', "<foo/ id='x'></foo>");

		// '>' is excluded from the word pattern too, so it must not mirror.
		testLinkedEditingTypeChar("<foo|></foo>", '>', "<foo>></foo>");

		// Self-closing tags have no linked editing ranges at all (null), so typing
		// just inserts normally at the cursor with no mirroring attempted.
		testLinkedEditingTypeChar("<foo|/>", 'x', "<foox/>");
	}

	@Test
	public void linkedEditing() throws BadLocationException {
		testLinkedEditingFor("|<div></div>", null);
		testLinkedEditingFor("<|div></div>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));
		testLinkedEditingFor("<d|iv></div>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));
		testLinkedEditingFor("<di|v></div>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));
		testLinkedEditingFor("<div|></div>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));

		testLinkedEditingFor("<div>|</div>", null);
		testLinkedEditingFor("<div><|/div>", null);

		testLinkedEditingFor("<div></|div>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));
		testLinkedEditingFor("<div></d|iv>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));
		testLinkedEditingFor("<div></di|v>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));
		testLinkedEditingFor("<div></div|>", le(r(0, 1, 0, 4), r(0, 7, 0, 10)));

		testLinkedEditingFor("<div></div>|", null);
		testLinkedEditingFor("<div><div|</div>", le(r(0, 6, 0, 9), r(0, 11, 0, 14)));
		testLinkedEditingFor("<div><div><div|</div></div>", le(r(0, 11, 0, 14), r(0, 16, 0, 19)));

		testLinkedEditingFor("<div| ></div>", le(r(0, 1, 0, 4), r(0, 8, 0, 11)));
		testLinkedEditingFor("<div| id='foo'></div>", le(r(0, 1, 0, 4), r(0, 16, 0, 19)));
	}
}
