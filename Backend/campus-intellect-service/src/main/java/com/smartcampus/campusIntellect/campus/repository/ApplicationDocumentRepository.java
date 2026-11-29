package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.ApplicationDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data access for {@link ApplicationDocument}.
 *
 * <p>Owned by {@code ApplicationDocumentService}; no other service injects it.
 */
@Repository("campusApplicationDocumentRepository")
public interface ApplicationDocumentRepository extends JpaRepository<ApplicationDocument, Long> {

    /** Everything produced against one application. */
    List<ApplicationDocument> findByCustomerIdAndApplicationIdOrderByIdAsc(
            Long customerId, Long applicationId);

    /**
     * What was produced against one line of the checklist, if anything.
     *
     * <p>One row per type: uploading again replaces what is there rather than leaving an
     * admissions officer to guess which of two mark sheets is the current one.
     */
    Optional<ApplicationDocument> findByCustomerIdAndApplicationIdAndDocumentType(
            Long customerId, Long applicationId, String documentType);

    /**
     * The document a file belongs to.
     *
     * <p>The table has no identifier of its own, and a document is exactly one file, so the
     * file's public id is what the API addresses and this is how it gets back to the row.
     */
    Optional<ApplicationDocument> findByCustomerIdAndFileId(Long customerId, Long fileId);
}
