package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.AssignmentRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.Summary;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.TaskRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.Term;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.repository.StudentRecordDao;
import com.smartcampus.campusIntellect.campus.service.StudentRecordService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementation of {@link StudentRecordService}.
 *
 * <p>Seven reads in one transaction, because the page asks all seven questions at once and the
 * tiles must agree with the tabs below them. A figure read a second later could disagree with
 * the one above it, and a reader cannot tell which of the two to believe.
 *
 * <p>Nothing is stored as a total. Where nothing has been recorded the figure is null and the
 * list is empty: a student whose course has not been examined has no mark, and saying nought
 * would read as a failure they did not earn.
 */
@Service("campusStudentRecordService")
public class StudentRecordServiceImpl implements StudentRecordService {

    private static final Logger logger = LogManager.getLogger(StudentRecordServiceImpl.class);

    private static final String NOT_FOUND = "No student with id %s at this institute.";
    private static final String READ_FAILED = "The student's record could not be read.";

    /** Where a task is finished, as far as anybody still owing it is concerned. */
    private static final List<String> CLOSED_TASKS = List.of("DONE", "CANCELLED");

    /** A submission in one of these states is not work the student still owes. */
    private static final List<String> HANDED_IN = List.of("SUBMITTED", "GRADED", "EXEMPTED");

    private final StudentRecordDao records;
    private final CoreUserIntegrationService coreUsers;

    public StudentRecordServiceImpl(StudentRecordDao records, CoreUserIntegrationService coreUsers) {
        this.records = records;
        this.coreUsers = coreUsers;
    }

    @Override
    @Transactional(readOnly = true)
    public StudentRecordResponse forStudent(String studentPublicId) {
        logger.info("Inside StudentRecordServiceImpl method forStudent for {}", studentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long customerId = caller.getInstituteId();

            Long[] student = records.studentFor(customerId, studentPublicId);
            if (student == null) {
                throw new ResourceNotFoundException(String.format(NOT_FOUND, studentPublicId));
            }

            return assemble(studentPublicId, customerId, student[0], student[1]);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the record of student {}", studentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /**
     * Puts the seven reads together.
     *
     * @param publicId   the student, for the response
     * @param customerId the institute, from the caller's token
     * @param studentId  their row id, for scoping the reads
     * @param coreUserId their campus-core user, which may be null
     */
    private StudentRecordResponse assemble(String publicId, Long customerId,
                                           Long studentId, Long coreUserId) {
        StudentRecordResponse response = new StudentRecordResponse();
        response.setStudentPublicId(publicId);

        response.setTerms(records.termsFor(customerId, studentId));
        response.setCourses(records.coursesFor(customerId, studentId));
        response.setExams(records.examsFor(customerId, studentId));
        response.setAttendanceByMonth(records.attendanceByMonth(customerId, studentId));
        response.setAssignments(records.assignmentsFor(customerId, studentId));

        /* A student with no account has no tasks. That is none, not a failure. */
        response.setTasks(coreUserId == null
                ? List.of()
                : records.tasksFor(customerId, coreUserId));

        response.setSummary(summaryOf(customerId, studentId, response));
        logger.debug("Read {} course(s) and {} mark(s) for student {}",
                response.getCourses().size(), response.getExams().size(), publicId);
        return response;
    }

    /** The figures the tiles show, from the rows already read plus two aggregates. */
    private Summary summaryOf(Long customerId, Long studentId, StudentRecordResponse response) {
        Summary summary = new Summary();

        long[] attendance = records.attendanceTotals(customerId, studentId);
        summary.setClassesHeld(attendance[0]);
        summary.setClassesAttended(attendance[1]);
        summary.setAttendancePercentage(attendance[0] == 0
                ? null
                : round(attendance[1] * 100.0 / attendance[0]));

        applyResults(records.resultTotals(customerId, studentId), summary);

        summary.setCoursesRegistered(response.getCourses().stream()
                .filter(course -> !"DROPPED".equals(course.getRegistrationStatus()))
                .count());

        summary.setBacklogCount(backlogsOf(response.getTerms()));
        applyAssignments(response.getAssignments(), summary);
        applyTasks(response.getTasks(), summary);
        return summary;
    }

    /**
     * The published results, as the tiles read them.
     *
     * <p>The grade point average is credit-weighted over the results that carry a grade point,
     * because a four-credit course and a one-credit course did not cost the same to pass.
     */
    private void applyResults(Object[] totals, Summary summary) {
        long results = asLong(totals[0]);
        summary.setResultsCounted(results);
        summary.setCoursesPassed(asLong(totals[1]));
        summary.setCoursesFailed(asLong(totals[2]));
        summary.setPerformancePercentage(totals[3] == null ? null : round(asDouble(totals[3])));

        double gradedCredits = asDouble(totals[5]);
        summary.setGradePointAverage(gradedCredits == 0
                ? null
                : round(asDouble(totals[4]) / gradedCredits, 2));

        summary.setCreditsRegistered(round(asDouble(totals[6])));
        summary.setCreditsEarned(round(asDouble(totals[7])));
    }

    /**
     * Backlogs as the latest term enrolment records them.
     *
     * <p>The most recent term, not the sum of every term: a backlog cleared in the second
     * semester was still counted in the first, and adding them would count it twice.
     */
    private long backlogsOf(List<Term> terms) {
        for (Term term : terms) {
            if (term.getBacklogCount() != null) {
                return term.getBacklogCount();
            }
        }
        return 0L;
    }

    private void applyAssignments(List<AssignmentRow> assignments, Summary summary) {
        long pending = 0;
        long graded = 0;
        for (AssignmentRow assignment : assignments) {
            String status = assignment.getSubmissionStatus();
            if (status == null || !HANDED_IN.contains(status)) {
                pending++;
            }
            if ("GRADED".equals(status)) {
                graded++;
            }
        }
        summary.setAssignmentsPending(pending);
        summary.setAssignmentsGraded(graded);
    }

    private void applyTasks(List<TaskRow> tasks, Summary summary) {
        long open = 0;
        long done = 0;
        for (TaskRow task : tasks) {
            if (CLOSED_TASKS.contains(task.getStatus())) {
                done++;
            } else {
                open++;
            }
        }
        summary.setTasksOpen(open);
        summary.setTasksDone(done);
    }

    private long asLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private double asDouble(Object value) {
        return value == null ? 0d : ((Number) value).doubleValue();
    }

    /** One decimal place: these are read, not calculated with. */
    private double round(double value) {
        return round(value, 1);
    }

    private double round(double value, int places) {
        double factor = Math.pow(10, places);
        return Math.round(value * factor) / factor;
    }
}
