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

import org.junit.jupiter.api.Test;
import org.openmrs.Person;
import org.openmrs.PersonName;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * This test class (should) contain tests for all of the {@link PersonByNameComparator} methods.
 */
public class PersonByNameComparatorTest {

	/**
	 * @see PersonByNameComparator#comparePersonsByName(Person,Person)
	 */
	@Test
	public void comparePersonsByName_shouldReturnNegativeIfPersonNameForPerson1ComesBeforeThatOfPerson2() {
		Person person1 = new Person();
		person1.addName(new PersonName("givenName", "middleName", "familyName"));
		Person person2 = new Person();
		person2.addName(new PersonName("givenName", "middleNamf", "familyName"));
		int actualValue = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertTrue(actualValue < 0, "Expected a negative value but it was: " + actualValue);
	}

	/**
	 * @see PersonByNameComparator#comparePersonsByName(Person,Person)
	 */
	@Test
	public void comparePersonsByName_shouldReturnPositiveIfPersonNameForPerson1ComesAfterThatOfPerson2() {
		Person person1 = new Person();
		person1.addName(new PersonName("givenName", "middleNamf", "familyName"));
		Person person2 = new Person();
		person2.addName(new PersonName("givenName", "middleName", "familyName"));
		int actualValue = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertTrue(actualValue > 0, "Expected a positive value but it was: " + actualValue);
	}

	/**
	 * @see PersonByNameComparator#comparePersonsByName(Person,Person)
	 */
	@Test
	public void comparePersonsByName_shouldReturnZeroIfTheGivenNameMiddleNameAndFamilyNameMatch() {
		Person person1 = new Person();
		person1.addName(new PersonName("givenName", "middleName", "familyName"));
		Person person2 = new Person();
		person2.addName(new PersonName("givenName", "middleName", "familyName"));
		int actualValue = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertEquals(0, actualValue);
	}

	@Test
	public void comparePersonsByName_shouldNotBeCaseSensitive() {
		Person person1 = new Person();
		person1.addName(new PersonName("GIVENNAME", "MIDDLENAME", "FAMILYNAME"));
		Person person2 = new Person();
		person2.addName(new PersonName("givenName", "middleName", "familyName"));
		int actualValue = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertEquals(0, actualValue);
	}

	// --- Null handling tests ---

	@Test
	public void comparePersonsByName_shouldReturnPositiveWhenPerson1IsNull() {
		Person person2 = new Person();
		person2.addName(new PersonName("given", "middle", "family"));
		int result = PersonByNameComparator.comparePersonsByName(null, person2);
		assertTrue(result > 0, "Null person1 should sort after person2");
	}

	@Test
	public void comparePersonsByName_shouldReturnNegativeWhenPerson2IsNull() {
		Person person1 = new Person();
		person1.addName(new PersonName("given", "middle", "family"));
		int result = PersonByNameComparator.comparePersonsByName(person1, null);
		assertTrue(result < 0, "Null person2 should sort after person1");
	}

	@Test
	public void comparePersonsByName_shouldReturnZeroWhenBothPersonsAreNull() {
		int result = PersonByNameComparator.comparePersonsByName(null, null);
		assertEquals(0, result, "Two null persons should be considered equal");
	}

	@Test
	public void comparePersonsByName_shouldReturnPositiveWhenPerson1HasNullName() {
		Person person1 = new Person();
		Person person2 = new Person();
		person2.addName(new PersonName("given", "middle", "family"));
		int result = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertTrue(result > 0, "Person with null name should sort after person with name");
	}

	@Test
	public void comparePersonsByName_shouldReturnNegativeWhenPerson2HasNullName() {
		Person person1 = new Person();
		person1.addName(new PersonName("given", "middle", "family"));
		Person person2 = new Person();
		int result = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertTrue(result < 0, "Person with name should sort before person with null name");
	}

	@Test
	public void comparePersonsByName_shouldReturnZeroWhenBothPersonsHaveNullNames() {
		Person person1 = new Person();
		Person person2 = new Person();
		int result = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertEquals(0, result, "Two persons both with null names should be considered equal");
	}

	// --- FamilyName2 comparison tests (exposes copy-paste bug) ---

	@Test
	public void comparePersonsByName_shouldCompareByFamilyName2WhenFamilyNamesAreEqual() {
		Person person1 = new Person();
		PersonName name1 = new PersonName("given", "middle", "family");
		name1.setFamilyName2("Alpha");
		person1.addName(name1);

		Person person2 = new Person();
		PersonName name2 = new PersonName("given", "middle", "family");
		name2.setFamilyName2("Beta");
		person2.addName(name2);

		int result = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertTrue(result < 0, "Alpha familyName2 should sort before Beta familyName2, got: " + result);
	}

	@Test
	public void comparePersonsByName_shouldReturnZeroWhenFamilyName2sAreEqual() {
		Person person1 = new Person();
		PersonName name1 = new PersonName("given", "middle", "family");
		name1.setFamilyName2("Same");
		person1.addName(name1);

		Person person2 = new Person();
		PersonName name2 = new PersonName("given", "middle", "family");
		name2.setFamilyName2("Same");
		person2.addName(name2);

		int result = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertEquals(0, result);
	}

	@Test
	public void comparePersonsByName_shouldHandleNullFamilyName2OnOneSide() {
		Person person1 = new Person();
		PersonName name1 = new PersonName("given", "middle", "family");
		name1.setFamilyName2(null);
		person1.addName(name1);

		Person person2 = new Person();
		PersonName name2 = new PersonName("given", "middle", "family");
		name2.setFamilyName2("Beta");
		person2.addName(name2);

		int result = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertTrue(result > 0, "Null familyName2 should sort after non-null (greatest), got: " + result);
	}

	// --- FamilyNamePrefix comparison tests ---

	@Test
	public void comparePersonsByName_shouldCompareByFamilyNamePrefixWhenPriorFieldsMatch() {
		Person person1 = new Person();
		PersonName name1 = new PersonName("given", "middle", "family");
		name1.setFamilyNamePrefix("de");
		person1.addName(name1);

		Person person2 = new Person();
		PersonName name2 = new PersonName("given", "middle", "family");
		name2.setFamilyNamePrefix("van");
		person2.addName(name2);

		int result = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertTrue(result < 0, "de should sort before van");
	}

	// --- FamilyNameSuffix comparison tests ---

	@Test
	public void comparePersonsByName_shouldCompareByFamilyNameSuffixWhenPriorFieldsMatch() {
		Person person1 = new Person();
		PersonName name1 = new PersonName("given", "middle", "family");
		name1.setFamilyNameSuffix("Jr");
		person1.addName(name1);

		Person person2 = new Person();
		PersonName name2 = new PersonName("given", "middle", "family");
		name2.setFamilyNameSuffix("Sr");
		person2.addName(name2);

		int result = PersonByNameComparator.comparePersonsByName(person1, person2);
		assertTrue(result < 0, "Jr should sort before Sr");
	}

	// --- Comparator interface test ---

	@Test
	public void compare_shouldDelegateToComparePersonsByName() {
		PersonByNameComparator comparator = new PersonByNameComparator();
		Person person1 = new Person();
		person1.addName(new PersonName("Alice", "M", "Smith"));
		Person person2 = new Person();
		person2.addName(new PersonName("Bob", "M", "Smith"));

		int result = comparator.compare(person1, person2);
		assertTrue(result < 0, "Alice should sort before Bob when family names match");
	}
}
