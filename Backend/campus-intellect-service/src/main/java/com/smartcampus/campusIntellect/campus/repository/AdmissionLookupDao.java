package com.smartcampus.campusIntellect.campus.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * The few rows admissions needs from parts of the schema nobody owns yet.
 *
 * <p>Enrolling somebody means naming the year and the term they are entering. Those two tables
 * have no service of their own in this product yet, and inventing two to read one id each
 * would be two services nobody calls twice. Batches did get one, and their reads moved into
 * it; what is left here is the calendar and the seat count.
 *
 * <p>Reads only, and every query is scoped by institute. When the academic calendar does get a
 * service, these move into it and this class goes.
 */
@Repository("campusAdmissionLookupDao")
public class AdmissionLookupDao {

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * The year an enrolment belongs to.
     *
     * <p>The one the institution has marked current, and the latest by start date where none is
     * marked. A guess is better than refusing to enrol anybody because a flag was never set,
     * and the figure is visible on the enrolment afterwards.
     *
     * @param customerId    the institute, from the caller's token
     * @param institutionId the institution within it
     * @return the academic year's id, or null where the institution has none
     */
    public Long currentAcademicYearId(Long customerId, Long institutionId) {
        Query query = entityManager.createNativeQuery(
                "SELECT ID FROM ACADEMIC_YEAR"
              + " WHERE CUSTOMER_ID = :customerId AND INSTITUTION_ID = :institutionId"
              + " ORDER BY IS_CURRENT DESC, START_DATE DESC");

        query.setParameter("customerId", customerId);
        query.setParameter("institutionId", institutionId);

        return firstId(query);
    }

    /**
     * The term an enrolment belongs to.
     *
     * <p>The current one, else the one today falls inside, else the first of the year - a
     * student admitted before teaching starts is enrolled in the term about to begin.
     *
     * @param customerId     the institute
     * @param academicYearId the year
     * @return the term's id, or null where the year has none
     */
    public Long currentTermId(Long customerId, Long academicYearId) {
        Query query = entityManager.createNativeQuery(
                "SELECT ID FROM TERM"
              + " WHERE CUSTOMER_ID = :customerId AND ACADEMIC_YEAR_ID = :academicYearId"
              + " ORDER BY IS_CURRENT DESC,"
              + "          (CURDATE() BETWEEN START_DATE AND END_DATE) DESC,"
              + "          SEQUENCE_NO ASC");

        query.setParameter("customerId", customerId);
        query.setParameter("academicYearId", academicYearId);

        return firstId(query);
    }

    /**
     * Records that a seat in a cycle's programme has been taken.
     *
     * <p>Only where the institution set the seats up. A cycle with no seat row for a programme
     * is not counting seats, and inventing a row to count into would be this service deciding
     * an intake size nobody set.
     *
     * @param customerId the institute
     * @param cycleId    the cycle
     * @param programId  the programme
     * @return how many rows were updated: 1 where seats are being counted, 0 where they are not
     */
    public int takeSeat(Long customerId, Long cycleId, Long programId) {
        Query query = entityManager.createNativeQuery(
                "UPDATE ADMISSION_CYCLE_PROGRAM"
              + " SET SEATS_FILLED = SEATS_FILLED + 1,"
              + "     STATUS = IF(SEATS_FILLED + 1 >= SEATS_TOTAL, 'FULL', STATUS)"
              + " WHERE CUSTOMER_ID = :customerId AND CYCLE_ID = :cycleId AND PROGRAM_ID = :programId");

        query.setParameter("customerId", customerId);
        query.setParameter("cycleId", cycleId);
        query.setParameter("programId", programId);

        return query.executeUpdate();
    }

    /**
     * The first row's id, or null where there is none.
     *
     * <p>The cap is {@code setMaxResults} and never a {@code LIMIT} written into the SQL:
     * Hibernate appends its own, and a statement carrying both ends up as
     * {@code LIMIT 1 limit ?}, which MySQL refuses outright.
     */
    private Long firstId(Query query) {
        List<?> rows = query.setMaxResults(1).getResultList();
        return rows.isEmpty() ? null : toLong(rows.get(0));
    }

    private Long toLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }
}
