package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.AssignmentRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.CourseRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.TaskRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.Term;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.repository.StudentRecordDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link StudentRecordServiceImpl}.
 *
 * <p>What these pin down is the difference between "nothing recorded" and "nothing achieved".
 * A student whose course has not been examined has no mark, no grade point average and no
 * attendance figure; a page that showed them zero would be accusing them of failing.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentRecordServiceImplTest {

    private static final Long INSTITUTE_ID = 21L;
    private static final Long STUDENT_ID = 136L;
    private static final Long CORE_USER_ID = 111L;
    private static final String PUBLIC_ID = "stud00000000000000000001";

    private static final CallerContext CALLER = new CallerContext(108L, INSTITUTE_ID);

    @Mock
    private StudentRecordDao records;

    @Mock
    private CoreUserIntegrationService coreUsers;

    private StudentRecordServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StudentRecordServiceImpl(records, coreUsers);

        when(coreUsers.resolveCaller()).thenReturn(CALLER);
        when(records.studentFor(INSTITUTE_ID, PUBLIC_ID))
                .thenReturn(new Long[] { STUDENT_ID, CORE_USER_ID });

        when(records.termsFor(INSTITUTE_ID, STUDENT_ID)).thenReturn(List.of());
        when(records.coursesFor(INSTITUTE_ID, STUDENT_ID)).thenReturn(List.of());
        when(records.examsFor(INSTITUTE_ID, STUDENT_ID)).thenReturn(List.of());
        when(records.attendanceByMonth(INSTITUTE_ID, STUDENT_ID)).thenReturn(List.of());
        when(records.assignmentsFor(INSTITUTE_ID, STUDENT_ID)).thenReturn(List.of());
        when(records.tasksFor(INSTITUTE_ID, CORE_USER_ID)).thenReturn(List.of());
        when(records.attendanceTotals(INSTITUTE_ID, STUDENT_ID)).thenReturn(new long[] { 0, 0 });
        when(records.resultTotals(INSTITUTE_ID, STUDENT_ID)).thenReturn(noResults());
    }

    @Test
    @DisplayName("a student nobody has examined has no figures, not figures of zero")
    void emptyRecordSaysNothingRatherThanZero() {
        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getSummary().getAttendancePercentage()).isNull();
        assertThat(response.getSummary().getPerformancePercentage()).isNull();
        assertThat(response.getSummary().getGradePointAverage()).isNull();
        assertThat(response.getSummary().getResultsCounted()).isZero();
        assertThat(response.getCourses()).isEmpty();
    }

    @Test
    @DisplayName("attendance counts the register, and being late is being there")
    void attendanceIsTheShareOfClassesHeld() {
        when(records.attendanceTotals(INSTITUTE_ID, STUDENT_ID)).thenReturn(new long[] { 48, 36 });

        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getSummary().getClassesHeld()).isEqualTo(48);
        assertThat(response.getSummary().getClassesAttended()).isEqualTo(36);
        assertThat(response.getSummary().getAttendancePercentage()).isEqualTo(75.0);
    }

    @Test
    @DisplayName("the grade point average is weighted by credits, not by course count")
    void gradePointAverageIsCreditWeighted() {
        /* 9.0 over four credits and 7.0 over one: a plain mean would say 8.0. */
        when(records.resultTotals(INSTITUTE_ID, STUDENT_ID)).thenReturn(new Object[] {
                2L, 2L, 0L, 71.7, 43.0, 5.0, 5.0, 5.0,
        });

        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getSummary().getGradePointAverage()).isEqualTo(8.6);
        assertThat(response.getSummary().getPerformancePercentage()).isEqualTo(71.7);
        assertThat(response.getSummary().getCreditsEarned()).isEqualTo(5.0);
    }

    @Test
    @DisplayName("results with no grade point leave the average unsaid")
    void ungradedResultsHaveNoAverage() {
        when(records.resultTotals(INSTITUTE_ID, STUDENT_ID)).thenReturn(new Object[] {
                3L, 3L, 0L, 64.2, 0.0, 0.0, 11.0, 11.0,
        });

        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getSummary().getGradePointAverage()).isNull();
        assertThat(response.getSummary().getPerformancePercentage()).isEqualTo(64.2);
    }

    @Test
    @DisplayName("a dropped course is not one they are registered on")
    void droppedCoursesAreNotCountedAsRegistered() {
        when(records.coursesFor(INSTITUTE_ID, STUDENT_ID))
                .thenReturn(List.of(course("REGISTERED"), course("DROPPED"), course("REGISTERED")));

        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getSummary().getCoursesRegistered()).isEqualTo(2);
    }

    @Test
    @DisplayName("an assignment with no submission is one they still owe")
    void unsubmittedAssignmentsArePending() {
        when(records.assignmentsFor(INSTITUTE_ID, STUDENT_ID)).thenReturn(List.of(
                assignment(null), assignment("PENDING"), assignment("SUBMITTED"),
                assignment("GRADED")));

        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getSummary().getAssignmentsPending()).isEqualTo(2);
        assertThat(response.getSummary().getAssignmentsGraded()).isEqualTo(1);
    }

    @Test
    @DisplayName("a cancelled task is not still open")
    void closedTasksAreCountedAsDone() {
        when(records.tasksFor(INSTITUTE_ID, CORE_USER_ID)).thenReturn(List.of(
                task("OPEN"), task("IN_PROGRESS"), task("DONE"), task("CANCELLED")));

        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getSummary().getTasksOpen()).isEqualTo(2);
        assertThat(response.getSummary().getTasksDone()).isEqualTo(2);
    }

    @Test
    @DisplayName("backlogs come from the latest term, so a cleared one is not counted twice")
    void backlogsComeFromTheMostRecentTerm() {
        when(records.termsFor(INSTITUTE_ID, STUDENT_ID))
                .thenReturn(List.of(term(1L), term(3L)));

        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getSummary().getBacklogCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("a student with no account is read as having no tasks, not as an error")
    void studentWithoutAnAccountHasNoTasks() {
        when(records.studentFor(INSTITUTE_ID, PUBLIC_ID))
                .thenReturn(new Long[] { STUDENT_ID, null });

        StudentRecordResponse response = service.forStudent(PUBLIC_ID);

        assertThat(response.getTasks()).isEmpty();
        verify(records, never()).tasksFor(org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    @DisplayName("another institute's student is not found")
    void unknownStudentIsRefused() {
        when(records.studentFor(INSTITUTE_ID, PUBLIC_ID)).thenReturn(null);

        assertThatThrownBy(() -> service.forStudent(PUBLIC_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(PUBLIC_ID);
    }

    // ---- Rows -------------------------------------------------------------

    private Object[] noResults() {
        return new Object[] { 0L, 0L, 0L, null, 0.0, 0.0, 0.0, 0.0 };
    }

    private CourseRow course(String status) {
        CourseRow course = new CourseRow();
        course.setRegistrationStatus(status);
        return course;
    }

    private AssignmentRow assignment(String submissionStatus) {
        AssignmentRow assignment = new AssignmentRow();
        assignment.setSubmissionStatus(submissionStatus);
        return assignment;
    }

    private TaskRow task(String status) {
        TaskRow task = new TaskRow();
        task.setStatus(status);
        return task;
    }

    private Term term(long backlogs) {
        Term term = new Term();
        term.setBacklogCount(backlogs);
        return term;
    }
}
