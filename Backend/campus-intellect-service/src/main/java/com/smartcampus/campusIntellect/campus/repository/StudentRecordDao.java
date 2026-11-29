package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.AssignmentRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.CourseRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.ExamRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.MonthPoint;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.TaskRow;
import com.smartcampus.campusIntellect.campus.dto.StudentRecordResponse.Term;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The records behind one student's studies.
 *
 * <p>Native queries, because every one of them crosses tables this service does not own as
 * entities: attendance reaches a student through the session and the registration, marks reach
 * them through the examination course and the offering, and a task reaches them through
 * campus-core's user id. Mapping six more aggregates into this module to render one page would
 * cost more than it explains.
 *
 * <p>Owned by {@code StudentRecordService}. Every query is scoped by {@code CUSTOMER_ID}, which
 * is the institute from the caller's token and never anything a request supplied.
 */
@Repository("campusStudentRecordDao")
public class StudentRecordDao {

    /** Being late is being there. A register that counted it as an absence would be wrong. */
    private static final String ATTENDED = "('PRESENT', 'LATE')";

    /** A draft assignment is a teacher's note to themselves, not something a student owes. */
    private static final String SET_WORK = "('PUBLISHED', 'CLOSED', 'GRADED')";

    /** How many months of the register a trend is drawn over. */
    private static final int TREND_MONTHS = 12;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * The student behind a public identifier, as the two numbers the reads below need.
     *
     * <p>A native lookup rather than the student repository, which {@code StudentService} owns.
     * Nothing internal leaves this service: the ids are used to scope the queries and are not
     * part of any response.
     *
     * @param customerId the institute, from the caller's token
     * @param publicId   the identifier the API exposes
     * @return the student's row id and their campus-core user id, which may be null; or null
     *         when this institute has no such student
     */
    public Long[] studentFor(Long customerId, String publicId) {
        Query query = entityManager.createNativeQuery(
                "SELECT s.ID, s.USER_ID FROM STUDENT s"
              + " WHERE s.CUSTOMER_ID = :customerId AND s.PUBLIC_ID = :publicId");

        query.setParameter("customerId", customerId);
        query.setParameter("publicId", publicId);

        List<?> rows = query.getResultList();
        if (rows.isEmpty()) {
            return null;
        }
        Object[] row = (Object[]) rows.get(0);
        return new Long[] {
                ((Number) row[0]).longValue(),
                row[1] == null ? null : ((Number) row[1]).longValue(),
        };
    }

    /**
     * Classes the register expected them at, and the ones they were there for.
     *
     * @param customerId the institute, from the caller's token
     * @param studentId  the student
     * @return two figures, held first; both zero when no class has been registered
     */
    public long[] attendanceTotals(Long customerId, Long studentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT COUNT(*) AS held,"
              + " SUM(CASE WHEN r.ATTENDANCE_STATUS IN " + ATTENDED + " THEN 1 ELSE 0 END) AS attended"
              + " FROM ATTENDANCE_RECORD r"
              + " WHERE r.CUSTOMER_ID = :customerId AND r.STUDENT_ID = :studentId");

        query.setParameter("customerId", customerId);
        query.setParameter("studentId", studentId);

        Object[] row = (Object[]) query.getSingleResult();
        return new long[] { asLong(row[0]), asLong(row[1]) };
    }

    /**
     * The published results, as the figures a reader wants from them.
     *
     * <p>The average is over percentages rather than over raw marks, because two courses marked
     * out of different totals cannot be averaged as marks without quietly weighting the one
     * marked out of more.
     *
     * @param customerId the institute, from the caller's token
     * @param studentId  the student
     * @return count, passed, failed, average percentage, grade-point average, credits
     *         registered, credits earned - in that order, with nulls where nothing is recorded
     */
    public Object[] resultTotals(Long customerId, Long studentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT COUNT(*) AS results,"
              + " SUM(CASE WHEN r.RESULT_STATUS = 'PASS' THEN 1 ELSE 0 END) AS passed,"
              + " SUM(CASE WHEN r.RESULT_STATUS = 'FAIL' THEN 1 ELSE 0 END) AS failed,"
              + " AVG(r.PERCENTAGE) AS average,"
              + " SUM(CASE WHEN r.GRADE_POINT IS NULL THEN 0 ELSE r.GRADE_POINT * r.CREDITS END)"
              + "   AS weightedPoints,"
              + " SUM(CASE WHEN r.GRADE_POINT IS NULL THEN 0 ELSE r.CREDITS END) AS gradedCredits,"
              + " COALESCE(SUM(r.CREDITS), 0) AS credits,"
              + " COALESCE(SUM(r.CREDITS_EARNED), 0) AS earned"
              + " FROM COURSE_RESULT r"
              + " WHERE r.CUSTOMER_ID = :customerId AND r.STUDENT_ID = :studentId");

        query.setParameter("customerId", customerId);
        query.setParameter("studentId", studentId);

        return (Object[]) query.getSingleResult();
    }

    /**
     * Each term they have been enrolled for.
     *
     * @param customerId the institute, from the caller's token
     * @param studentId  the student
     * @return one row per enrolment, most recent first
     */
    @SuppressWarnings("unchecked")
    public List<Term> termsFor(Long customerId, Long studentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT t.CODE, t.NAME, e.YEAR_OF_STUDY, e.STATUS, e.CREDITS_REGISTERED,"
              + " e.CREDITS_EARNED, e.SGPA, e.CGPA, e.ATTENDANCE_PERCENTAGE, e.BACKLOG_COUNT,"
              + " e.PROMOTION_STATUS, e.ROLL_NUMBER"
              + " FROM STUDENT_TERM_ENROLLMENT e"
              + " LEFT JOIN TERM t ON t.ID = e.TERM_ID AND t.CUSTOMER_ID = e.CUSTOMER_ID"
              + " WHERE e.CUSTOMER_ID = :customerId AND e.STUDENT_ID = :studentId"
              + " ORDER BY e.YEAR_OF_STUDY DESC, t.SEQUENCE_NO DESC, e.ID DESC");

        query.setParameter("customerId", customerId);
        query.setParameter("studentId", studentId);

        List<Term> terms = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            terms.add(toTerm(row));
        }
        return terms;
    }

    /**
     * Each course they registered on, with its attendance and its result.
     *
     * <p>Attendance is counted against the registration rather than against the student, so a
     * course they joined late shows the classes it held for them and not the classes the
     * institution held that term.
     *
     * @param customerId the institute, from the caller's token
     * @param studentId  the student
     * @return one row per registration, most recent term first
     */
    @SuppressWarnings("unchecked")
    public List<CourseRow> coursesFor(Long customerId, Long studentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT c.CODE, c.TITLE, t.NAME, r.CREDITS, r.STATUS,"
              + " (SELECT COUNT(*) FROM ATTENDANCE_RECORD a"
              + "   WHERE a.CUSTOMER_ID = r.CUSTOMER_ID AND a.REGISTRATION_ID = r.ID) AS held,"
              + " (SELECT COUNT(*) FROM ATTENDANCE_RECORD a"
              + "   WHERE a.CUSTOMER_ID = r.CUSTOMER_ID AND a.REGISTRATION_ID = r.ID"
              + "     AND a.ATTENDANCE_STATUS IN " + ATTENDED + ") AS attended,"
              + " cr.PERCENTAGE, cr.GRADE_CODE, cr.GRADE_POINT, cr.RESULT_STATUS,"
              + " cr.TOTAL_MARKS, cr.TOTAL_MAX"
              + " FROM STUDENT_COURSE_REGISTRATION r"
              + " JOIN COURSE_OFFERING o ON o.ID = r.OFFERING_ID AND o.CUSTOMER_ID = r.CUSTOMER_ID"
              + " JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " LEFT JOIN TERM t ON t.ID = o.TERM_ID AND t.CUSTOMER_ID = o.CUSTOMER_ID"
              + " LEFT JOIN COURSE_RESULT cr ON cr.REGISTRATION_ID = r.ID"
              + "   AND cr.CUSTOMER_ID = r.CUSTOMER_ID"
              + " WHERE r.CUSTOMER_ID = :customerId AND r.STUDENT_ID = :studentId"
              + " ORDER BY t.SEQUENCE_NO DESC, c.CODE");

        query.setParameter("customerId", customerId);
        query.setParameter("studentId", studentId);

        List<CourseRow> courses = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            courses.add(toCourse(row));
        }
        return courses;
    }

    /**
     * Each mark recorded against them in an examination.
     *
     * <p>The effective mark is what counts: a moderated paper is read at its moderated figure,
     * because that is the mark the institution stands behind.
     *
     * @param customerId the institute, from the caller's token
     * @param studentId  the student
     * @return one row per mark, most recent examination first
     */
    @SuppressWarnings("unchecked")
    public List<ExamRow> examsFor(Long customerId, Long studentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT x.NAME, x.EXAM_CATEGORY, c.CODE, c.TITLE, m.MAX_MARKS,"
              + " COALESCE(m.EFFECTIVE_MARKS, m.MODERATED_MARKS, m.MARKS_OBTAINED) AS marks,"
              + " m.PERCENTAGE, m.GRADE_CODE, m.IS_PASS, m.EVALUATED_AT"
              + " FROM EXAM_MARK m"
              + " JOIN EXAM_COURSE ec ON ec.ID = m.EXAM_COURSE_ID AND ec.CUSTOMER_ID = m.CUSTOMER_ID"
              + " JOIN EXAM x ON x.ID = ec.EXAM_ID AND x.CUSTOMER_ID = ec.CUSTOMER_ID"
              + " JOIN COURSE_OFFERING o ON o.ID = ec.OFFERING_ID AND o.CUSTOMER_ID = ec.CUSTOMER_ID"
              + " JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " WHERE m.CUSTOMER_ID = :customerId AND m.STUDENT_ID = :studentId"
              + " ORDER BY x.STARTS_ON DESC, c.CODE");

        query.setParameter("customerId", customerId);
        query.setParameter("studentId", studentId);

        List<ExamRow> exams = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            exams.add(toExam(row));
        }
        return exams;
    }

    /**
     * Attendance by calendar month.
     *
     * <p>Only the months the register actually holds. A gap means no class was recorded that
     * month, which is not the same as a month at nought per cent, and inventing the empty
     * months would draw a collapse that never happened.
     *
     * @param customerId the institute, from the caller's token
     * @param studentId  the student
     * @return one point per month, oldest first
     */
    @SuppressWarnings("unchecked")
    public List<MonthPoint> attendanceByMonth(Long customerId, Long studentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT DATE_FORMAT(s.SESSION_DATE, '%Y-%m') AS month, COUNT(*) AS held,"
              + " SUM(CASE WHEN r.ATTENDANCE_STATUS IN " + ATTENDED + " THEN 1 ELSE 0 END) AS attended"
              + " FROM ATTENDANCE_RECORD r"
              + " JOIN ATTENDANCE_SESSION s ON s.ID = r.SESSION_ID AND s.CUSTOMER_ID = r.CUSTOMER_ID"
              + " WHERE r.CUSTOMER_ID = :customerId AND r.STUDENT_ID = :studentId"
              + " GROUP BY month"
              + " ORDER BY month DESC"
              + " LIMIT " + TREND_MONTHS);

        query.setParameter("customerId", customerId);
        query.setParameter("studentId", studentId);

        List<MonthPoint> months = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            months.add(0, toMonth(row));
        }
        return months;
    }

    /**
     * Assignments set on the courses they registered on, with their own submission.
     *
     * <p>Left join, because an assignment they have not handed in is the one worth seeing. A
     * query that showed only submissions would hide exactly the row a reader is looking for.
     *
     * @param customerId the institute, from the caller's token
     * @param studentId  the student
     * @return one row per assignment, soonest due last
     */
    @SuppressWarnings("unchecked")
    public List<AssignmentRow> assignmentsFor(Long customerId, Long studentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT a.TITLE, a.ASSIGNMENT_TYPE, c.CODE, c.TITLE, a.MAX_MARKS, a.DUE_AT,"
              + " a.STATUS, s.STATUS, s.SUBMITTED_AT, s.IS_LATE, s.MARKS_OBTAINED, s.FEEDBACK"
              + " FROM STUDENT_COURSE_REGISTRATION r"
              + " JOIN ASSIGNMENT a ON a.OFFERING_ID = r.OFFERING_ID"
              + "   AND a.CUSTOMER_ID = r.CUSTOMER_ID AND a.STATUS IN " + SET_WORK
              + " JOIN COURSE_OFFERING o ON o.ID = r.OFFERING_ID AND o.CUSTOMER_ID = r.CUSTOMER_ID"
              + " JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " LEFT JOIN ASSIGNMENT_SUBMISSION s ON s.ASSIGNMENT_ID = a.ID"
              + "   AND s.REGISTRATION_ID = r.ID AND s.CUSTOMER_ID = a.CUSTOMER_ID"
              + " WHERE r.CUSTOMER_ID = :customerId AND r.STUDENT_ID = :studentId"
              + " ORDER BY a.DUE_AT DESC");

        query.setParameter("customerId", customerId);
        query.setParameter("studentId", studentId);

        List<AssignmentRow> assignments = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            assignments.add(toAssignment(row));
        }
        return assignments;
    }

    /**
     * Tasks assigned to them.
     *
     * <p>Keyed on the campus-core user, because a task is assigned to a person and not to a
     * student record. A student with no account has no tasks, and that is read as none rather
     * than as an error.
     *
     * @param customerId the institute, from the caller's token
     * @param coreUserId their campus-core user
     * @return one row per task, the unfinished ones first
     */
    @SuppressWarnings("unchecked")
    public List<TaskRow> tasksFor(Long customerId, Long coreUserId) {
        Query query = entityManager.createNativeQuery(
                "SELECT t.TITLE, t.TASK_TYPE, t.PRIORITY, t.STATUS, t.PROGRESS_PERCENT,"
              + " t.DUE_AT, t.COMPLETED_AT, ta.ASSIGNEE_ROLE"
              + " FROM TASK_ASSIGNEE ta"
              + " JOIN TASK t ON t.ID = ta.TASK_ID AND t.CUSTOMER_ID = ta.CUSTOMER_ID"
              + " WHERE ta.CUSTOMER_ID = :customerId AND ta.USER_ID = :coreUserId"
              + " ORDER BY CASE WHEN t.STATUS IN ('DONE', 'CANCELLED') THEN 1 ELSE 0 END,"
              + "   t.DUE_AT IS NULL, t.DUE_AT");

        query.setParameter("customerId", customerId);
        query.setParameter("coreUserId", coreUserId);

        List<TaskRow> tasks = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            tasks.add(toTask(row));
        }
        return tasks;
    }

    // ---------------------------------------------------------------------
    // Shapes
    // ---------------------------------------------------------------------

    private Term toTerm(Object[] row) {
        Term term = new Term();
        term.setTermCode(text(row[0]));
        term.setTermName(text(row[1]));
        term.setYearOfStudy(integer(row[2]));
        term.setStatus(text(row[3]));
        term.setCreditsRegistered(decimal(row[4]));
        term.setCreditsEarned(decimal(row[5]));
        term.setSgpa(decimal(row[6]));
        term.setCgpa(decimal(row[7]));
        term.setAttendancePercentage(decimal(row[8]));
        term.setBacklogCount(row[9] == null ? null : asLong(row[9]));
        term.setPromotionStatus(text(row[10]));
        term.setRollNumber(text(row[11]));
        return term;
    }

    private CourseRow toCourse(Object[] row) {
        CourseRow course = new CourseRow();
        course.setCourseCode(text(row[0]));
        course.setCourseTitle(text(row[1]));
        course.setTermName(text(row[2]));
        course.setCredits(decimal(row[3]));
        course.setRegistrationStatus(text(row[4]));

        long held = asLong(row[5]);
        course.setClassesHeld(held);
        course.setClassesAttended(asLong(row[6]));
        course.setAttendancePercentage(held == 0
                ? null
                : round(course.getClassesAttended() * 100.0 / held));

        course.setPercentage(decimal(row[7]));
        course.setGradeCode(text(row[8]));
        course.setGradePoint(decimal(row[9]));
        course.setResultStatus(text(row[10]));
        course.setTotalMarks(decimal(row[11]));
        course.setTotalMax(decimal(row[12]));
        return course;
    }

    private ExamRow toExam(Object[] row) {
        ExamRow exam = new ExamRow();
        exam.setExamName(text(row[0]));
        exam.setExamCategory(text(row[1]));
        exam.setCourseCode(text(row[2]));
        exam.setCourseTitle(text(row[3]));
        exam.setMaxMarks(decimal(row[4]));
        exam.setMarksObtained(decimal(row[5]));
        exam.setPercentage(decimal(row[6]));
        exam.setGradeCode(text(row[7]));
        exam.setPassed(flag(row[8]));
        exam.setEvaluatedAt(moment(row[9]));
        return exam;
    }

    private MonthPoint toMonth(Object[] row) {
        MonthPoint point = new MonthPoint();
        point.setMonth(text(row[0]));

        long held = asLong(row[1]);
        point.setHeld(held);
        point.setAttended(asLong(row[2]));
        point.setPercentage(held == 0 ? null : round(point.getAttended() * 100.0 / held));
        return point;
    }

    private AssignmentRow toAssignment(Object[] row) {
        AssignmentRow assignment = new AssignmentRow();
        assignment.setTitle(text(row[0]));
        assignment.setAssignmentType(text(row[1]));
        assignment.setCourseCode(text(row[2]));
        assignment.setCourseTitle(text(row[3]));
        assignment.setMaxMarks(decimal(row[4]));
        assignment.setDueAt(moment(row[5]));
        assignment.setAssignmentStatus(text(row[6]));
        assignment.setSubmissionStatus(text(row[7]));
        assignment.setSubmittedAt(moment(row[8]));
        assignment.setLate(flag(row[9]));
        assignment.setMarksObtained(decimal(row[10]));
        assignment.setFeedback(text(row[11]));
        return assignment;
    }

    private TaskRow toTask(Object[] row) {
        TaskRow task = new TaskRow();
        task.setTitle(text(row[0]));
        task.setTaskType(text(row[1]));
        task.setPriority(text(row[2]));
        task.setStatus(text(row[3]));
        task.setProgressPercent(integer(row[4]));
        task.setDueAt(moment(row[5]));
        task.setCompletedAt(moment(row[6]));
        task.setAssigneeRole(text(row[7]));
        return task;
    }

    private String text(Object value) {
        return value == null ? null : value.toString();
    }

    private long asLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private Integer integer(Object value) {
        return value == null ? null : ((Number) value).intValue();
    }

    /** A figure the database holds as a decimal, kept null where it is null. */
    private Double decimal(Object value) {
        return value == null ? null : ((Number) value).doubleValue();
    }

    /**
     * A boolean column, kept null where the column is null.
     *
     * <p>Both shapes, because a driver decides for itself: MySQL hands back a
     * {@code Boolean} for a {@code BIT(1)} and a {@code Number} for a
     * {@code TINYINT(1)}, and which one arrives depends on the column rather
     * than on anything this code can see.
     */
    private Boolean flag(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean decided) {
            return decided;
        }
        return value instanceof Number number ? number.intValue() != 0 : null;
    }

    private LocalDateTime moment(Object value) {
        if (value instanceof Timestamp stamp) {
            return stamp.toLocalDateTime();
        }
        return value instanceof LocalDateTime moment ? moment : null;
    }

    /** One decimal place: these are read, not calculated with. */
    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
