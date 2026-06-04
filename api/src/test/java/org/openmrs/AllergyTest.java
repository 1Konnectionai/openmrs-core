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
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link Allergy}. Pure unit tests — no Spring context required.
 */
public class AllergyTest {

	private Patient patient;

	private Concept codedAllergen;

	private Allergen allergen;

	private Concept severity;

	@BeforeEach
	public void setUp() {
		patient = new Patient();
		patient.setPatientId(1);
		codedAllergen = new Concept(100);
		codedAllergen.setUuid("coded-uuid");
		allergen = new Allergen(AllergenType.DRUG, codedAllergen, null);
		severity = new Concept(200);
		severity.setUuid("severity-uuid");
	}

	// ---- addReaction / removeReaction ----

	@Test
	public void addReaction_shouldSetBackReferenceAndReturnTrue() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		Concept reactionConcept = new Concept(300);
		AllergyReaction reaction = new AllergyReaction(null, reactionConcept, null);

		assertTrue(allergy.addReaction(reaction));
		assertEquals(allergy, reaction.getAllergy());
		assertEquals(1, allergy.getReactions().size());
	}

	@Test
	public void addReaction_shouldRejectDuplicateReactionConcept() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		Concept reactionConcept = new Concept(300);
		AllergyReaction r1 = new AllergyReaction(null, reactionConcept, null);
		AllergyReaction r2 = new AllergyReaction(null, reactionConcept, null);

		assertTrue(allergy.addReaction(r1));
		assertFalse(allergy.addReaction(r2));
		assertEquals(1, allergy.getReactions().size());
	}

	@Test
	public void removeReaction_shouldRemoveExistingReaction() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		AllergyReaction reaction = new AllergyReaction(null, new Concept(300), null);
		allergy.addReaction(reaction);
		assertTrue(allergy.removeReaction(reaction));
		assertTrue(allergy.getReactions().isEmpty());
	}

	// ---- getReaction / getAllergyReaction / getReactionNonCoded ----

	@Test
	public void getReaction_shouldReturnMatchingReactionByConcept() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		Concept concept = new Concept(300);
		AllergyReaction reaction = new AllergyReaction(null, concept, null);
		allergy.addReaction(reaction);

		assertEquals(reaction, allergy.getReaction(concept));
	}

	@Test
	public void getReaction_shouldReturnNullForUnknownConcept() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		assertNull(allergy.getReaction(new Concept(999)));
	}

	@Test
	public void getAllergyReaction_shouldReturnMatchingReactionById() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		AllergyReaction reaction = new AllergyReaction(null, new Concept(300), null);
		reaction.setAllergyReactionId(42);
		allergy.getReactions().add(reaction);

		assertEquals(reaction, allergy.getAllergyReaction(42));
	}

	@Test
	public void getAllergyReaction_shouldReturnNullForUnknownId() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		assertNull(allergy.getAllergyReaction(999));
	}

	@Test
	public void getReactionNonCoded_shouldReturnFirstNonBlankNonCodedReaction() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		AllergyReaction r1 = new AllergyReaction(allergy, new Concept(300), "");
		AllergyReaction r2 = new AllergyReaction(allergy, new Concept(301), "Rash");
		allergy.getReactions().add(r1);
		allergy.getReactions().add(r2);

		assertEquals("Rash", allergy.getReactionNonCoded());
	}

	@Test
	public void getReactionNonCoded_shouldReturnNullWhenAllReactionsAreCoded() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		AllergyReaction r1 = new AllergyReaction(allergy, new Concept(300), null);
		allergy.getReactions().add(r1);

		assertNull(allergy.getReactionNonCoded());
	}

	// ---- getDateLastUpdated ----

	@Test
	public void getDateLastUpdated_shouldReturnDateChangedIfPresent() {
		Allergy allergy = new Allergy();
		Date created = new Date(1000);
		Date changed = new Date(2000);
		allergy.setDateCreated(created);
		allergy.setDateChanged(changed);
		assertEquals(changed, allergy.getDateLastUpdated());
	}

	@Test
	public void getDateLastUpdated_shouldFallBackToDateCreated() {
		Allergy allergy = new Allergy();
		Date created = new Date(1000);
		allergy.setDateCreated(created);
		assertEquals(created, allergy.getDateLastUpdated());
	}

	// ---- hasSameAllergen ----

	@Test
	public void hasSameAllergen_shouldReturnTrueForSameCodedAllergen() {
		Allergy a1 = new Allergy(patient, new Allergen(AllergenType.DRUG, codedAllergen, null), null, null, null);
		Allergy a2 = new Allergy(patient, new Allergen(AllergenType.DRUG, codedAllergen, null), null, null, null);
		assertTrue(a1.hasSameAllergen(a2));
	}

	@Test
	public void hasSameAllergen_shouldReturnFalseForDifferentCodedAllergen() {
		Concept other = new Concept(999);
		other.setUuid("other-uuid");
		Allergy a1 = new Allergy(patient, new Allergen(AllergenType.DRUG, codedAllergen, null), null, null, null);
		Allergy a2 = new Allergy(patient, new Allergen(AllergenType.DRUG, other, null), null, null, null);
		assertFalse(a1.hasSameAllergen(a2));
	}

	@Test
	public void hasSameAllergen_shouldReturnFalseWhenAllergenIsNull() {
		Allergy a1 = new Allergy();
		a1.setAllergen(null);
		Allergy a2 = new Allergy(patient, allergen, null, null, null);
		assertFalse(a1.hasSameAllergen(a2));
	}

	// ---- hasSameValues ----

	@Test
	public void hasSameValues_shouldReturnTrueForIdenticalAllergies() {
		Allergy a1 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a1.setAllergyId(1);
		Allergy a2 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a2.setAllergyId(1);
		assertTrue(a1.hasSameValues(a2));
	}

	@Test
	public void hasSameValues_shouldReturnFalseForDifferentAllergyIds() {
		Allergy a1 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a1.setAllergyId(1);
		Allergy a2 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a2.setAllergyId(2);
		assertFalse(a1.hasSameValues(a2));
	}

	@Test
	public void hasSameValues_shouldReturnFalseForDifferentComments() {
		Allergy a1 = new Allergy(patient, allergen, severity, "comment A", new ArrayList<>());
		a1.setAllergyId(1);
		Allergy a2 = new Allergy(patient, allergen, severity, "comment B", new ArrayList<>());
		a2.setAllergyId(1);
		assertFalse(a1.hasSameValues(a2));
	}

	@Test
	public void hasSameValues_shouldHandleDifferentPatientInstances_sameId() {
		Patient p2 = new Patient();
		p2.setPatientId(1);
		Allergy a1 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a1.setAllergyId(1);
		Allergy a2 = new Allergy(p2, allergen, severity, "comment", new ArrayList<>());
		a2.setAllergyId(1);
		assertTrue(a1.hasSameValues(a2));
	}

	@Test
	public void hasSameValues_shouldReturnFalseWhenOnePatientIsNull() {
		Allergy a1 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a1.setAllergyId(1);
		Allergy a2 = new Allergy(null, allergen, severity, "comment", new ArrayList<>());
		a2.setAllergyId(1);
		assertFalse(a1.hasSameValues(a2));
	}

	@Test
	public void hasSameValues_shouldReturnFalseForDifferentSeverity() {
		Concept otherSev = new Concept(201);
		otherSev.setUuid("sev-uuid-other");
		Allergy a1 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a1.setAllergyId(1);
		Allergy a2 = new Allergy(patient, allergen, otherSev, "comment", new ArrayList<>());
		a2.setAllergyId(1);
		assertFalse(a1.hasSameValues(a2));
	}

	@Test
	public void hasSameValues_shouldReturnFalseWhenOneSeverityIsNull() {
		Allergy a1 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a1.setAllergyId(1);
		Allergy a2 = new Allergy(patient, allergen, null, "comment", new ArrayList<>());
		a2.setAllergyId(1);
		assertFalse(a1.hasSameValues(a2));
	}

	@Test
	public void hasSameValues_shouldReturnFalseForDifferentReactionCount() {
		List<AllergyReaction> reactions = new ArrayList<>();
		reactions.add(new AllergyReaction(null, new Concept(300), null));

		Allergy a1 = new Allergy(patient, allergen, severity, "comment", reactions);
		a1.setAllergyId(1);
		Allergy a2 = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		a2.setAllergyId(1);
		assertFalse(a1.hasSameValues(a2));
	}

	// ---- setReactions null safety ----

	@Test
	public void setReactions_shouldClearListWhenSetToNull() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		allergy.getReactions().add(new AllergyReaction(allergy, new Concept(300), null));
		allergy.setReactions(null);
		assertTrue(allergy.getReactions().isEmpty());
	}

	@Test
	public void setReactions_shouldReplaceListWhenSetToNonNull() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		List<AllergyReaction> newReactions = new ArrayList<>();
		newReactions.add(new AllergyReaction(allergy, new Concept(400), null));
		allergy.setReactions(newReactions);
		assertEquals(1, allergy.getReactions().size());
	}

	// ---- copy ----

	@Test
	public void copy_shouldCopyBasicProperties() {
		Allergy source = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		source.setAllergyId(10);
		source.setUuid("original-uuid");

		Allergy target = new Allergy();
		target.copy(source);

		assertNull(target.getAllergyId());
		assertFalse("original-uuid".equals(target.getUuid()));
		assertEquals(patient, target.getPatient());
		assertEquals(allergen, target.getAllergen());
		assertEquals(severity, target.getSeverity());
		assertEquals("comment", target.getComments());
	}

	@Test
	public void copy_shouldCopyReactionsWithNulledIdsAndNewUuids() {
		List<AllergyReaction> reactions = new ArrayList<>();
		AllergyReaction reaction = new AllergyReaction(null, new Concept(300), "non-coded");
		reaction.setAllergyReactionId(5);
		reaction.setUuid("reaction-uuid");
		reactions.add(reaction);

		Allergy source = new Allergy(patient, allergen, severity, "comment", reactions);
		source.setAllergyId(10);

		Allergy target = new Allergy();
		target.copy(source);

		assertEquals(1, target.getReactions().size());
		AllergyReaction copiedReaction = target.getReactions().get(0);
		assertNull(copiedReaction.getAllergyReactionId());
		assertFalse("reaction-uuid".equals(copiedReaction.getUuid()));
	}

	@Test
	public void copy_shouldSetReactionAllergyBackReferenceToTarget() {
		List<AllergyReaction> reactions = new ArrayList<>();
		reactions.add(new AllergyReaction(null, new Concept(300), null));

		Allergy source = new Allergy(patient, allergen, severity, "comment", reactions);
		source.setAllergyId(10);

		Allergy target = new Allergy();
		target.copy(source);

		for (AllergyReaction r : target.getReactions()) {
			assertEquals(target, r.getAllergy(), "Copied reactions must reference the target allergy, not the source");
		}
	}

	@Test
	public void copy_shouldCopyEncounterFromSource() {
		Encounter encounter = new Encounter();
		encounter.setEncounterId(55);

		Allergy source = new Allergy(patient, allergen, severity, "comment", new ArrayList<>());
		source.setEncounter(encounter);

		Allergy target = new Allergy();
		target.copy(source);

		assertNotNull(target.getEncounter());
		assertEquals(encounter, target.getEncounter());
	}

	// ---- constructor null-safe reactions ----

	@Test
	public void constructor_shouldDefaultToEmptyReactionsListWhenNull() {
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", null);
		assertNotNull(allergy.getReactions());
		assertTrue(allergy.getReactions().isEmpty());
	}

	@Test
	public void constructor_shouldUseProvidedReactionsList() {
		List<AllergyReaction> reactions = new ArrayList<>();
		reactions.add(new AllergyReaction(null, new Concept(300), null));
		Allergy allergy = new Allergy(patient, allergen, severity, "comment", reactions);
		assertEquals(1, allergy.getReactions().size());
	}
}
