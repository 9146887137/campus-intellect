package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse.CourseOutcome;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse.Rating;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse.SessionSummary;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse.StarCount;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse.SubjectLoad;
import com.smartcampus.campusIntellect.campus.dto.StaffPerformanceResponse.WeeklyLoad;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * The figures behind one teacher's performance.
 *
 * <p>Native queries, because every one of them crosses tables no single entity in this service
 * owns: the timetable reaches a teacher through its slots, marks reach them through the exam
 * course and the offering, and attendance through the session. Mapping four more aggregates
 * into this module to render one screen would cost more than it explains.
 *
 * <p>Owned by {@code StaffPerformanceService}. Every query is scoped by {@code CUSTOMER_ID},
 * which is the institute from the caller's token and never anything a request supplied.
 */
@Repository("campusStaffPerformanceDao")
public class StaffPerformanceDao {

    /** Offerings that are still to come or under way. A finished one is not a current load. */
    private static final String CURRENT_OFFERINGS = "('PLANNED', 'RUNNING')";

    /**
     * The days a week is read in.
     *
     * <p>The timetable stores a day as an ISO-8601 number - 1 is Monday, 7 is Sunday - and this
     * list turns it back into a word at the edge. The number is the database's business; a
     * chart axis is the reader's.
     */
    private static final List<String> WEEK = List.of(
            "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY");

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Periods in front of a class, by day of the week.
     *
     * <p>Every day of the week comes back, including the ones with nothing on them: a chart
     * that silently drops Wednesday is a chart that cannot be read as a week. Only published
     * timetables count - a draft is a plan, not a commitment.
     *
     * <p>Minutes come from the institution's own period definitions rather than from an
     * assumed hour: a school running forty-minute periods and a university running sixty would
     * otherwise be charted as though their weeks were the same length. Where a slot's period
     * has no length recorded, the configured default stands in.
     *
     * @param customerId           the institute, from the caller's token
     * @param staffId              the member of staff
     * @param defaultPeriodMinutes how long to assume a period is when the definition says nothing
     * @return seven rows, Monday first
     */
    @SuppressWarnings("unchecked")
    public List<WeeklyLoad> weeklyLoadFor(Long customerId, Long staffId, int defaultPeriodMinutes) {
        Query query = entityManager.createNativeQuery(
                "SELECT s.DAY_OF_WEEK, COALESCE(SUM(s.DURATION_PERIODS), 0) AS periods,"
              + " COALESCE(SUM(s.DURATION_PERIODS"
              + "   * COALESCE(p.DURATION_MINUTES, :defaultMinutes)), 0) AS minutes"
              + " FROM TIMETABLE_SLOT s"
              + " JOIN TIMETABLE t ON t.ID = s.TIMETABLE_ID AND t.CUSTOMER_ID = s.CUSTOMER_ID"
              + " LEFT JOIN PERIOD_DEFINITION p ON p.ID = s.PERIOD_ID AND p.CUSTOMER_ID = s.CUSTOMER_ID"
              + " WHERE s.CUSTOMER_ID = :customerId AND s.STAFF_ID = :staffId"
              + "   AND s.IS_PUBLISHED = 1 AND t.STATUS = 'PUBLISHED'"
              + " GROUP BY s.DAY_OF_WEEK");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);
        query.setParameter("defaultMinutes", defaultPeriodMinutes);

        List<WeeklyLoad> week = emptyWeek();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            applyDay(week, asLong(row[0]), asLong(row[1]), asDouble(row[2]));
        }
        return week;
    }

    /**
     * What they teach, by course, with how many students are registered on it.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return one row per course they currently teach, busiest first
     */
    @SuppressWarnings("unchecked")
    public List<SubjectLoad> subjectsFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT c.CODE, c.TITLE,"
              + " COUNT(DISTINCT o.ID) AS offerings,"
              + " COALESCE(SUM(COALESCE(ot.WEEKLY_HOURS,"
              + "   c.THEORY_HOURS + c.TUTORIAL_HOURS + c.PRACTICAL_HOURS)), 0) AS hours,"
              + " (SELECT COUNT(*) FROM STUDENT_COURSE_REGISTRATION r"
              + "   WHERE r.CUSTOMER_ID = ot.CUSTOMER_ID"
              + "     AND r.OFFERING_ID IN (SELECT o2.ID FROM COURSE_OFFERING o2"
              + "       JOIN OFFERING_TEACHER ot2 ON ot2.OFFERING_ID = o2.ID"
              + "       WHERE ot2.STAFF_ID = ot.STAFF_ID AND o2.COURSE_ID = c.ID"
              + "         AND o2.STATUS IN " + CURRENT_OFFERINGS + ")) AS students"
              + " FROM OFFERING_TEACHER ot"
              + " JOIN COURSE_OFFERING o ON o.ID = ot.OFFERING_ID AND o.CUSTOMER_ID = ot.CUSTOMER_ID"
              + "   AND o.STATUS IN " + CURRENT_OFFERINGS
              + " JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " WHERE ot.CUSTOMER_ID = :customerId AND ot.STAFF_ID = :staffId"
              + "   AND (ot.VALID_TILL IS NULL OR ot.VALID_TILL >= CURDATE())"
              + " GROUP BY c.ID, c.CODE, c.TITLE, ot.CUSTOMER_ID, ot.STAFF_ID"
              + " ORDER BY hours DESC, c.CODE");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        List<SubjectLoad> subjects = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            subjects.add(toSubject(row));
        }
        return subjects;
    }

    /**
     * How the courses they taught did, by course.
     *
     * <p>Counts every mark recorded against an offering they are attached to, whichever term it
     * was in: a teacher's record is what their students have scored over time, not only this
     * term. A course with no marks yet comes back with none rather than with zero.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return one row per course, most-examined first
     */
    @SuppressWarnings("unchecked")
    public List<CourseOutcome> outcomesFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT c.CODE, c.TITLE, COUNT(m.ID) AS results,"
              + " SUM(CASE WHEN m.IS_PASS = 1 THEN 1 ELSE 0 END) AS passed,"
              + " AVG(m.PERCENTAGE) AS average"
              + " FROM OFFERING_TEACHER ot"
              + " JOIN COURSE_OFFERING o ON o.ID = ot.OFFERING_ID AND o.CUSTOMER_ID = ot.CUSTOMER_ID"
              + " JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " JOIN EXAM_COURSE ec ON ec.OFFERING_ID = o.ID AND ec.CUSTOMER_ID = o.CUSTOMER_ID"
              + " JOIN EXAM_MARK m ON m.EXAM_COURSE_ID = ec.ID AND m.CUSTOMER_ID = ec.CUSTOMER_ID"
              + " WHERE ot.CUSTOMER_ID = :customerId AND ot.STAFF_ID = :staffId"
              + " GROUP BY c.ID, c.CODE, c.TITLE"
              + " ORDER BY results DESC, c.CODE");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        List<CourseOutcome> outcomes = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            outcomes.add(toOutcome(row));
        }
        return outcomes;
    }

    /**
     * The classes they took, as the attendance register recorded them.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return the totals; all zero when they have taken no session
     */
    public SessionSummary sessionsFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT COUNT(*) AS sessions,"
              + " COALESCE(SUM(s.EXPECTED_COUNT), 0) AS expected,"
              + " COALESCE(SUM(s.PRESENT_COUNT), 0) AS present"
              + " FROM ATTENDANCE_SESSION s"
              + " WHERE s.CUSTOMER_ID = :customerId AND s.TAKEN_BY_STAFF_ID = :staffId"
              + "   AND s.STATUS <> 'CANCELLED'");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        Object[] row = (Object[]) query.getSingleResult();
        return toSessions(row);
    }

    /**
     * What students said about them, across every offering they taught.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return the averages and the count; the count is zero when nobody has answered
     */
    public Rating ratingFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT COUNT(*) AS responses, AVG(f.OVERALL_SCORE), AVG(f.TEACHING_SCORE),"
              + " AVG(f.CLARITY_SCORE), AVG(f.ENGAGEMENT_SCORE), AVG(f.FAIRNESS_SCORE),"
              + " AVG(f.AVAILABILITY_SCORE)"
              + " FROM OFFERING_FEEDBACK f"
              + " WHERE f.CUSTOMER_ID = :customerId AND f.STAFF_ID = :staffId");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        Object[] row = (Object[]) query.getSingleResult();
        Rating rating = toRating(row);
        rating.setDistribution(distributionFor(customerId, staffId));
        return rating;
    }

    /**
     * How many responses sat at each whole star.
     *
     * <p>All five stars come back whether or not anybody chose them, for the same reason every
     * day of the week does: a bar chart with gaps in the scale misleads.
     */
    @SuppressWarnings("unchecked")
    private List<StarCount> distributionFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT ROUND(f.OVERALL_SCORE) AS stars, COUNT(*) AS responses"
              + " FROM OFFERING_FEEDBACK f"
              + " WHERE f.CUSTOMER_ID = :customerId AND f.STAFF_ID = :staffId"
              + " GROUP BY ROUND(f.OVERALL_SCORE)");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        List<StarCount> distribution = emptyStars();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            applyStar(distribution, asLong(row[0]), asLong(row[1]));
        }
        return distribution;
    }

    /**
     * The offering behind a public id, but only if this person teaches it.
     *
     * <p>One question rather than two, because the answer "that offering exists but is not
     * theirs" and the answer "no such offering" should look the same to a caller: neither is
     * something they may act on.
     *
     * @param customerId       the institute, from the caller's token
     * @param offeringPublicId the offering the feedback names
     * @param staffId          the person being rated
     * @return the offering's database id, or null when it is not theirs
     */
    public Long offeringTaughtBy(Long customerId, String offeringPublicId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT o.ID FROM COURSE_OFFERING o"
              + " JOIN OFFERING_TEACHER ot ON ot.OFFERING_ID = o.ID AND ot.CUSTOMER_ID = o.CUSTOMER_ID"
              + " WHERE o.CUSTOMER_ID = :customerId AND o.PUBLIC_ID = :publicId"
              + "   AND ot.STAFF_ID = :staffId"
              + " LIMIT 1");

        query.setParameter("customerId", customerId);
        query.setParameter("publicId", offeringPublicId);
        query.setParameter("staffId", staffId);

        List<?> rows = query.getResultList();
        return rows.isEmpty() ? null : ((Number) rows.get(0)).longValue();
    }

    /**
     * The student behind a campus-core user, if they are registered on that offering.
     *
     * <p>What stops somebody rating teaching they did not attend. A member of staff, a parent
     * or a student of another course all come back as nothing.
     *
     * @param customerId the institute, from the caller's token
     * @param offeringId the offering being rated
     * @param coreUserId the signed-in person's campus-core id
     * @return their STUDENT.ID, or null when they are not registered on it
     */
    public Long registeredStudent(Long customerId, Long offeringId, Long coreUserId) {
        Query query = entityManager.createNativeQuery(
                "SELECT s.ID FROM STUDENT s"
              + " JOIN STUDENT_COURSE_REGISTRATION r ON r.STUDENT_ID = s.ID"
              + "   AND r.CUSTOMER_ID = s.CUSTOMER_ID"
              + " WHERE s.CUSTOMER_ID = :customerId AND s.USER_ID = :coreUserId"
              + "   AND r.OFFERING_ID = :offeringId"
              + " LIMIT 1");

        query.setParameter("customerId", customerId);
        query.setParameter("offeringId", offeringId);
        query.setParameter("coreUserId", coreUserId);

        List<?> rows = query.getResultList();
        return rows.isEmpty() ? null : ((Number) rows.get(0)).longValue();
    }

    // ---------------------------------------------------------------------
    // Shapes
    // ---------------------------------------------------------------------

    private List<WeeklyLoad> emptyWeek() {
        List<WeeklyLoad> week = new ArrayList<>(WEEK.size());
        for (String day : WEEK) {
            WeeklyLoad load = new WeeklyLoad();
            load.setDay(day);
            load.setPeriods(0);
            load.setHours(0);
            week.add(load);
        }
        return week;
    }

    /**
     * Puts one day's figures in the week.
     *
     * <p>{@code isoDay} is 1 for Monday through 7 for Sunday. Anything outside that is ignored
     * rather than guessed at: a slot with a day nobody recognises should not silently become
     * Monday.
     */
    private void applyDay(List<WeeklyLoad> week, long isoDay, long periods, double minutes) {
        if (isoDay < 1 || isoDay > WEEK.size()) {
            return;
        }
        WeeklyLoad load = week.get((int) isoDay - 1);
        load.setPeriods(periods);
        load.setHours(round(minutes / 60.0));
    }

    private List<StarCount> emptyStars() {
        List<StarCount> stars = new ArrayList<>(5);
        for (int star = 1; star <= 5; star++) {
            StarCount count = new StarCount();
            count.setStars(star);
            count.setResponses(0);
            stars.add(count);
        }
        return stars;
    }

    private void applyStar(List<StarCount> distribution, long star, long responses) {
        if (star < 1 || star > 5) {
            return;
        }
        distribution.get((int) star - 1).setResponses(responses);
    }

    private SubjectLoad toSubject(Object[] row) {
        SubjectLoad subject = new SubjectLoad();
        subject.setCourseCode(text(row[0]));
        subject.setCourseTitle(text(row[1]));
        subject.setOfferings(asLong(row[2]));
        subject.setHoursPerWeek(round(asDouble(row[3])));
        subject.setStudents(asLong(row[4]));
        return subject;
    }

    private CourseOutcome toOutcome(Object[] row) {
        CourseOutcome outcome = new CourseOutcome();
        outcome.setCourseCode(text(row[0]));
        outcome.setCourseTitle(text(row[1]));

        long results = asLong(row[2]);
        outcome.setResults(results);
        outcome.setPassPercentage(results == 0 ? null : round(asLong(row[3]) * 100.0 / results));
        outcome.setAveragePercentage(row[4] == null ? null : round(asDouble(row[4])));
        return outcome;
    }

    private SessionSummary toSessions(Object[] row) {
        SessionSummary summary = new SessionSummary();
        summary.setSessionsTaken(asLong(row[0]));
        summary.setExpected(asLong(row[1]));
        summary.setPresent(asLong(row[2]));
        summary.setAttendancePercentage(summary.getExpected() == 0
                ? null
                : round(summary.getPresent() * 100.0 / summary.getExpected()));
        return summary;
    }

    private Rating toRating(Object[] row) {
        Rating rating = new Rating();
        rating.setResponses(asLong(row[0]));

        if (rating.getResponses() == 0) {
            return rating;
        }

        rating.setOverall(round(asDouble(row[1])));
        rating.setTeaching(round(asDouble(row[2])));
        rating.setClarity(round(asDouble(row[3])));
        rating.setEngagement(round(asDouble(row[4])));
        rating.setFairness(round(asDouble(row[5])));
        rating.setAvailability(round(asDouble(row[6])));
        return rating;
    }

    private String text(Object value) {
        return value == null ? null : value.toString();
    }

    private long asLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private double asDouble(Object value) {
        return value == null ? 0d : ((Number) value).doubleValue();
    }

    /** One decimal place: these are read, not calculated with. */
    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
