package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.dto.ExamPerformanceResponse.CoursePerformance;
import com.smartcampus.campusIntellect.campus.dto.ExamPerformanceResponse.GradeCount;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads published results for a department.
 *
 * <p>Native queries over an {@link EntityManager} rather than a Spring Data repository, and
 * deliberately so: these are aggregates across three tables that no entity owns as a whole -
 * results joined to courses to reach the department - and expressing them as a specification
 * would mean mapping entities this service has no other use for.
 *
 * <p>Owned by {@code ExamPerformanceService}. Every query is scoped by {@code CUSTOMER_ID}, so
 * no result of another institute can be counted into these figures.
 */
@Repository("campusExamResultDao")
public class ExamResultDao {

    /** Results that have been published. A draft mark is not a result anyone should be shown. */
    private static final String PUBLISHED = " AND cr.PUBLISHED_AT IS NOT NULL ";

    private static final String DEPARTMENT_SCOPE =
            " FROM COURSE_RESULT cr JOIN COURSE c ON c.ID = cr.COURSE_ID "
          + " WHERE cr.CUSTOMER_ID = :customerId AND c.DEPARTMENT_ID = :departmentId "
          + " AND c.DELETED_AT IS NULL " + PUBLISHED;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Totals for a department: how many results, how many passed, how many failed, and the mean.
     *
     * @param customerId   the institute, from the caller's token
     * @param departmentId the department
     * @return one row: results, passed, failed, average percentage
     */
    public Object[] summary(Long customerId, Long departmentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT COUNT(*),"
              + " SUM(CASE WHEN cr.RESULT_STATUS = 'PASS' THEN 1 ELSE 0 END),"
              + " SUM(CASE WHEN cr.RESULT_STATUS = 'FAIL' THEN 1 ELSE 0 END),"
              + " AVG(cr.PERCENTAGE)"
              + DEPARTMENT_SCOPE);

        query.setParameter("customerId", customerId);
        query.setParameter("departmentId", departmentId);

        return (Object[]) query.getSingleResult();
    }

    /**
     * How many results carry each grade, commonest first.
     *
     * @param customerId   the institute
     * @param departmentId the department
     * @return the grades, which may be empty
     */
    @SuppressWarnings("unchecked")
    public List<GradeCount> gradeDistribution(Long customerId, Long departmentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT cr.GRADE_CODE, COUNT(*) AS total"
              + DEPARTMENT_SCOPE
              + " AND cr.GRADE_CODE IS NOT NULL"
              + " GROUP BY cr.GRADE_CODE ORDER BY total DESC");

        query.setParameter("customerId", customerId);
        query.setParameter("departmentId", departmentId);

        List<GradeCount> grades = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            GradeCount grade = new GradeCount();
            grade.setGradeCode((String) row[0]);
            grade.setCount(toLong(row[1]));
            grades.add(grade);
        }
        return grades;
    }

    /**
     * Each course's results, weakest pass rate first.
     *
     * @param customerId   the institute
     * @param departmentId the department
     * @param limit        how many courses to return
     * @return the courses, which may be empty
     */
    @SuppressWarnings("unchecked")
    public List<CoursePerformance> byCourse(Long customerId, Long departmentId, int limit) {
        Query query = entityManager.createNativeQuery(
                "SELECT c.CODE, c.TITLE, COUNT(*) AS results,"
              + " SUM(CASE WHEN cr.RESULT_STATUS = 'PASS' THEN 1 ELSE 0 END) AS passed,"
              + " AVG(cr.PERCENTAGE) AS average"
              + DEPARTMENT_SCOPE
              + " GROUP BY c.ID, c.CODE, c.TITLE"
              + " ORDER BY (SUM(CASE WHEN cr.RESULT_STATUS = 'PASS' THEN 1 ELSE 0 END) / COUNT(*)) ASC");

        query.setParameter("customerId", customerId);
        query.setParameter("departmentId", departmentId);
        query.setMaxResults(limit);

        List<CoursePerformance> courses = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            courses.add(toCoursePerformance(row));
        }
        return courses;
    }

    private CoursePerformance toCoursePerformance(Object[] row) {
        CoursePerformance course = new CoursePerformance();
        course.setCourseCode((String) row[0]);
        course.setCourseTitle((String) row[1]);
        course.setResults(toLong(row[2]));
        course.setPassed(toLong(row[3]));
        course.setAveragePercentage(toDouble(row[4]));
        course.setPassRate(course.getResults() == 0
                ? null
                : round(course.getPassed() * 100.0 / course.getResults()));
        return course;
    }

    /** MySQL hands back BIGINT as Long and SUM as BigDecimal, so both are accepted. */
    private long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    /** An average over no rows is null, which stays null rather than becoming a misleading zero. */
    private Double toDouble(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof BigDecimal decimal
                ? round(decimal.doubleValue())
                : round(((Number) value).doubleValue());
    }

    private Double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
