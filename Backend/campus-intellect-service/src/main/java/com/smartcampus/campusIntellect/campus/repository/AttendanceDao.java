package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.dto.AttendancePerformanceResponse.MonthlyAttendance;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads attendance for a department.
 *
 * <p>Native queries for the same reason as {@code ExamResultDao}: the marks reach a department
 * only through session, offering and course, and that is a join across four tables no single
 * entity owns.
 *
 * <p>Owned by {@code AttendancePerformanceService}, and every query scoped by
 * {@code CUSTOMER_ID}.
 */
@Repository("campusAttendanceDao")
public class AttendanceDao {

    /** Present and late both count as attended: a late arrival was in the room. */
    private static final String ATTENDED = "('PRESENT', 'LATE')";

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Marks taken per month in the department's own offerings, oldest month first.
     *
     * @param customerId   the institute, from the caller's token
     * @param departmentId the department
     * @param from         the earliest session date to count
     * @return one row per month that had any marks; months with none are absent
     */
    @SuppressWarnings("unchecked")
    public List<MonthlyAttendance> monthly(Long customerId, Long departmentId, LocalDate from) {
        Query query = entityManager.createNativeQuery(
                "SELECT DATE_FORMAT(s.SESSION_DATE, '%Y-%m') AS ym,"
              + " COUNT(*) AS marks,"
              + " SUM(CASE WHEN r.ATTENDANCE_STATUS IN " + ATTENDED + " THEN 1 ELSE 0 END) AS present"
              + " FROM ATTENDANCE_RECORD r"
              + " JOIN ATTENDANCE_SESSION s ON s.ID = r.SESSION_ID"
              + " JOIN COURSE_OFFERING o ON o.ID = s.OFFERING_ID"
              + " JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " WHERE r.CUSTOMER_ID = :customerId AND c.DEPARTMENT_ID = :departmentId"
              + " AND s.SESSION_DATE >= :from"
              + " GROUP BY ym ORDER BY ym ASC");

        query.setParameter("customerId", customerId);
        query.setParameter("departmentId", departmentId);
        query.setParameter("from", from);

        List<MonthlyAttendance> months = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            months.add(toMonth(row));
        }
        return months;
    }

    /**
     * How many of the department's students the summary table marks as short of the threshold.
     *
     * @param customerId   the institute
     * @param departmentId the department
     * @return two figures: students below the threshold, and students tracked at all
     */
    public Object[] threshold(Long customerId, Long departmentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT SUM(CASE WHEN a.IS_BELOW_THRESHOLD = 1 THEN 1 ELSE 0 END),"
              + " COUNT(DISTINCT a.STUDENT_ID)"
              + " FROM ATTENDANCE_SUMMARY a"
              + " JOIN STUDENT st ON st.ID = a.STUDENT_ID"
              + " JOIN PROGRAM p ON p.ID = st.PROGRAM_ID"
              + " WHERE a.CUSTOMER_ID = :customerId AND p.DEPARTMENT_ID = :departmentId");

        query.setParameter("customerId", customerId);
        query.setParameter("departmentId", departmentId);

        return (Object[]) query.getSingleResult();
    }

    private MonthlyAttendance toMonth(Object[] row) {
        MonthlyAttendance month = new MonthlyAttendance();
        month.setMonth((String) row[0]);
        month.setMarks(toLong(row[1]));
        month.setPresent(toLong(row[2]));
        month.setRate(month.getMarks() == 0
                ? null
                : Math.round(month.getPresent() * 1000.0 / month.getMarks()) / 10.0);
        return month;
    }

    private long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }
}
