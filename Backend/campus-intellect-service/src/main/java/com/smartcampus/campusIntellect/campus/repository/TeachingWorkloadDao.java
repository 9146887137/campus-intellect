package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.dto.TeachingWorkloadResponse.TeacherWorkload;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads what a department's teachers are carrying.
 *
 * <p>A native query for the same reason as the other performance DAOs: this crosses staff,
 * assignments, offerings and courses, and no entity owns that shape.
 *
 * <p>Driven from {@code STAFF} with outer joins, deliberately. Starting from the assignments
 * would list only the people who have some, and a teacher with nothing assigned is exactly who
 * a head of department is looking for.
 *
 * <p>Owned by {@code TeachingWorkloadService}, and scoped by {@code CUSTOMER_ID}.
 */
@Repository("campusTeachingWorkloadDao")
public class TeachingWorkloadDao {

    /** Offerings that are still to come or under way. A finished one is not a current load. */
    private static final String CURRENT_OFFERINGS = "('PLANNED', 'RUNNING')";

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Every active teacher of the department, with what they are carrying.
     *
     * @param customerId   the institute, from the caller's token
     * @param departmentId the department the teachers belong to
     * @return the teachers, heaviest load first; empty when the department has none
     */
    @SuppressWarnings("unchecked")
    public List<TeacherWorkload> forDepartment(Long customerId, Long departmentId) {
        Query query = entityManager.createNativeQuery(
                "SELECT st.PUBLIC_ID, st.EMPLOYEE_CODE, st.DESIGNATION,"
              + " st.TEACHING_LOAD_HOURS_PER_WEEK,"
              + " COUNT(DISTINCT o.ID) AS offerings,"
              + " COALESCE(SUM(COALESCE(ot.WEEKLY_HOURS,"
              + "   c.THEORY_HOURS + c.TUTORIAL_HOURS + c.PRACTICAL_HOURS)), 0) AS assigned"
              + " FROM STAFF st"
              + " LEFT JOIN OFFERING_TEACHER ot ON ot.STAFF_ID = st.ID"
              + "   AND ot.CUSTOMER_ID = st.CUSTOMER_ID"
              + "   AND (ot.VALID_TILL IS NULL OR ot.VALID_TILL >= CURDATE())"
              + " LEFT JOIN COURSE_OFFERING o ON o.ID = ot.OFFERING_ID"
              + "   AND o.STATUS IN " + CURRENT_OFFERINGS
              + " LEFT JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " WHERE st.CUSTOMER_ID = :customerId AND st.DEPARTMENT_ID = :departmentId"
              + "   AND st.STAFF_CATEGORY = 'TEACHING' AND st.STATUS = 'ACTIVE'"
              + " GROUP BY st.ID, st.PUBLIC_ID, st.EMPLOYEE_CODE, st.DESIGNATION,"
              + "   st.TEACHING_LOAD_HOURS_PER_WEEK"
              + " ORDER BY assigned DESC, st.EMPLOYEE_CODE ASC");

        query.setParameter("customerId", customerId);
        query.setParameter("departmentId", departmentId);

        List<TeacherWorkload> teachers = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            teachers.add(toTeacher(row));
        }
        return teachers;
    }

    /** One row as a teacher. The band and the utilisation are the service's to decide. */
    private TeacherWorkload toTeacher(Object[] row) {
        TeacherWorkload teacher = new TeacherWorkload();
        teacher.setStaffPublicId((String) row[0]);
        teacher.setEmployeeCode((String) row[1]);
        teacher.setDesignation((String) row[2]);
        teacher.setContractedHoursPerWeek(row[3] == null ? null : ((Number) row[3]).intValue());
        teacher.setOfferings(row[4] == null ? 0L : ((Number) row[4]).longValue());
        teacher.setAssignedHoursPerWeek(row[5] == null ? 0d : ((Number) row[5]).doubleValue());
        return teacher;
    }
}
