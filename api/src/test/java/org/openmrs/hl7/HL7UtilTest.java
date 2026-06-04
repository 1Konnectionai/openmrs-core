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
		// Use a fixed non-DST timezone so tests are deterministic everywhere
		TimeZone.setDefault(TimeZone.getTimeZone("GMT-05:00"));
	}

	@AfterEach
	public void tearDown() {
		TimeZone.setDefault(originalTimeZone);
	}

	// ---- parseHL7Timestamp: null / boundary rejection ----

	@Test
	public void parseHL7Timestamp_shouldFailOnNull() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Timestamp(null));
	}

	@Test
	public void parseHL7Timestamp_shouldFailOnTooShortInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Timestamp("78"));
	}

	@Test
	public void parseHL7Timestamp_shouldFailOnThreeCharInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Timestamp("197"));
	}

	@Test
	public void parseHL7Timestamp_shouldFailOnTooLongInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Timestamp("1234567890123456789012345"));
	}

	// ---- parseHL7Timestamp: year-only (was crashing with StringIndexOutOfBoundsException) ----

	@Test
	@SuppressWarnings("deprecation")
	public void parseHL7Timestamp_shouldHandleYearOnly() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("1978");
		assertNotNull(d);
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(1978, cal.get(Calendar.YEAR));
		assertEquals(Calendar.JANUARY, cal.get(Calendar.MONTH));
		assertEquals(1, cal.get(Calendar.DAY_OF_MONTH));
	}

	// ---- parseHL7Timestamp: year + month ----

	@Test
	public void parseHL7Timestamp_shouldHandleYearAndMonth() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("197804");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(1978, cal.get(Calendar.YEAR));
		assertEquals(Calendar.APRIL, cal.get(Calendar.MONTH));
		assertEquals(1, cal.get(Calendar.DAY_OF_MONTH));
	}

	// ---- parseHL7Timestamp: full date ----

	@Test
	public void parseHL7Timestamp_shouldHandleFullDate() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(1978, cal.get(Calendar.YEAR));
		assertEquals(Calendar.APRIL, cal.get(Calendar.MONTH));
		assertEquals(11, cal.get(Calendar.DAY_OF_MONTH));
	}

	// ---- parseHL7Timestamp: date + time components ----

	@Test
	public void parseHL7Timestamp_shouldHandleDateAndHour() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("1978041106");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(6, cal.get(Calendar.HOUR_OF_DAY));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleDateAndHourMinute() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("197804110615");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(6, cal.get(Calendar.HOUR_OF_DAY));
		assertEquals(15, cal.get(Calendar.MINUTE));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleDateAndHourMinuteSecond() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(6, cal.get(Calendar.HOUR_OF_DAY));
		assertEquals(15, cal.get(Calendar.MINUTE));
		assertEquals(38, cal.get(Calendar.SECOND));
	}

	// ---- parseHL7Timestamp: fractional seconds ----

	@Test
	public void parseHL7Timestamp_shouldHandleFractionalTenths() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538.1");
		assertNotNull(d);
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(100, cal.get(Calendar.MILLISECOND));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleFractionalHundredths() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538.12");
		assertNotNull(d);
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(120, cal.get(Calendar.MILLISECOND));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleFractionalMilliseconds() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("19780411061538.123");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(123, cal.get(Calendar.MILLISECOND));
	}

	@Test
	public void parseHL7Timestamp_shouldHandleExtraFractionalDigit() throws HL7Exception {
		// Fourth fractional digit is silently ignored per HL7 spec
		Date d = HL7Util.parseHL7Timestamp("19780411061538.1234");
		assertNotNull(d);
	}

	// ---- parseHL7Timestamp: timezone handling ----

	@Test
	public void parseHL7Timestamp_shouldHandleExplicitTimezone() throws HL7Exception {
		Date d = HL7Util.parseHL7Date("197804110615-0200");
		assertEquals(new Long("261130500000"), (Long) d.getTime());
	}

	@Test
	public void parseHL7Timestamp_shouldHandlePositiveTimezone() throws HL7Exception {
		Date d = HL7Util.parseHL7Timestamp("197804110615+0530");
		assertNotNull(d);
	}

	@Test
	@SuppressWarnings("deprecation")
	public void parseHL7Timestamp_shouldNotFlubDstWith20091225123000() throws HL7Exception {
		TimeZone.setDefault(TimeZone.getTimeZone("EST"));
		Date d = HL7Util.parseHL7Date("20091225003000");
		assertEquals(25, d.getDate());
	}

	// ---- getTimeZoneOffset ----

	@Test
	public void getTimeZoneOffset_shouldReturnTimezoneStringIfExistsInGivenString() {
		assertEquals("+1100", HL7Util.getTimeZoneOffset("348934934934+1100", new Date()));
	}

	@Test
	public void getTimeZoneOffset_shouldReturnNegativeTimezoneFromString() {
		assertEquals("-0300", HL7Util.getTimeZoneOffset("197804110615-0300", new Date()));
	}

	@Test
	public void getTimeZoneOffset_shouldReturnTimezoneForGivenDateAndNotTheCurrentDate() throws ParseException {
		TimeZone.setDefault(TimeZone.getTimeZone("GMT-05:00"));
		assertEquals("-0500", HL7Util.getTimeZoneOffset("197804110615", new SimpleDateFormat("yyyyMMdd").parse("20091225")));
	}

	@Test
	public void getTimeZoneOffset_shouldDeriveFromGivenDateWhenNoTimezoneInString() throws ParseException {
		TimeZone.setDefault(TimeZone.getTimeZone("GMT+03:00"));
		Date givenDate = new SimpleDateFormat("yyyyMMdd").parse("20200101");
		assertEquals("+0300", HL7Util.getTimeZoneOffset("20200101120000", givenDate));
	}

	// ---- parseHL7Time ----

	@Test
	@SuppressWarnings("deprecation")
	public void parseHL7Time_shouldHandleHourMinute() throws HL7Exception {
		TimeZone.setDefault(TimeZone.getTimeZone("EAT"));
		Date d = HL7Util.parseHL7Time("0615");
		assertEquals(6, d.getHours());
		assertEquals(15, d.getMinutes());
	}

	@Test
	public void parseHL7Time_shouldHandleHourMinuteSecond() throws HL7Exception {
		TimeZone.setDefault(TimeZone.getTimeZone("EAT"));
		Date d = HL7Util.parseHL7Time("061538");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(38, cal.get(Calendar.SECOND));
	}

	@Test
	public void parseHL7Time_shouldHandleFractionalSeconds() throws HL7Exception {
		Date d = HL7Util.parseHL7Time("061538.123");
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		assertEquals(123, cal.get(Calendar.MILLISECOND));
	}

	@Test
	public void parseHL7Time_shouldHandleTimezone() throws HL7Exception {
		Date d = HL7Util.parseHL7Time("061538-0300");
		assertNotNull(d);
	}

	@Test
	public void parseHL7Time_shouldFailOnTooShortInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Time("0"));
	}

	@Test
	public void parseHL7Time_shouldFailOnTooLongInput() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Time("12345678901234567"));
	}

	@Test
	public void parseHL7Time_shouldFailOnInvalidDecimalPosition() {
		assertThrows(HL7Exception.class, () -> HL7Util.parseHL7Time("061538X123"));
	}

	// ---- parseHL7Date (convenience method delegates to parseHL7Timestamp) ----

	@Test
	public void parseHL7Date_shouldDelegateToTimestampParser() throws HL7Exception {
		Date dateResult = HL7Util.parseHL7Date("19780411");
		Date tsResult = HL7Util.parseHL7Timestamp("19780411");
		assertEquals(tsResult, dateResult);
	}
}
