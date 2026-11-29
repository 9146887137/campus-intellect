package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.dto.AtRiskStudentsResponse.AtRiskStudent;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the attendance, results and fees of a department's students in one pass.
 *
 * <p>Three subqueries joined to the student rather than three round trips: the point of the list
 * is one row per student with everything that is wrong with it, and assembling that in Java
 * would mean reading every student's results and invoices to throw most of them away.
 *
 * <p>Native for the same reason as the other analytics DAOs - the shape crosses five tables that
 * no entity owns. Owned by {@code AtRiskStudentService} and scoped by {@code CUSTOMER_ID}.
 */
@Repository("campusAtRiskStudentDao")
public class AtRiskStudentDao {

    /**
     * An invoice is overdue when its date has passed and something is still owing.
     *
     * <p>Judged from the dates and the balance, not from {@code STATUS}: that column only says
     * OVERDUE once something has run to set it, and a list of who owes money should not depend
     * on whether a nightly job did its work.
     */
    private static final String OVERDUE_INVOICE =
            " f.DUE_DATE < CURDATE() AND f.BALANCE_AMOUNT > 0"
          + " AND f.STATUS NOT IN ('DRAFT', 'CANCELLED', 'WRITTEN_OFF') ";

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Every active student of the department, with the three figures that can flag them.
     *
     * <p>Returns all of them, flagged or not: the service applies the thresholds, so what counts
     * as "at risk" is a decision in one readable place rather than a condition buried in SQL.
     *
     * @param customerId   the institute, from the caller's token
     * @param departmentId the department whose programmes the students are on
     * @return one row per active student, which may be empty
     */
    @SuppressWarnings("unchecked")
    public List<AtRiskStudent> forDepartment(Long customerId, Long departmentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT s.PUBLIC_ID, s.ADMISSION_NUMBER, s.ROLL_NUMBER, p.NAME,"
              + " s.CURRENT_YEAR_OF_STUDY,"
              + " att.average_attendance, COALESCE(res.backlogs, 0),"
              + " COALESCE(fee.overdue_invoices, 0), COALESCE(fee.overdue_amount, 0)"
              + " FROM STUDENT s"
              + " JOIN PROGRAM p ON p.ID = s.PROGRAM_ID AND p.DELETED_AT IS NULL"
              + " LEFT JOIN ("
              + "   SELECT a.STUDENT_ID, AVG(a.ATTENDANCE_PERCENTAGE) AS average_attendance"
              + "   FROM ATTENDANCE_SUMMARY a WHERE a.CUSTOMER_ID = :customerId"
              + "   GROUP BY a.STUDENT_ID) att ON att.STUDENT_ID = s.ID"
              + " LEFT JOIN ("
              + "   SELECT cr.STUDENT_ID, COUNT(*) AS backlogs"
              + "   FROM COURSE_RESULT cr"
              + "   WHERE cr.CUSTOMER_ID = :customerId AND cr.RESULT_STATUS = 'FAIL'"
              + "     AND cr.PUBLISHED_AT IS NOT NULL"
              + "   GROUP BY cr.STUDENT_ID) res ON res.STUDENT_ID = s.ID"
              + " LEFT JOIN ("
              + "   SELECT f.STUDENT_ID, COUNT(*) AS overdue_invoices,"
              + "          SUM(f.BALANCE_AMOUNT) AS overdue_amount"
              + "   FROM FEE_INVOICE f"
              + "   WHERE f.CUSTOMER_ID = :customerId AND" + OVERDUE_INVOICE
              + "   GROUP BY f.STUDENT_ID) fee ON fee.STUDENT_ID = s.ID"
              + " WHERE s.CUSTOMER_ID = :customerId AND p.DEPARTMENT_ID = :departmentId"
              + "   AND s.STATUS = 'ACTIVE'"
              + " ORDER BY s.ADMISSION_NUMBER ASC");

        query.setParameter("customerId", customerId);
        query.setParameter("departmentId", departmentId);

        List<AtRiskStudent> students = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            students.add(toStudent(row));
        }
        return students;
    }

    /** One row as a student. The flags and the score are the service's to decide. */
    private AtRiskStudent toStudent(Object[] row) {
        AtRiskStudent student = new AtRiskStudent();
        student.setStudentPublicId((String) row[0]);
        student.setAdmissionNumber((String) row[1]);
        student.setRollNumber((String) row[2]);
        student.setProgramName((String) row[3]);
        student.setCurrentYearOfStudy(row[4] == null ? null : ((Number) row[4]).intValue());
        student.setAttendancePercentage(toDouble(row[5]));
        student.setBacklogs(toLong(row[6]));
        student.setOverdueInvoices(toLong(row[7]));
        student.setOverdueAmount(toAmount(row[8]));
        return student;
    }

    private long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    /** Null stays null: a student with no attendance recorded has not attended badly. */
    private Double toDouble(Object value) {
        if (value == null) {
            return null;
        }
        return Math.round(((Number) value).doubleValue() * 10.0) / 10.0;
    }

    private BigDecimal toAmount(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal amount ? amount : BigDecimal.valueOf(((Number) value).doubleValue());
    }
}
