package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.AdmissionOffer;
import com.smartcampus.campusIntellect.campus.model.OfferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data access for {@link AdmissionOffer}.
 *
 * <p>Owned by {@code AdmissionOfferService}.
 */
@Repository("campusAdmissionOfferRepository")
public interface AdmissionOfferRepository extends JpaRepository<AdmissionOffer, Long> {

    Optional<AdmissionOffer> findByPublicIdAndCustomerId(String publicId, Long customerId);

    /** Every offer ever made on one application, newest first. */
    List<AdmissionOffer> findByCustomerIdAndApplicationIdOrderByIssuedAtDesc(
            Long customerId, Long applicationId);

    /**
     * The offers on an application in a given state.
     *
     * <p>A list rather than an optional: the database keeps one live offer per application, and
     * a service that assumed "at most one" for the others would quietly ignore the second.
     */
    List<AdmissionOffer> findByCustomerIdAndApplicationIdAndStatus(
            Long customerId, Long applicationId, OfferStatus status);

    long countByCustomerId(Long customerId);
}
