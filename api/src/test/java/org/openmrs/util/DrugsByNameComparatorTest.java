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
import org.openmrs.Drug;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Class DrugsByNameComparatorTest. Contains tests for DrugsByNameComparator
 */
public class DrugsByNameComparatorTest {

	/**
	 * @see DrugsByNameComparator#compareDrugNamesIgnoringNumericals(Drug,Drug)
	 */
	@Test
	public void compareDrugNamesIgnoringNumericals_shouldReturnNegativeIfNameForDrug1ComesBeforeThatOfDrug2() {
		Drug drug1 = new Drug();
		drug1.setName("ABCD");
		Drug drug2 = new Drug();
		drug2.setName("BCDE");
		DrugsByNameComparator dComparator = new DrugsByNameComparator();
		int actualValue = dComparator.compare(drug1, drug2);
		assertEquals(actualValue, -1);
	}

	/**
	 * @see DrugsByNameComparator#compareDrugNamesIgnoringNumericals(Drug,Drug)
	 */
	@Test
	public void compareDrugNamesIgnoringNumericals_shouldReturnZeroIfNameForDrug1ComesBeforeThatOfDrug2() {
		Drug drug1 = new Drug();
		drug1.setName("ABCD");
		Drug drug2 = new Drug();
		drug2.setName("abcd");
		DrugsByNameComparator dComparator = new DrugsByNameComparator();
		int actualValue = dComparator.compare(drug1, drug2);
		assertEquals(actualValue, 0);
	}

	/**
	 * @see DrugsByNameComparator#compareDrugNamesIgnoringNumericals(Drug,Drug)
	 */
	@Test
	public void compareDrugNamesIgnoringNumericals_shouldReturnPositiveIfNameForDrug1ComesBeforeThatOfDrug2IgnoringDashes() {
		Drug drug1 = new Drug();
		drug1.setName("AB-AB");
		Drug drug2 = new Drug();
		drug2.setName("ABAA");
		DrugsByNameComparator dComparator = new DrugsByNameComparator();
		int actualValue = dComparator.compare(drug1, drug2);
		assertEquals(actualValue, 1);
	}

	/**
	 * @see DrugsByNameComparator#compareDrugNamesIgnoringNumericals(Drug,Drug)
	 */
	@Test
	public void compareDrugNamesIgnoringNumericals_shouldReturnPositiveIfNameForDrug1ComesBeforeThatOfDrug2IgnoringNumerics() {
		Drug drug1 = new Drug();
		drug1.setName("AB1AB");
		Drug drug2 = new Drug();
		drug2.setName("ABAA");
		DrugsByNameComparator dComparator = new DrugsByNameComparator();
		int actualValue = dComparator.compare(drug1, drug2);
		assertEquals(actualValue, 1);
	}

	// --- Null drug handling tests (expose NPE bugs) ---

	@Test
	public void compare_shouldReturnPositiveWhenDrug1IsNull() {
		Drug drug2 = new Drug();
		drug2.setName("Aspirin");
		DrugsByNameComparator comparator = new DrugsByNameComparator();
		int result = comparator.compare(null, drug2);
		assertTrue(result > 0, "Null drug1 should sort after drug2");
	}

	@Test
	public void compare_shouldReturnNegativeWhenDrug2IsNull() {
		Drug drug1 = new Drug();
		drug1.setName("Aspirin");
		DrugsByNameComparator comparator = new DrugsByNameComparator();
		int result = comparator.compare(drug1, null);
		assertTrue(result < 0, "Null drug2 should sort after drug1");
	}

	@Test
	public void compare_shouldReturnZeroWhenBothDrugsAreNull() {
		DrugsByNameComparator comparator = new DrugsByNameComparator();
		int result = comparator.compare(null, null);
		assertEquals(0, result, "Two null drugs should be considered equal");
	}

	@Test
	public void compare_shouldReturnPositiveWhenDrug1NameIsNull() {
		Drug drug1 = new Drug();
		drug1.setName(null);
		Drug drug2 = new Drug();
		drug2.setName("Aspirin");
		DrugsByNameComparator comparator = new DrugsByNameComparator();
		int result = comparator.compare(drug1, drug2);
		assertTrue(result > 0, "Drug with null name should sort after drug with name");
	}

	@Test
	public void compare_shouldReturnNegativeWhenDrug2NameIsNull() {
		Drug drug1 = new Drug();
		drug1.setName("Aspirin");
		Drug drug2 = new Drug();
		drug2.setName(null);
		DrugsByNameComparator comparator = new DrugsByNameComparator();
		int result = comparator.compare(drug1, null);
		assertTrue(result < 0, "Drug with name should sort before null drug");
	}

	@Test
	public void compare_shouldReturnZeroWhenBothDrugNamesAreNull() {
		Drug drug1 = new Drug();
		drug1.setName(null);
		Drug drug2 = new Drug();
		drug2.setName(null);
		DrugsByNameComparator comparator = new DrugsByNameComparator();
		int result = comparator.compare(drug1, drug2);
		assertEquals(0, result, "Two drugs with null names should be considered equal");
	}

	// --- Edge case: names that are purely numeric/special chars ---

	@Test
	public void compare_shouldReturnZeroWhenBothNamesReduceToEmptyString() {
		Drug drug1 = new Drug();
		drug1.setName("123-456");
		Drug drug2 = new Drug();
		drug2.setName("789.0");
		DrugsByNameComparator comparator = new DrugsByNameComparator();
		int result = comparator.compare(drug1, drug2);
		assertEquals(0, result, "Names that strip to empty strings should be equal");
	}

	@Test
	public void compare_shouldIgnoreSpacesInNames() {
		Drug drug1 = new Drug();
		drug1.setName("A B C");
		Drug drug2 = new Drug();
		drug2.setName("ABC");
		DrugsByNameComparator comparator = new DrugsByNameComparator();
		int result = comparator.compare(drug1, drug2);
		assertEquals(0, result, "Spaces should be ignored in comparison");
	}
}
