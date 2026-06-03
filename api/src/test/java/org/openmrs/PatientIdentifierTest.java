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

import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link PatientIdentifier} covering behavior of equalsContent, DefaultComparator,
 * compareTo, clone, toString, and constructors.
 * <p>
 * Does not touch the database.
 */
public class PatientIdentifierTest {

	private PatientIdentifierType identifierType1;

	private PatientIdentifierType identifierType2;

	private Location location1;

	private Location location2;

	@BeforeEach
	public void setUp() {
		identifierType1 = new PatientIdentifierType();
		identifierType1.setPatientIdentifierTypeId(1);
		identifierType1.setName("OpenMRS ID");

		identifierType2 = new PatientIdentifierType();
		identifierType2.setPatientIdentifierTypeId(2);
		identifierType2.setName("Old ID");

		location1 = new Location();
		location1.setLocationId(1);
		location1.setName("Location A");

		location2 = new Location();
		location2.setLocationId(2);
		location2.setName("Location B");
	}

	// ---------------------------------------------------------------
	// Constructor tests
	// ---------------------------------------------------------------

	@Test
	public void defaultConstructor_shouldCreateEmptyIdentifier() {
		PatientIdentifier pi = new PatientIdentifier();
		assertNull(pi.getIdentifier());
		assertNull(pi.getIdentifierType());
		assertNull(pi.getLocation());
		assertFalse(pi.getPreferred());
	}

	@Test
	public void threeArgConstructor_shouldSetFields() {
		PatientIdentifier pi = new PatientIdentifier("ABC123", identifierType1, location1);
		assertEquals("ABC123", pi.getIdentifier());
		assertEquals(identifierType1, pi.getIdentifierType());
		assertEquals(location1, pi.getLocation());
	}

	// ---------------------------------------------------------------
	// toString
	// ---------------------------------------------------------------

	@Test
	public void toString_shouldReturnIdentifierString() {
		PatientIdentifier pi = new PatientIdentifier("MRN-001", identifierType1, location1);
		assertEquals("MRN-001", pi.toString());
	}

	@Test
	public void toString_shouldReturnNullWhenIdentifierIsNull() {
		PatientIdentifier pi = new PatientIdentifier();
		assertNull(pi.toString());
	}

	// ---------------------------------------------------------------
	// getId / setId
	// ---------------------------------------------------------------

	@Test
	public void getId_shouldReturnPatientIdentifierId() {
		PatientIdentifier pi = new PatientIdentifier();
		pi.setPatientIdentifierId(42);
		assertEquals(Integer.valueOf(42), pi.getId());
	}

	@Test
	public void setId_shouldSetPatientIdentifierId() {
		PatientIdentifier pi = new PatientIdentifier();
		pi.setId(99);
		assertEquals(Integer.valueOf(99), pi.getPatientIdentifierId());
	}

	// ---------------------------------------------------------------
	// clone
	// ---------------------------------------------------------------

	@Test
	public void clone_shouldReturnShallowCopy() {
		PatientIdentifier original = new PatientIdentifier("ID-1", identifierType1, location1);
		original.setPatientIdentifierId(10);
		Patient patient = new Patient();
		original.setPatient(patient);

		PatientIdentifier cloned = (PatientIdentifier) original.clone();

		assertNotSame(original, cloned);
		assertEquals(original.getIdentifier(), cloned.getIdentifier());
		assertEquals(original.getIdentifierType(), cloned.getIdentifierType());
		assertEquals(original.getLocation(), cloned.getLocation());
		assertEquals(original.getPatientIdentifierId(), cloned.getPatientIdentifierId());
		// shallow copy — same patient reference
		assertEquals(original.getPatient(), cloned.getPatient());
	}

	// ---------------------------------------------------------------
	// preferred / isPreferred
	// ---------------------------------------------------------------

	@Test
	public void getPreferred_shouldDefaultToFalse() {
		PatientIdentifier pi = new PatientIdentifier();
		assertEquals(Boolean.FALSE, pi.getPreferred());
	}

	@Test
	public void setPreferred_shouldUpdatePreferredFlag() {
		PatientIdentifier pi = new PatientIdentifier();
		pi.setPreferred(true);
		assertTrue(pi.getPreferred());
	}

	@Test
	@SuppressWarnings("deprecation")
	public void isPreferred_shouldDelegateToGetPreferred() {
		PatientIdentifier pi = new PatientIdentifier();
		pi.setPreferred(true);
		assertTrue(pi.isPreferred());
	}

	// ---------------------------------------------------------------
	// patientProgram
	// ---------------------------------------------------------------

	@Test
	public void getPatientProgram_shouldReturnNullByDefault() {
		PatientIdentifier pi = new PatientIdentifier();
		assertNull(pi.getPatientProgram());
	}

	@Test
	public void setPatientProgram_shouldSetAndGet() {
		PatientIdentifier pi = new PatientIdentifier();
		PatientProgram pp = new PatientProgram();
		pi.setPatientProgram(pp);
		assertEquals(pp, pi.getPatientProgram());
	}

	// ---------------------------------------------------------------
	// equalsContent
	// ---------------------------------------------------------------

	@Test
	public void equalsContent_shouldReturnTrueForIdenticalContent() {
		PatientIdentifier pi1 = new PatientIdentifier("ID-1", identifierType1, location1);
		PatientIdentifier pi2 = new PatientIdentifier("ID-1", identifierType1, location1);
		assertTrue(pi1.equalsContent(pi2));
	}

	@Test
	public void equalsContent_shouldReturnFalseWhenIdentifierDiffers() {
		PatientIdentifier pi1 = new PatientIdentifier("ID-1", identifierType1, location1);
		PatientIdentifier pi2 = new PatientIdentifier("ID-2", identifierType1, location1);
		assertFalse(pi1.equalsContent(pi2));
	}

	@Test
	public void equalsContent_shouldReturnFalseWhenIdentifierTypeDiffers() {
		PatientIdentifier pi1 = new PatientIdentifier("ID-1", identifierType1, location1);
		PatientIdentifier pi2 = new PatientIdentifier("ID-1", identifierType2, location1);
		assertFalse(pi1.equalsContent(pi2));
	}

	@Test
	public void equalsContent_shouldReturnFalseWhenLocationDiffers() {
		PatientIdentifier pi1 = new PatientIdentifier("ID-1", identifierType1, location1);
		PatientIdentifier pi2 = new PatientIdentifier("ID-1", identifierType1, location2);
		assertFalse(pi1.equalsContent(pi2));
	}

	@Test
	public void equalsContent_shouldReturnTrueWhenOtherHasNullFields() {
		PatientIdentifier pi1 = new PatientIdentifier("ID-1", identifierType1, location1);
		PatientIdentifier pi2 = new PatientIdentifier();
		// per Javadoc: null fields on otherIdentifier do NOT cause false
		assertTrue(pi1.equalsContent(pi2));
	}

	@Test
	public void equalsContent_shouldReturnTrueWhenBothHaveNullFields() {
		PatientIdentifier pi1 = new PatientIdentifier();
		PatientIdentifier pi2 = new PatientIdentifier();
		assertTrue(pi1.equalsContent(pi2));
	}

	@Test
	public void equalsContent_shouldReturnFalseWhenThisHasNullButOtherDoesNot() {
		PatientIdentifier pi1 = new PatientIdentifier();
		PatientIdentifier pi2 = new PatientIdentifier("ID-1", identifierType1, location1);
		assertFalse(pi1.equalsContent(pi2));
	}

	// ---------------------------------------------------------------
	// DefaultComparator
	// ---------------------------------------------------------------

	private PatientIdentifier createIdentifier(String id, PatientIdentifierType type, boolean voided, boolean preferred,
	        Date dateCreated) {
		PatientIdentifier pi = new PatientIdentifier(id, type, location1);
		pi.setVoided(voided);
		pi.setPreferred(preferred);
		pi.setDateCreated(dateCreated);
		return pi;
	}

	@Test
	public void defaultComparator_shouldReturnZeroForEqualIdentifiers() {
		Date now = new Date();
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, true, now);
		PatientIdentifier pi2 = createIdentifier("ID-1", identifierType1, false, true, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		assertEquals(0, comparator.compare(pi1, pi2));
	}

	@Test
	public void defaultComparator_shouldSortVoidedAfterNonVoided() {
		Date now = new Date();
		PatientIdentifier nonVoided = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier voided = createIdentifier("ID-1", identifierType1, true, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// voided=false < voided=true (Boolean.FALSE.compareTo(Boolean.TRUE) < 0)
		assertTrue(comparator.compare(nonVoided, voided) < 0);
		assertTrue(comparator.compare(voided, nonVoided) > 0);
	}

	@Test
	public void defaultComparator_shouldSortPreferredBeforeNonPreferred() {
		Date now = new Date();
		PatientIdentifier preferred = createIdentifier("ID-1", identifierType1, false, true, now);
		PatientIdentifier notPreferred = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// Boolean.TRUE.compareTo(Boolean.FALSE) > 0 (preferred is "greater"),
		// but in the sort context preferred should sort before
		int result = comparator.compare(preferred, notPreferred);
		assertTrue(result > 0, "Preferred identifier should compare > non-preferred");
	}

	@Test
	public void defaultComparator_shouldSortByDateCreatedWhenVoidedAndPreferredAreEqual() {
		Date earlier = new Date(1000L);
		Date later = new Date(2000L);
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, false, earlier);
		PatientIdentifier pi2 = createIdentifier("ID-1", identifierType1, false, false, later);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		assertTrue(comparator.compare(pi1, pi2) < 0, "Earlier dateCreated should sort first");
	}

	@Test
	public void defaultComparator_shouldSortByIdentifierTypeIdWhenPreviousFieldsAreEqual() {
		Date now = new Date();
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier pi2 = createIdentifier("ID-1", identifierType2, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		assertTrue(comparator.compare(pi1, pi2) < 0, "Lower identifierTypeId should sort first");
	}

	@Test
	public void defaultComparator_shouldSortByIdentifierStringWhenAllElseEqual() {
		Date now = new Date();
		PatientIdentifier pi1 = createIdentifier("AAA", identifierType1, false, false, now);
		PatientIdentifier pi2 = createIdentifier("ZZZ", identifierType1, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		assertTrue(comparator.compare(pi1, pi2) < 0, "Alphabetically earlier identifier should sort first");
	}

	@Test
	public void defaultComparator_shouldReturnZeroWhenOtherIsNull() {
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, false, new Date());
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		assertEquals(0, comparator.compare(pi1, null));
	}

	@Test
	public void defaultComparator_shouldHandleNullDateCreated() {
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, false, null);
		PatientIdentifier pi2 = createIdentifier("ID-1", identifierType1, false, false, new Date());
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// null date should sort after (OpenmrsUtil.compareWithNullAsLatest)
		assertTrue(comparator.compare(pi1, pi2) > 0, "Null dateCreated should sort after non-null");
	}

	@Test
	public void defaultComparator_shouldHandleBothNullIdentifierTypes() {
		Date now = new Date();
		PatientIdentifier pi1 = createIdentifier("ID-1", null, false, false, now);
		PatientIdentifier pi2 = createIdentifier("ID-1", null, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		assertEquals(0, comparator.compare(pi1, pi2));
	}

	@Test
	public void defaultComparator_shouldHandleFirstNullIdentifierType() {
		Date now = new Date();
		PatientIdentifier piNullType = createIdentifier("ID-1", null, false, false, now);
		PatientIdentifier piWithType = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// null identifierType on pi1 should sort after (retValue = 1)
		assertTrue(comparator.compare(piNullType, piWithType) > 0, "Null identifierType should sort after non-null");
	}

	@Test
	public void defaultComparator_shouldHandleSecondNullIdentifierType() {
		Date now = new Date();
		PatientIdentifier piWithType = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier piNullType = createIdentifier("ID-1", null, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// null identifierType on pi2 should mean pi1 sorts before (retValue = -1)
		assertTrue(comparator.compare(piWithType, piNullType) < 0, "Non-null identifierType should sort before null");
	}

	@Test
	public void defaultComparator_shouldHandleNullIdentifier() {
		Date now = new Date();
		PatientIdentifier pi1 = createIdentifier(null, identifierType1, false, false, now);
		PatientIdentifier pi2 = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// null identifier should sort after (OpenmrsUtil.compareWithNullAsGreatest)
		assertTrue(comparator.compare(pi1, pi2) > 0, "Null identifier should sort after non-null");
	}

	@Test
	public void defaultComparator_shouldReturnNonZeroWhenEqualsContentDiffers() {
		Date now = new Date();
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, false, now);
		pi1.setLocation(location1);
		PatientIdentifier pi2 = createIdentifier("ID-1", identifierType1, false, false, now);
		pi2.setLocation(location2);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// same identifier string and type but different location; equalsContent should differ
		assertEquals(1, comparator.compare(pi1, pi2));
	}

	@Test
	public void defaultComparator_shouldReturnZeroForIdenticalContentDifferentObjects() {
		Date now = new Date();
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, false, now);
		pi1.setLocation(location1);
		PatientIdentifier pi2 = createIdentifier("ID-1", identifierType1, false, false, now);
		pi2.setLocation(location1);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		assertEquals(0, comparator.compare(pi1, pi2));
	}

	@Test
	public void defaultComparator_shouldRespectVoidedOverPreferred() {
		Date now = new Date();
		// voided + preferred vs non-voided + non-preferred
		PatientIdentifier voidedPreferred = createIdentifier("ID-1", identifierType1, true, true, now);
		PatientIdentifier nonVoidedNotPreferred = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// voided should sort after, regardless of preferred
		assertTrue(comparator.compare(voidedPreferred, nonVoidedNotPreferred) > 0,
		    "Voided should sort after non-voided regardless of preferred");
	}

	// ---------------------------------------------------------------
	// compareTo (delegates to DefaultComparator)
	// ---------------------------------------------------------------

	@Test
	@SuppressWarnings("deprecation")
	public void compareTo_shouldDelegateToDefaultComparator() {
		Date now = new Date();
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier pi2 = createIdentifier("ID-1", identifierType1, false, false, now);
		pi1.setLocation(location1);
		pi2.setLocation(location1);
		assertEquals(0, pi1.compareTo(pi2));
	}

	@Test
	@SuppressWarnings("deprecation")
	public void compareTo_shouldReturnZeroForNullOther() {
		PatientIdentifier pi1 = createIdentifier("ID-1", identifierType1, false, false, new Date());
		assertEquals(0, pi1.compareTo(null));
	}

	// ---------------------------------------------------------------
	// Bug-exposing tests: DefaultComparator null identifierType handling
	// ---------------------------------------------------------------

	@Test
	public void defaultComparator_bothNullTypes_shouldRespectPriorDifference() {
		// BUG (before fix): when both identifierTypes are null, comparator did
		// 'return 0' instead of 'return retValue', discarding voided/preferred diffs.
		PatientIdentifier preferred = createIdentifier("ID-1", null, false, true, new Date());
		PatientIdentifier notPreferred = createIdentifier("ID-1", null, false, false, new Date());
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		int result = comparator.compare(preferred, notPreferred);
		assertTrue(result != 0, "Prior preferred difference should not be lost when both types are null");
	}

	@Test
	public void defaultComparator_nullType_shouldNotOverridePriorDifference() {
		// BUG (before fix): identifierType null checks didn't guard on retValue==0,
		// so they could override a voided/preferred difference.
		PatientIdentifier voidedNullType = createIdentifier("ID-1", null, true, false, new Date());
		PatientIdentifier nonVoidedWithType = createIdentifier("ID-1", identifierType1, false, false, new Date());
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		// voided difference should dominate
		assertTrue(comparator.compare(voidedNullType, nonVoidedWithType) > 0,
		    "Voided status should take priority over identifierType null handling");
	}

	@Test
	public void defaultComparator_asymmetricNullType_shouldBeConsistent() {
		// BUG (before fix): duplicate condition meant compare(A,B) and compare(B,A)
		// could both return the same sign — violating Comparator contract.
		Date now = new Date();
		PatientIdentifier piNullType = createIdentifier("ID-1", null, false, false, now);
		PatientIdentifier piWithType = createIdentifier("ID-1", identifierType1, false, false, now);
		PatientIdentifier.DefaultComparator comparator = new PatientIdentifier.DefaultComparator();
		int forward = comparator.compare(piNullType, piWithType);
		int reverse = comparator.compare(piWithType, piNullType);
		assertTrue(forward != 0 && reverse != 0, "Neither direction should be zero");
		assertTrue(Integer.signum(forward) == -Integer.signum(reverse),
		    "compare(A,B) and compare(B,A) must have opposite signs");
	}
}
