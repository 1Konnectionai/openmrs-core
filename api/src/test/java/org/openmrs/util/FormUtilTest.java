/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.util;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.GregorianCalendar;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests behavior of {@link FormUtil} methods.
 */
public class FormUtilTest {

	// --- getXmlToken tests ---

	@Test
	public void getXmlToken_shouldReturnBlankTokenForNullInput() {
		assertEquals("_blank", FormUtil.getXmlToken(null));
	}

	@Test
	public void getXmlToken_shouldReturnBlankTokenForEmptyString() {
		assertEquals("_blank", FormUtil.getXmlToken(""));
	}

	@Test
	public void getXmlToken_shouldConvertToLowercaseAndReplaceSpacesWithUnderscores() {
		String result = FormUtil.getXmlToken("Hello World");
		assertEquals("hello_world", result);
	}

	@Test
	public void getXmlToken_shouldPrependUnderscoreIfStartsWithDigit() {
		String result = FormUtil.getXmlToken("123abc");
		assertTrue(result.startsWith("_"));
	}

	@Test
	public void getXmlToken_shouldPrependUnderscoreIfStartsWithXml() {
		String result = FormUtil.getXmlToken("xmlData");
		assertEquals("_xmldata", result);
	}

	@Test
	public void getXmlToken_shouldReplaceSpecialCharactersWithNamedTokens() {
		String result = FormUtil.getXmlToken("test!");
		assertTrue(result.contains("bang"));
	}

	@Test
	public void getXmlToken_shouldRemoveConsecutiveUnderscores() {
		String result = FormUtil.getXmlToken("a   b");
		assertNotEquals(-1, result.indexOf("a_b"));
	}

	@Test
	public void getXmlToken_shouldHandleLeadingAndTrailingWhitespace() {
		String result = FormUtil.getXmlToken("  hello  ");
		assertEquals("hello", result);
	}

	// --- getNewTag tests ---

	@Test
	public void getNewTag_shouldReturnTokenIfNotAlreadyInList() {
		ArrayList<String> tagList = new ArrayList<>();
		String tag = FormUtil.getNewTag("Weight", tagList);
		assertEquals("weight", tag);
		assertTrue(tagList.contains("weight"));
	}

	@Test
	public void getNewTag_shouldAppendIncrementingNumberIfDuplicate() {
		ArrayList<String> tagList = new ArrayList<>();
		tagList.add("weight");
		String tag = FormUtil.getNewTag("Weight", tagList);
		assertEquals("weight_1", tag);
		assertTrue(tagList.contains("weight_1"));
	}

	@Test
	public void getNewTag_shouldIncrementUntilUnique() {
		ArrayList<String> tagList = new ArrayList<>();
		tagList.add("weight");
		tagList.add("weight_1");
		tagList.add("weight_2");
		String tag = FormUtil.getNewTag("Weight", tagList);
		assertEquals("weight_3", tag);
	}

	// --- dateToString tests ---

	@Test
	public void dateToString_shouldFormatGivenDateNotCurrentDate() {
		// Use a fixed date in the past — if the bug returned the current time
		// instead of the supplied date, this assertion would fail.
		Date fixedDate = new GregorianCalendar(2000, 0, 1, 12, 30, 45).getTime();
		String result = FormUtil.dateToString(fixedDate);
		assertTrue(result.startsWith("2000-01-01T12:30:45"),
		    "Expected formatted string to start with the fixed date, got: " + result);
	}

	@Test
	public void dateToString_shouldContainColonInTimezoneOffset() {
		Date now = new Date();
		String result = FormUtil.dateToString(now);
		// The colon in the timezone offset should be at position 22
		assertEquals(':', result.charAt(22));
	}

	@Test
	public void dateToString_shouldUseCurrentDateWhenNoArgProvided() {
		String before = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
		String result = FormUtil.dateToString();
		assertTrue(result.startsWith(before), "No-arg dateToString should use today's date");
	}
}
