/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmrs.api.APIException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit tests for {@link Allergies} — no Spring context required. Complements the
 * integration-level {@link AllergiesTest}.
 */
public class AllergiesUnitTest {

	private Allergies allergies;

	private Concept concept1;

	private Concept concept2;

	private Concept concept3;

	@BeforeEach
	public void setUp() {
		allergies = new Allergies();
		concept1 = new Concept(1);
		concept1.setUuid("uuid-1");
		concept2 = new Concept(2);
		concept2.setUuid("uuid-2");
		concept3 = new Concept(3);
		concept3.setUuid("uuid-3");
	}

	private Allergy allergyFor(Concept concept) {
		Allergy a = new Allergy();
		a.setAllergen(new Allergen(null, concept, null));
		return a;
	}

	// ---- set(): duplicate allergen guard (the fixed bug) ----

	@Test
	public void set_shouldRejectDuplicateAllergenIntroducedByReplace() {
		Allergy a1 = allergyFor(concept1);
		Allergy a2 = allergyFor(concept2);
		allergies.add(a1);
		allergies.add(a2);

		// replacing index 0 with an allergen that already exists at index 1
		Allergy duplicate = allergyFor(concept2);
		assertThrows(APIException.class, () -> allergies.set(0, duplicate));
	}

	@Test
	public void set_shouldAllowReplacingSameAllergenAtSameIndex() {
		Allergy a1 = allergyFor(concept1);
		allergies.add(a1);

		// replacing index 0 with a new Allergy that has the same allergen is OK
		Allergy sameAllergen = allergyFor(concept1);
		Allergy replaced = allergies.set(0, sameAllergen);
		assertEquals(a1, replaced);
		assertEquals(sameAllergen, allergies.get(0));
	}

	@Test
	public void set_shouldAllowReplacingWithNewAllergen() {
		Allergy a1 = allergyFor(concept1);
		allergies.add(a1);

		Allergy different = allergyFor(concept2);
		Allergy replaced = allergies.set(0, different);
		assertEquals(a1, replaced);
		assertEquals(different, allergies.get(0));
		assertEquals(Allergies.SEE_LIST, allergies.getAllergyStatus());
	}

	// ---- removeAll / retainAll status transitions ----

	@Test
	public void removeAll_shouldSetStatusToUnknownWhenAllRemoved() {
		allergies.add(allergyFor(concept1));
		allergies.add(allergyFor(concept2));
		assertEquals(Allergies.SEE_LIST, allergies.getAllergyStatus());

		List<Allergy> toRemove = new ArrayList<>(allergies);
		assertTrue(allergies.removeAll(toRemove));
		assertTrue(allergies.isEmpty());
		assertEquals(Allergies.UNKNOWN, allergies.getAllergyStatus());
	}

	@Test
	public void removeAll_shouldKeepSeeListWhenSomeRemain() {
		Allergy a1 = allergyFor(concept1);
		Allergy a2 = allergyFor(concept2);
		allergies.add(a1);
		allergies.add(a2);

		assertTrue(allergies.removeAll(Arrays.asList(a1)));
		assertEquals(1, allergies.size());
		assertEquals(Allergies.SEE_LIST, allergies.getAllergyStatus());
	}

	@Test
	public void retainAll_shouldSetStatusToUnknownWhenNoneRetained() {
		allergies.add(allergyFor(concept1));
		assertEquals(Allergies.SEE_LIST, allergies.getAllergyStatus());

		Allergy unrelated = allergyFor(concept2);
		assertTrue(allergies.retainAll(Arrays.asList(unrelated)));
		assertTrue(allergies.isEmpty());
		assertEquals(Allergies.UNKNOWN, allergies.getAllergyStatus());
	}

	@Test
	public void retainAll_shouldKeepSeeListWhenSomeRetained() {
		Allergy a1 = allergyFor(concept1);
		Allergy a2 = allergyFor(concept2);
		allergies.add(a1);
		allergies.add(a2);

		assertTrue(allergies.retainAll(Arrays.asList(a1)));
		assertEquals(1, allergies.size());
		assertEquals(Allergies.SEE_LIST, allergies.getAllergyStatus());
	}

	// ---- getAllergy ----

	@Test
	public void getAllergy_shouldReturnAllergyWithMatchingId() {
		Allergy a1 = allergyFor(concept1);
		a1.setAllergyId(10);
		allergies.add(a1);

		assertEquals(a1, allergies.getAllergy(10));
	}

	@Test
	public void getAllergy_shouldReturnNullForUnknownId() {
		Allergy a1 = allergyFor(concept1);
		a1.setAllergyId(10);
		allergies.add(a1);

		assertNull(allergies.getAllergy(999));
	}

	@Test
	public void getAllergy_shouldReturnNullWhenListIsEmpty() {
		assertNull(allergies.getAllergy(1));
	}

	// ---- containsAllergen ----

	@Test
	public void containsAllergen_shouldReturnTrueWhenAllergenExists() {
		allergies.add(allergyFor(concept1));
		assertTrue(allergies.containsAllergen(allergyFor(concept1)));
	}

	@Test
	public void containsAllergen_shouldReturnFalseWhenAllergenDoesNotExist() {
		allergies.add(allergyFor(concept1));
		assertFalse(allergies.containsAllergen(allergyFor(concept2)));
	}

	@Test
	public void containsAllergen_shouldReturnFalseOnEmptyList() {
		assertFalse(allergies.containsAllergen(allergyFor(concept1)));
	}

	// ---- containsAllergen(allergy, collection) ----

	@Test
	public void containsAllergenInCollection_shouldDetectDuplicate() {
		List<Allergy> coll = Arrays.asList(allergyFor(concept1), allergyFor(concept2));
		assertTrue(allergies.containsAllergen(allergyFor(concept1), coll));
	}

	@Test
	public void containsAllergenInCollection_shouldReturnFalseWhenAbsent() {
		List<Allergy> coll = Arrays.asList(allergyFor(concept1));
		assertFalse(allergies.containsAllergen(allergyFor(concept2), coll));
	}

	// ---- confirmNoKnownAllergies ----

	@Test
	public void confirmNoKnownAllergies_shouldSetStatusOnEmptyList() {
		allergies.confirmNoKnownAllergies();
		assertEquals(Allergies.NO_KNOWN_ALLERGIES, allergies.getAllergyStatus());
	}

	@Test
	public void confirmNoKnownAllergies_shouldThrowWhenListIsNotEmpty() {
		allergies.add(allergyFor(concept1));
		assertThrows(APIException.class, () -> allergies.confirmNoKnownAllergies());
	}

	// ---- status after clear ----

	@Test
	public void clear_shouldResetStatusToUnknown() {
		allergies.add(allergyFor(concept1));
		assertEquals(Allergies.SEE_LIST, allergies.getAllergyStatus());
		allergies.clear();
		assertEquals(Allergies.UNKNOWN, allergies.getAllergyStatus());
		assertTrue(allergies.isEmpty());
	}

	// ---- remove(int) status ----

	@Test
	public void removeByIndex_shouldResetStatusWhenLastAllergyRemoved() {
		Allergy a1 = allergyFor(concept1);
		allergies.add(a1);
		assertEquals(Allergies.SEE_LIST, allergies.getAllergyStatus());

		allergies.remove(0);
		assertEquals(Allergies.UNKNOWN, allergies.getAllergyStatus());
	}

	@Test
	public void removeByIndex_shouldKeepSeeListWhenOthersRemain() {
		allergies.add(allergyFor(concept1));
		allergies.add(allergyFor(concept2));

		allergies.remove(0);
		assertEquals(1, allergies.size());
		assertEquals(Allergies.SEE_LIST, allergies.getAllergyStatus());
	}

	// ---- initial state ----

	@Test
	public void newAllergies_shouldStartWithUnknownStatus() {
		Allergies fresh = new Allergies();
		assertEquals(Allergies.UNKNOWN, fresh.getAllergyStatus());
		assertTrue(fresh.isEmpty());
		assertEquals(0, fresh.size());
	}

	// ---- subList / toArray (delegation sanity) ----

	@Test
	public void subList_shouldReturnSubsetOfAllergies() {
		allergies.add(allergyFor(concept1));
		allergies.add(allergyFor(concept2));
		allergies.add(allergyFor(concept3));

		List<Allergy> sub = allergies.subList(0, 2);
		assertEquals(2, sub.size());
	}

	@Test
	public void toArray_shouldReturnAllAllergies() {
		allergies.add(allergyFor(concept1));
		allergies.add(allergyFor(concept2));

		Object[] arr = allergies.toArray();
		assertEquals(2, arr.length);
	}

	@Test
	public void toArrayTyped_shouldReturnTypedArray() {
		allergies.add(allergyFor(concept1));

		Allergy[] arr = allergies.toArray(new Allergy[0]);
		assertEquals(1, arr.length);
		assertNotNull(arr[0]);
	}
}
