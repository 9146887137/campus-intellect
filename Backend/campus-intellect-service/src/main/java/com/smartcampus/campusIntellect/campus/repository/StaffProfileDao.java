package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.dto.StaffAssignmentResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffQualificationResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffResponsibilityResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads what hangs off one member of staff: what they teach, what they hold, what they are.
 *
 * <p>Native queries, for the reason the other reporting DAOs use them: a teaching assignment
 * reaches a course through the offering, the term and the section, and that is a join across
 * tables no single entity in this service owns. Mapping them all as entities to render a
 * profile would pull four aggregates into this module for one read-only screen.
 *
 * <p>Owned by {@code StaffService}. Every query is scoped by {@code CUSTOMER_ID}, which is the
 * institute from the caller's token and never anything a request supplied.
 */
@Repository("campusStaffProfileDao")
public class StaffProfileDao {

    /** Offerings that are still to come or under way. A finished one is not a current load. */
    private static final String CURRENT_OFFERINGS = "('PLANNED', 'RUNNING')";

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * The course offerings one member of staff is attached to, current first.
     *
     * <p>Hours come from the assignment where it records them and from the course's own contact
     * hours where it does not, which is the same rule the department workload view uses - so
     * the two never disagree about what somebody is carrying.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return their assignments; empty when they teach nothing
     */
    @SuppressWarnings("unchecked")
    public List<StaffAssignmentResponse> assignmentsFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT o.PUBLIC_ID, c.CODE, c.TITLE, t.NAME, s.NAME,"
              + " ot.TEACHING_ROLE,"
              + " COALESCE(ot.WEEKLY_HOURS,"
              + "   c.THEORY_HOURS + c.TUTORIAL_HOURS + c.PRACTICAL_HOURS) AS weekly_hours,"
              + " o.STATUS"
              + " FROM OFFERING_TEACHER ot"
              + " JOIN COURSE_OFFERING o ON o.ID = ot.OFFERING_ID AND o.CUSTOMER_ID = ot.CUSTOMER_ID"
              + " JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " LEFT JOIN TERM t ON t.ID = o.TERM_ID"
              + " LEFT JOIN SECTION s ON s.ID = o.SECTION_ID"
              + " WHERE ot.CUSTOMER_ID = :customerId AND ot.STAFF_ID = :staffId"
              + "   AND (ot.VALID_TILL IS NULL OR ot.VALID_TILL >= CURDATE())"
              + " ORDER BY FIELD(o.STATUS, 'RUNNING', 'PLANNED', 'COMPLETED', 'CANCELLED'), c.CODE");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        List<StaffAssignmentResponse> assignments = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            assignments.add(toAssignment(row));
        }
        return assignments;
    }

    /**
     * Hours a week the current offerings add up to.
     *
     * <p>Counted in the database rather than from {@link #assignmentsFor}, because a figure and
     * a list are asked for in different places and summing a list the caller may not have
     * loaded would mean loading it twice.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return the total, zero when they teach nothing
     */
    public double assignedHoursFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT COALESCE(SUM(COALESCE(ot.WEEKLY_HOURS,"
              + "   c.THEORY_HOURS + c.TUTORIAL_HOURS + c.PRACTICAL_HOURS)), 0)"
              + " FROM OFFERING_TEACHER ot"
              + " JOIN COURSE_OFFERING o ON o.ID = ot.OFFERING_ID AND o.CUSTOMER_ID = ot.CUSTOMER_ID"
              + "   AND o.STATUS IN " + CURRENT_OFFERINGS
              + " JOIN COURSE c ON c.ID = o.COURSE_ID"
              + " WHERE ot.CUSTOMER_ID = :customerId AND ot.STAFF_ID = :staffId"
              + "   AND (ot.VALID_TILL IS NULL OR ot.VALID_TILL >= CURDATE())");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        Object total = query.getSingleResult();
        return total == null ? 0d : ((Number) total).doubleValue();
    }

    /**
     * The qualifications one member of staff holds, most recent first.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return their qualifications; empty when none is recorded
     */
    @SuppressWarnings("unchecked")
    public List<StaffQualificationResponse> qualificationsFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT q.QUALIFICATION_LEVEL, q.DEGREE, q.DISCIPLINE, q.UNIVERSITY_NAME,"
              + " q.COMPLETION_YEAR, q.PERCENTAGE, q.IS_VERIFIED"
              + " FROM STAFF_QUALIFICATION q"
              + " WHERE q.CUSTOMER_ID = :customerId AND q.STAFF_ID = :staffId"
              + " ORDER BY q.COMPLETION_YEAR DESC, q.ID DESC");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        List<StaffQualificationResponse> qualifications = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            qualifications.add(toQualification(row));
        }
        return qualifications;
    }

    /**
     * The posts one member of staff holds in departments, current first.
     *
     * @param customerId the institute, from the caller's token
     * @param staffId    the member of staff
     * @return their posts; empty when they hold none beyond belonging to a department
     */
    @SuppressWarnings("unchecked")
    public List<StaffResponsibilityResponse> responsibilitiesFor(Long customerId, Long staffId) {
        Query query = entityManager.createNativeQuery(
                "SELECT d.PUBLIC_ID, d.NAME, r.ROLE_IN_DEPARTMENT, r.VALID_FROM, r.VALID_TILL"
              + " FROM STAFF_DEPARTMENT_ROLE r"
              + " JOIN DEPARTMENT d ON d.ID = r.DEPARTMENT_ID AND d.CUSTOMER_ID = r.CUSTOMER_ID"
              + " WHERE r.CUSTOMER_ID = :customerId AND r.STAFF_ID = :staffId"
              + " ORDER BY (r.VALID_TILL IS NULL) DESC, r.VALID_FROM DESC");

        query.setParameter("customerId", customerId);
        query.setParameter("staffId", staffId);

        List<StaffResponsibilityResponse> responsibilities = new ArrayList<>();
        for (Object[] row : (List<Object[]>) query.getResultList()) {
            responsibilities.add(toResponsibility(row));
        }
        return responsibilities;
    }

    private StaffAssignmentResponse toAssignment(Object[] row) {
        StaffAssignmentResponse assignment = new StaffAssignmentResponse();
        assignment.setOfferingPublicId((String) row[0]);
        assignment.setCourseCode((String) row[1]);
        assignment.setCourseTitle((String) row[2]);
        assignment.setTermName((String) row[3]);
        assignment.setSectionName((String) row[4]);
        assignment.setTeachingRole(text(row[5]));
        assignment.setWeeklyHours(row[6] == null ? null : ((Number) row[6]).intValue());
        assignment.setOfferingStatus(text(row[7]));
        return assignment;
    }

    private StaffQualificationResponse toQualification(Object[] row) {
        StaffQualificationResponse qualification = new StaffQualificationResponse();
        qualification.setLevel(text(row[0]));
        qualification.setDegree((String) row[1]);
        qualification.setDiscipline((String) row[2]);
        qualification.setUniversityName((String) row[3]);
        qualification.setCompletionYear(row[4] == null ? null : ((Number) row[4]).intValue());
        qualification.setPercentage(row[5] == null ? null : (BigDecimal) row[5]);
        qualification.setVerified(row[6] != null && ((Number) row[6]).intValue() == 1);
        return qualification;
    }

    private StaffResponsibilityResponse toResponsibility(Object[] row) {
        StaffResponsibilityResponse responsibility = new StaffResponsibilityResponse();
        responsibility.setDepartmentPublicId((String) row[0]);
        responsibility.setDepartmentName((String) row[1]);
        responsibility.setRoleInDepartment(text(row[2]));
        responsibility.setValidFrom(dateOf(row[3]));
        responsibility.setValidTill(dateOf(row[4]));
        return responsibility;
    }

    /** An enum column arrives as a String; anything else is read for what it is. */
    private String text(Object value) {
        return value == null ? null : value.toString();
    }

    private LocalDate dateOf(Object value) {
        return value instanceof Date date ? date.toLocalDate() : null;
    }
}
