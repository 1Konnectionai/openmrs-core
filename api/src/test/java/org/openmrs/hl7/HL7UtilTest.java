/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.hl7;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.uhn.hl7v2.HL7Exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests methods on the {@link HL7Util} class
 */
public class HL7UtilTest {

	private TimeZone originalTimeZone;

	@BeforeEach
	public void setUp() {
		originalTimeZone = TimeZone.getDefault();
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
	}

	@AfterEach
	public void tearDown() {
		TimeZone.setDefault(originalTimeZone);
	}

	// -----------------------------------------------------------------------
	// parseHL7Timestamp — precision levels
	// -----------------------------------------------------------------------

	@Test
	public void parseHL7Timestamp_shouldHandleYearOnly() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("1978");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(1978, cal.get(Calendar.YEAR));
		assertEquals(Calendar.JANUARY, cal.get(Calendar.MONTH));
		assertEquals(1, cal.get(Calendar.DAY_OF_MONTH));
		assertEquals(0, cal.get(Calendar.HOUR_OF_DAY));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleYearAndMonth() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("197804");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(1978, cal.get(Calendar.YEAR));
		assertEquals(Calendar.APRIL, cal.get(Calendar.MONTH));
		assertEquals(1, cal.get(Calendar.DAY_OF_MONTH));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleYearMonthDay() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(1978, cal.get(Calendar.YEAR));
		assertEquals(Calendar.APRIL, cal.get(Calendar.MONTH));
		assertEquals(11, cal.get(Calendar.DAY_OF_MONTH));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleDateAndHour() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("1978041106");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(6, cal.get(Calendar.HOUR_OF_DAY));
		assertEquals(0, cal.get(Calendar.MINUTE));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleDateHourMinute() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("197804110615");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(6, cal.get(Calendar.HOUR_OF_DAY));
		assertEquals(15, cal.get(Calendar.MINUTE));
		assertEquals(0, cal.get(Calendar.SECOND));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleDateHourMinuteSecond() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(6, cal.get(Calendar.HOUR_OF_DAY));
		assertEquals(15, cal.get(Calendar.MINUTE));
		assertEquals(38, cal.get(Calendar.SECOND));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleSubsecondPrecision() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538.123");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(38, cal.get(Calendar.SECOND));
		assertEquals(123, cal.get(Calendar.MILLISECOND));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleTenthsOnly() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538.1");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(100, cal.get(Calendar.MILLISECOND));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleHundredthsOnly() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538.12");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(120, cal.get(Calendar.MILLISECOND));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleFourDigitSubseconds() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538.1234");
		assertNotNull(d);
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(123, cal.get(Calendar.MILLISECOND));
	}

	// -----------------------------------------------------------------------
	// parseHL7Timestamp — timezone handling
	// -----------------------------------------------------------------------

	@Test
	public void parseHL7Timestamp_shouldHandleNegativeTimezoneOffset() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("197804110615-0200");
		assertEquals(261130500000L, d.getTime());
	}

	@Test
	public void parseHL7Timestamp_shouldHandlePositiveTimezoneOffset() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("197804110615+0530");
		assertNotNull(d);
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+0530"));
		cal.setTime(d);
		assertEquals(6, cal.get(Calendar.HOUR_OF_DAY));
		assertEquals(15, cal.get(Calendar.MINUTE));
	}

	@Test
	@SuppressWarnings("deprecation")
	public void parseHL7Timestamp_shouldNotFlubDstWith20091225123000() throws HL7Exception {
		TimeZone.setDefault(TimeZone.getTimeZone("EST"));
		Date d = HL7Util.parseHL7Date("20091225003000");
		assertEquals(25, d.getDate());
	}

	// -----------------------------------------------------------------------
	// parseHL7Timestamp — invalid inputs
	// -----------------------------------------------------------------------

	@Test
	public void parseHL7Timestamp_shouldFailOnNull() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Timestamp(null));
	}

	@Test
	public void parseHL7Timestamp_shouldFailOnTooShortInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Timestamp("78"));
	}

	@Test
	public void parseHL7Timestamp_shouldFailOnEmptyString() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Timestamp(""));
	}

	@Test
	public void parseHL7Timestamp_shouldFailOnThreeCharInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Timestamp("197"));
	}

	@Test
	public void parseHL7Timestamp_shouldDefaultMonthForFiveCharInput() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19784");
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(1978, cal.get(Calendar.YEAR));
		assertEquals(Calendar.JANUARY, cal.get(Calendar.MONTH));
	}

	// -----------------------------------------------------------------------
	// parseHL7Time
	// -----------------------------------------------------------------------

	@Test
	@SuppressWarnings("deprecation")
	public void parseHL7Time_shouldHandleHourMinute() throws HL7Exception {
		Date d = HL7Util.parseHL7Time("0615");
		assertEquals(6, d.getHours());
		assertEquals(15, d.getMinutes());
	}

	@Test
	@SuppressWarnings("deprecation")
	public void parseHL7Time_shouldHandleHourMinuteSecond() throws HL7Exception {
		Date d = HL7Util.parseHL7Time("061538");
		assertEquals(6, d.getHours());
		assertEquals(15, d.getMinutes());
		assertEquals(38, d.getSeconds());
	}

	@Test
	public void parseHL7Time_shouldHandleSubsecondPrecision() throws HL7Exception {
		Date d = HL7Util.parseHL7Time("061538.123");
		assertNotNull(d);
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		cal.setTime(d);
		assertEquals(123, cal.get(Calendar.MILLISECOND));
	}

	@Test
	public void parseHL7Time_shouldHandleTimezoneOffset() throws HL7Exception {
		Date d = HL7Util.parseHL7Time("061538-0300");
		assertNotNull(d);
		Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("GMT-0300"));
		cal.setTime(d);
		assertEquals(6, cal.get(Calendar.HOUR_OF_DAY));
		assertEquals(15, cal.get(Calendar.MINUTE));
		assertEquals(38, cal.get(Calendar.SECOND));
	}

	@Test
	public void parseHL7Time_shouldFailOnTooShortInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Time("0"));
	}

	@Test
	public void parseHL7Time_shouldFailOnTooLongInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Time("01234567890123456"));
	}

	@Test
	@SuppressWarnings("deprecation")
	public void parseHL7Time_shouldHandleHourOnly() throws HL7Exception {
		Date d = HL7Util.parseHL7Time("06");
		assertEquals(6, d.getHours());
		assertEquals(0, d.getMinutes());
	}

	// -----------------------------------------------------------------------
	// getTimeZoneOffset
	// -----------------------------------------------------------------------

	@Test
	public void getTimeZoneOffset_shouldReturnTimezoneStringIfExistsInGivenString() {
		assertEquals("+1100", HL7Util.getTimeZoneOffset("348934934934+1100", new Date()));
	}

	@Test
	public void getTimeZoneOffset_shouldReturnTimezoneForGivenDateAndNotTheCurrentDate() throws ParseException {
		TimeZone.setDefault(TimeZone.getTimeZone("GMT-05:00"));
		assertEquals("-0500", HL7Util.getTimeZoneOffset("197804110615", new SimpleDateFormat("yyyyMMdd").parse("20091225")));
	}

	@Test
	public void getTimeZoneOffset_shouldReturnNegativeOffset() {
		assertEquals("-0200", HL7Util.getTimeZoneOffset("197804110615-0200", new Date()));
	}

	@Test
	public void getTimeZoneOffset_shouldReturnServerDefaultWhenNoOffsetPresent() {
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		String offset = HL7Util.getTimeZoneOffset("19780411", new Date());
		assertEquals("+0000", offset);
	}
}
