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
import org.openmrs.ConceptMapType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ConceptMapTypeComparator} covering sort-weight logic, null-safety, and the
 * documented ordering contract.
 */
public class ConceptMapTypeComparatorTest {

	private final ConceptMapTypeComparator comparator = new ConceptMapTypeComparator();

	private ConceptMapType createMapType(boolean retired, boolean hidden) {
		ConceptMapType type = new ConceptMapType();
		type.setRetired(retired);
		type.setIsHidden(hidden);
		return type;
	}

	// --- Sort weight tests ---

	@Test
	public void getConceptMapTypeSortWeight_shouldReturnZeroForRegularType() {
		ConceptMapType type = createMapType(false, false);
		assertEquals(0, ConceptMapTypeComparator.getConceptMapTypeSortWeight(type));
	}

	@Test
	public void getConceptMapTypeSortWeight_shouldReturnOneForRetiredType() {
		ConceptMapType type = createMapType(true, false);
		assertEquals(1, ConceptMapTypeComparator.getConceptMapTypeSortWeight(type));
	}

	@Test
	public void getConceptMapTypeSortWeight_shouldReturnTwoForHiddenType() {
		ConceptMapType type = createMapType(false, true);
		assertEquals(2, ConceptMapTypeComparator.getConceptMapTypeSortWeight(type));
	}

	@Test
	public void getConceptMapTypeSortWeight_shouldReturnThreeForRetiredAndHiddenType() {
		ConceptMapType type = createMapType(true, true);
		assertEquals(3, ConceptMapTypeComparator.getConceptMapTypeSortWeight(type));
	}

	// --- Ordering tests ---

	@Test
	public void compare_shouldSortRegularBeforeRetired() {
		ConceptMapType regular = createMapType(false, false);
		ConceptMapType retired = createMapType(true, false);
		assertTrue(comparator.compare(regular, retired) < 0);
	}

	@Test
	public void compare_shouldSortRetiredBeforeHidden() {
		ConceptMapType retired = createMapType(true, false);
		ConceptMapType hidden = createMapType(false, true);
		assertTrue(comparator.compare(retired, hidden) < 0);
	}

	@Test
	public void compare_shouldSortHiddenBeforeRetiredAndHidden() {
		ConceptMapType hidden = createMapType(false, true);
		ConceptMapType retiredAndHidden = createMapType(true, true);
		assertTrue(comparator.compare(hidden, retiredAndHidden) < 0);
	}

	@Test
	public void compare_shouldReturnZeroForTwoRegularTypes() {
		ConceptMapType type1 = createMapType(false, false);
		ConceptMapType type2 = createMapType(false, false);
		assertEquals(0, comparator.compare(type1, type2));
	}

	@Test
	public void compare_shouldReturnZeroForTwoRetiredAndHiddenTypes() {
		ConceptMapType type1 = createMapType(true, true);
		ConceptMapType type2 = createMapType(true, true);
		assertEquals(0, comparator.compare(type1, type2));
	}

	// --- Null Boolean field tests (expose auto-unboxing NPE) ---

	@Test
	public void getConceptMapTypeSortWeight_shouldHandleNullRetired() {
		ConceptMapType type = new ConceptMapType();
		type.setRetired(null);
		type.setIsHidden(false);
		assertEquals(0, ConceptMapTypeComparator.getConceptMapTypeSortWeight(type),
		    "Null retired should be treated as false (weight 0)");
	}

	@Test
	public void getConceptMapTypeSortWeight_shouldHandleNullIsHidden() {
		ConceptMapType type = new ConceptMapType();
		type.setRetired(false);
		type.setIsHidden(null);
		assertEquals(0, ConceptMapTypeComparator.getConceptMapTypeSortWeight(type),
		    "Null isHidden should be treated as false (weight 0)");
	}

	@Test
	public void getConceptMapTypeSortWeight_shouldHandleBothNullFields() {
		ConceptMapType type = new ConceptMapType();
		type.setRetired(null);
		type.setIsHidden(null);
		assertEquals(0, ConceptMapTypeComparator.getConceptMapTypeSortWeight(type),
		    "Both null fields should yield weight 0");
	}

	// --- Null ConceptMapType object tests ---

	@Test
	public void compare_shouldHandleNullFirstArgument() {
		ConceptMapType type = createMapType(false, false);
		int result = comparator.compare(null, type);
		assertTrue(result > 0, "Null first argument should sort after non-null");
	}

	@Test
	public void compare_shouldHandleNullSecondArgument() {
		ConceptMapType type = createMapType(false, false);
		int result = comparator.compare(type, null);
		assertTrue(result < 0, "Null second argument should sort after non-null");
	}

	@Test
	public void compare_shouldReturnZeroWhenBothArgumentsAreNull() {
		assertEquals(0, comparator.compare(null, null), "Both null arguments should be considered equal");
	}
}
