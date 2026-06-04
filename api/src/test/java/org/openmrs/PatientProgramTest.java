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

import java.lang.reflect.Method;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PatientProgramTest {

	private Date date = new Date();

	private Date earlierDate = new Date(date.getTime() - 10000);

	private Date laterDate = new Date(date.getTime() + 10000);

	// -----------------------------------------------------------------------
	// copy / copyHelper
	// -----------------------------------------------------------------------

	@Test
	public void copy_shouldCopyDateCompleted() {
		PatientProgram original = new PatientProgram();
		original.setDateEnrolled(earlierDate);
		original.setDateCompleted(date);

		PatientProgram copy = original.copy();

		assertEquals(date, copy.getDateCompleted());
	}

	@Test
	public void copy_shouldCopyDateEnrolled() {
		PatientProgram original = new PatientProgram();
		original.setDateEnrolled(earlierDate);

		PatientProgram copy = original.copy();

		assertEquals(earlierDate, copy.getDateEnrolled());
	}

	@Test
	public void copy_shouldCopyPatientAndProgram() {
		PatientProgram original = new PatientProgram();
		Patient patient = new Patient(1);
		Program program = new Program(2);
		original.setPatient(patient);
		original.setProgram(program);

		PatientProgram copy = original.copy();

		assertEquals(patient, copy.getPatient());
		assertEquals(program, copy.getProgram());
	}

	@Test
	public void copy_shouldCopyLocation() {
		PatientProgram original = new PatientProgram();
		Location loc = new Location();
		loc.setName("Test Location");
		original.setLocation(loc);

		PatientProgram copy = original.copy();

		assertEquals(loc, copy.getLocation());
	}

	@Test
	public void copy_shouldDeepCopyStates() {
		PatientProgram original = new PatientProgram();
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState workflowState = new ProgramWorkflowState();
		workflowState.setProgramWorkflow(workflow);

		PatientState state = new PatientState();
		state.setStartDate(earlierDate);
		state.setEndDate(date);
		state.setState(workflowState);
		state.setPatientProgram(original);
		original.getStates().add(state);

		PatientProgram copy = original.copy();

		assertThat(copy.getStates(), hasSize(1));
		PatientState copiedState = copy.getStates().iterator().next();
		assertNotSame(state, copiedState);
		assertEquals(copy, copiedState.getPatientProgram());
		assertEquals(earlierDate, copiedState.getStartDate());
	}

	@Test
	public void copy_shouldNotCopyPatientProgramId() {
		PatientProgram original = new PatientProgram(42);

		PatientProgram copy = original.copy();

		assertNull(copy.getPatientProgramId());
	}

	@Test
	public void copy_shouldCopyVoidedMetadata() {
		PatientProgram original = new PatientProgram();
		original.setVoided(true);
		original.setVoidReason("test");
		original.setDateVoided(date);
		User voidedBy = new User();
		original.setVoidedBy(voidedBy);

		PatientProgram copy = original.copy();

		assertTrue(copy.getVoided());
		assertEquals("test", copy.getVoidReason());
		assertEquals(date, copy.getDateVoided());
		assertEquals(voidedBy, copy.getVoidedBy());
	}

	@Test
	public void copy_shouldHandleNullDateCompleted() {
		PatientProgram original = new PatientProgram();
		original.setDateEnrolled(earlierDate);

		PatientProgram copy = original.copy();

		assertNull(copy.getDateCompleted());
	}

	@Test
	public void copy_shouldHandleEmptyStates() {
		PatientProgram original = new PatientProgram();

		PatientProgram copy = original.copy();

		assertNotNull(copy.getStates());
		assertTrue(copy.getStates().isEmpty());
	}

	// -----------------------------------------------------------------------
	// getActive
	// -----------------------------------------------------------------------

	@Test
	public void getActive_shouldReturnTrueWhenEnrolledAndNotCompleted() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);

		assertTrue(program.getActive(date));
	}

	@Test
	public void getActive_shouldReturnFalseWhenCompletedBeforeDate() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);
		program.setDateCompleted(date);

		assertFalse(program.getActive(laterDate));
	}

	@Test
	public void getActive_shouldReturnTrueWhenCompletedAfterDate() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);
		program.setDateCompleted(laterDate);

		assertTrue(program.getActive(date));
	}

	@Test
	public void getActive_shouldReturnFalseWhenVoided() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);
		program.setVoided(true);

		assertFalse(program.getActive(date));
	}

	@Test
	public void getActive_shouldReturnTrueWhenDateEnrolledIsNull() {
		PatientProgram program = new PatientProgram();

		assertTrue(program.getActive(date));
	}

	@Test
	public void getActive_shouldReturnFalseWhenEnrolledAfterDate() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(laterDate);

		assertFalse(program.getActive(date));
	}

	@Test
	public void getActive_shouldUseCurrentDateWhenNullPassed() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);

		assertTrue(program.getActive(null));
	}

	// -----------------------------------------------------------------------
	// getPatientState
	// -----------------------------------------------------------------------

	@Test
	public void getPatientState_shouldReturnStateWithMatchingId() {
		PatientProgram program = new PatientProgram();
		PatientState state = new PatientState();
		state.setPatientStateId(42);
		ProgramWorkflowState wfState = new ProgramWorkflowState();
		wfState.setProgramWorkflow(new ProgramWorkflow());
		state.setState(wfState);
		program.getStates().add(state);

		assertEquals(state, program.getPatientState(42));
	}

	@Test
	public void getPatientState_shouldReturnNullWhenNoMatch() {
		PatientProgram program = new PatientProgram();

		assertNull(program.getPatientState(999));
	}

	// -----------------------------------------------------------------------
	// transitionToState
	// -----------------------------------------------------------------------

	@Test
	public void transitionToState_shouldCreateFirstState() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState workflowState = new ProgramWorkflowState();
		workflowState.setTerminal(false);
		workflowState.setProgramWorkflow(workflow);

		program.transitionToState(workflowState, date);

		assertThat(program.getStates(), hasSize(1));
		PatientState newState = program.getStates().iterator().next();
		assertEquals(workflowState, newState.getState());
		assertEquals(date, newState.getStartDate());
		assertNull(newState.getEndDate());
	}

	@Test
	public void transitionToState_shouldSetEndDateOfNewStateToProgramCompletionDateIfProgramCompleted() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);
		program.setDateCompleted(laterDate);
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState workflowState = new ProgramWorkflowState();
		workflowState.setTerminal(false);
		workflowState.setProgramWorkflow(workflow);

		program.transitionToState(workflowState, date);

		assertThat(program.getStates(), hasSize(1));
		assertEquals(laterDate, program.getStates().iterator().next().getEndDate());
	}

	@Test
	public void transitionToState_shouldSetEndDateOfNewStateToNullIfProgramNotCompleted() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState workflowState = new ProgramWorkflowState();
		workflowState.setTerminal(false);
		workflowState.setProgramWorkflow(workflow);

		program.transitionToState(workflowState, date);

		assertThat(program.getStates(), hasSize(1));
		assertNull(program.getStates().iterator().next().getEndDate());
	}

	@Test
	public void transitionToState_shouldSetDateCompletedWhenTerminalState() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(earlierDate);
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState workflowState = new ProgramWorkflowState();
		workflowState.setTerminal(true);
		workflowState.setProgramWorkflow(workflow);

		program.transitionToState(workflowState, date);

		assertEquals(date, program.getDateCompleted());
	}

	@Test
	public void transitionToState_shouldThrowWhenChangingFromNonNullStateWithoutDate() {
		PatientProgram program = new PatientProgram();
		ProgramWorkflow workflow = new ProgramWorkflow();

		ProgramWorkflowState state1 = new ProgramWorkflowState();
		state1.setTerminal(false);
		state1.setProgramWorkflow(workflow);
		program.transitionToState(state1, date);

		ProgramWorkflowState state2 = new ProgramWorkflowState();
		state2.setTerminal(false);
		state2.setProgramWorkflow(workflow);
		workflow.addState(state1);
		workflow.addState(state2);

		assertThrows(IllegalArgumentException.class, () -> program.transitionToState(state2, null));
	}

	// -----------------------------------------------------------------------
	// voidLastState
	// -----------------------------------------------------------------------

	@Test
	public void voidLastState_shouldVoidStateWithEndDateNullIfStartDatesEqual() {
		PatientProgram program = new PatientProgram();
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState workflowState = new ProgramWorkflowState();
		workflowState.setProgramWorkflow(workflow);

		Date startDate = new Date();

		PatientState state1 = new PatientState();
		state1.setStartDate(startDate);
		state1.setEndDate(null);
		state1.setState(workflowState);

		PatientState state2 = new PatientState();
		state2.setStartDate(startDate);
		state2.setEndDate(new Date());
		state2.setState(workflowState);

		program.getStates().add(state1);
		program.getStates().add(state2);
		state1.setPatientProgram(program);
		state2.setPatientProgram(program);

		program.voidLastState(workflow, new User(), new Date(), "");

		assertTrue(state1.isVoided());
		assertFalse(state2.isVoided());
		assertNull(state2.getEndDate());
	}

	@Test
	public void voidLastState_shouldVoidStateWithEndDateEqualToProgramCompletionDate() {
		PatientProgram program = new PatientProgram();
		program.setDateEnrolled(new Date());
		program.setDateCompleted(new Date());
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState workflowState = new ProgramWorkflowState();
		workflowState.setProgramWorkflow(workflow);

		Date startDate = new Date();

		PatientState state1 = new PatientState();
		state1.setStartDate(startDate);
		state1.setEndDate(null);
		state1.setState(workflowState);

		PatientState state2 = new PatientState();
		state2.setStartDate(startDate);
		state2.setEndDate(new Date());
		state2.setState(workflowState);

		program.getStates().add(state1);
		program.getStates().add(state2);
		state1.setPatientProgram(program);
		state2.setPatientProgram(program);

		program.voidLastState(workflow, new User(), new Date(), "");

		assertTrue(state1.isVoided());
		assertFalse(state2.isVoided());
		assertEquals(program.getDateCompleted(), state2.getEndDate());
	}

	@Test
	public void voidLastState_shouldDoNothingWhenNoStatesExist() {
		PatientProgram program = new PatientProgram();
		ProgramWorkflow workflow = new ProgramWorkflow();

		program.voidLastState(workflow, new User(), new Date(), "no states");

		assertTrue(program.getStates().isEmpty());
	}

	@Test
	public void voidLastState_shouldUseCurrentDateWhenVoidDateIsNull() {
		PatientProgram program = new PatientProgram();
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState workflowState = new ProgramWorkflowState();
		workflowState.setProgramWorkflow(workflow);

		PatientState state = new PatientState();
		state.setStartDate(earlierDate);
		state.setState(workflowState);
		state.setPatientProgram(program);
		program.getStates().add(state);

		program.voidLastState(workflow, new User(), null, "reason");

		assertTrue(state.isVoided());
		assertNotNull(state.getDateVoided());
	}

	// -----------------------------------------------------------------------
	// statesInWorkflow
	// -----------------------------------------------------------------------

	@Test
	public void statesInWorkflow_shouldReturnOnlyNonVoidedStates() {
		PatientProgram program = new PatientProgram();
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState wfState = new ProgramWorkflowState();
		wfState.setProgramWorkflow(workflow);

		PatientState active = new PatientState();
		active.setStartDate(earlierDate);
		active.setState(wfState);
		active.setVoided(false);

		PatientState voided = new PatientState();
		voided.setStartDate(date);
		voided.setState(wfState);
		voided.setVoided(true);

		program.getStates().add(active);
		program.getStates().add(voided);

		List<PatientState> result = program.statesInWorkflow(workflow, false);

		assertEquals(1, result.size());
		assertFalse(result.get(0).getVoided());
	}

	@Test
	public void statesInWorkflow_shouldReturnVoidedStatesWhenIncludeVoidedIsTrue() {
		PatientProgram program = new PatientProgram();
		ProgramWorkflow workflow = new ProgramWorkflow();
		ProgramWorkflowState wfState = new ProgramWorkflowState();
		wfState.setProgramWorkflow(workflow);

		PatientState active = new PatientState();
		active.setStartDate(earlierDate);
		active.setState(wfState);
		active.setVoided(false);

		PatientState voided = new PatientState();
		voided.setStartDate(date);
		voided.setState(wfState);
		voided.setVoided(true);

		program.getStates().add(active);
		program.getStates().add(voided);

		List<PatientState> result = program.statesInWorkflow(workflow, true);

		assertEquals(2, result.size());
	}

	// -----------------------------------------------------------------------
	// getSortedStates
	// -----------------------------------------------------------------------

	@Test
	public void getSortedStates_shouldReturnAllStatesEvenIfTwoHaveIdenticalStartAndEndDates() throws Exception {
		Method getSortedStates = PatientProgram.class.getDeclaredMethod("getSortedStates");
		getSortedStates.setAccessible(true);
		assertNotNull(getSortedStates);

		Set<PatientState> patientStates = new HashSet<>();
		PatientState patientState = new PatientState();
		patientState.setStartDate(date);
		patientState.setEndDate(laterDate);
		patientState.setVoided(false);
		patientStates.add(patientState);

		PatientState patientState2 = new PatientState();
		patientState2.setStartDate(date);
		patientState2.setEndDate(laterDate);
		patientState2.setVoided(false);
		patientStates.add(patientState2);

		PatientState patientState3 = new PatientState();
		patientState3.setStartDate(earlierDate);
		patientState3.setEndDate(date);
		patientState3.setVoided(false);
		patientStates.add(patientState3);

		PatientProgram program = new PatientProgram();
		program.setStates(patientStates);

		List<PatientState> sortedStates = (List<PatientState>) getSortedStates.invoke(program);

		assertEquals(3, sortedStates.size());
	}

	// -----------------------------------------------------------------------
	// getActiveAttributes / addAttribute
	// -----------------------------------------------------------------------

	@Test
	public void getActiveAttributes_shouldReturnOnlyNonVoidedAttributes() {
		PatientProgram program = new PatientProgram();

		PatientProgramAttribute active = new PatientProgramAttribute();
		active.setVoided(false);
		ProgramAttributeType attrType = new ProgramAttributeType();
		attrType.setName("test");
		active.setAttributeType(attrType);
		program.addAttribute(active);

		PatientProgramAttribute voided = new PatientProgramAttribute();
		voided.setVoided(true);
		voided.setAttributeType(attrType);
		program.addAttribute(voided);

		assertEquals(1, program.getActiveAttributes().size());
	}

	@Test
	public void addAttribute_shouldInitializeAttributeSetWhenNull() {
		PatientProgram program = new PatientProgram();
		program.setAttributes(null);

		PatientProgramAttribute attr = new PatientProgramAttribute();
		ProgramAttributeType attrType = new ProgramAttributeType();
		attrType.setName("test");
		attr.setAttributeType(attrType);

		program.addAttribute(attr);

		assertNotNull(program.getAttributes());
		assertEquals(1, program.getAttributes().size());
		assertEquals(program, attr.getPatientProgram());
	}
}
