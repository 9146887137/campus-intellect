package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleRef;
import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionOfferResponse;
import com.smartcampus.campusIntellect.campus.dto.BatchRef;
import com.smartcampus.campusIntellect.campus.dto.BatchResponse;
import com.smartcampus.campusIntellect.campus.service.BatchService;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.OfferDeclineRequest;
import com.smartcampus.campusIntellect.campus.dto.ProgramRef;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.AdmissionMapper;
import com.smartcampus.campusIntellect.campus.model.AdmissionOffer;
import com.smartcampus.campusIntellect.campus.model.OfferStatus;
import com.smartcampus.campusIntellect.campus.model.OfferType;
import com.smartcampus.campusIntellect.campus.repository.AdmissionOfferRepository;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.AdmissionCycleService;
import com.smartcampus.campusIntellect.campus.service.AdmissionOfferService;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Implementation of {@link AdmissionOfferService}.
 *
 * <p>Owns {@code ADMISSION_OFFER}. The application's stage belongs to the application service
 * and is moved by calling it, in the same transaction as the offer is written - so an offer
 * cannot exist against an application that does not say one was issued.
 */
@Service("campusAdmissionOfferService")
public class AdmissionOfferServiceImpl implements AdmissionOfferService {

    private static final Logger logger = LogManager.getLogger(AdmissionOfferServiceImpl.class);

    private static final String READ_FAILED = "The offers could not be read.";
    private static final String SAVE_FAILED = "The offer could not be saved.";

    private static final String NO_SUCH_BATCH = "This institute has no batch with id %s.";
    private static final String WRONG_PROGRAMME =
            "That batch belongs to another programme. An offer has to be into a batch of the "
            + "programme the applicant applied for.";
    private static final String NO_PROGRAMME =
            "This application does not say which programme it is for, so there is no place to offer.";
    private static final String OFFER_OUT =
            "An offer is already out on this application. Withdraw it before issuing another.";
    private static final String NOTHING_TO_ANSWER =
            "There is no live offer on this application to answer.";
    private static final String OFFER_EXPIRED =
            "That offer expired on %s. Issue another one if the place is still open.";
    private static final String NOT_ACCEPTED =
            "No offer on this application has been accepted.";

    private final AdmissionOfferRepository repository;
    private final AdmissionApplicationService applications;
    private final AdmissionCycleService cycles;
    private final ProgramService programs;
    private final BatchService batches;
    private final AdmissionMapper mapper;
    private final CoreUserIntegrationService coreUsers;
    private final CoreUserDirectoryService userNames;

    public AdmissionOfferServiceImpl(AdmissionOfferRepository repository,
                                     AdmissionApplicationService applications,
                                     AdmissionCycleService cycles,
                                     ProgramService programs,
                                     BatchService batches,
                                     AdmissionMapper mapper,
                                     CoreUserIntegrationService coreUsers,
                                     CoreUserDirectoryService userNames) {
        this.repository = repository;
        this.applications = applications;
        this.cycles = cycles;
        this.programs = programs;
        this.batches = batches;
        this.mapper = mapper;
        this.coreUsers = coreUsers;
        this.userNames = userNames;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdmissionOfferResponse> forApplication(String applicationPublicId) {
        logger.debug("Inside AdmissionOfferServiceImpl method forApplication for {}",
                applicationPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long applicationId = applications.requireIdByPublicId(applicationPublicId);

            List<AdmissionOffer> offers = repository
                    .findByCustomerIdAndApplicationIdOrderByIssuedAtDesc(
                            caller.getInstituteId(), applicationId);

            List<AdmissionOfferResponse> responses = new ArrayList<>(offers.size());
            for (AdmissionOffer offer : offers) {
                responses.add(decorated(offer));
            }
            return responses;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the offers on application {}",
                    applicationPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AdmissionOfferResponse liveFor(Long applicationId) {
        AdmissionOffer offer = liveOffer(coreUsers.resolveCaller(), applicationId);
        return offer == null ? null : decorated(offer);
    }

    @Override
    @Transactional
    public AdmissionOfferResponse issue(String applicationPublicId, AdmissionOfferRequest request) {
        logger.info("Inside AdmissionOfferServiceImpl method issue for application {}",
                applicationPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();

            AdmissionApplicationResponse application =
                    applications.findByPublicId(applicationPublicId);
            Long applicationId = applications.requireIdByPublicId(applicationPublicId);

            if (application.getProgramPublicId() == null) {
                throw new InvalidReferenceException("programPublicId", NO_PROGRAMME);
            }
            if (liveOffer(caller, applicationId) != null) {
                throw new InvalidReferenceException("applicationPublicId", OFFER_OUT);
            }

            Long programId = programs.requireIdByPublicId(application.getProgramPublicId());
            BatchResponse batch = requireBatch(application, request);

            AdmissionOffer offer = new AdmissionOffer();
            offer.setPublicId(newPublicId());
            offer.setApplicationId(applicationId);
            offer.setProgramId(programId);
            offer.setBatchId(batches.requireIdByPublicId(batch.getPublicId()));
            offer.setOfferNumber(nextOfferNumber(caller));
            offer.setOfferType(request.getOfferType() == null
                    ? OfferType.PROVISIONAL : request.getOfferType());
            offer.setIssuedAt(LocalDateTime.now());
            offer.setExpiresAt(LocalDateTime.now().plusDays(validityFor(application)));
            offer.setTokenAmount(request.getTokenAmount());
            offer.setStatus(OfferStatus.ISSUED);
            offer.setIssuedBy(caller.getUserId());

            AdmissionOffer saved = repository.save(CampusAudit.stampNew(offer, caller));

            /* The application's own stage, moved by the service that owns it. Both writes are
               in this transaction: an offer with no stage behind it would be a place the
               screens never show. */
            applications.markOfferIssued(applicationPublicId);

            logger.info("Issued offer {} on application {}, expiring {}",
                    saved.getOfferNumber(), application.getApplicationNumber(), saved.getExpiresAt());

            return decorated(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to issue an offer on application {}",
                    applicationPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionOfferResponse accept(String applicationPublicId) {
        logger.info("Inside AdmissionOfferServiceImpl method accept for application {}",
                applicationPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long applicationId = applications.requireIdByPublicId(applicationPublicId);

            AdmissionOffer offer = requireAnswerable(caller, applicationId);
            offer.setStatus(OfferStatus.ACCEPTED);
            offer.setRespondedAt(LocalDateTime.now());

            AdmissionOffer saved = repository.save(CampusAudit.stampChange(offer, caller));
            applications.markOfferAccepted(applicationPublicId);

            logger.info("Offer {} accepted", saved.getOfferNumber());
            return decorated(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to accept the offer on application {}",
                    applicationPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionOfferResponse decline(String applicationPublicId, OfferDeclineRequest request) {
        logger.info("Inside AdmissionOfferServiceImpl method decline for application {}",
                applicationPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long applicationId = applications.requireIdByPublicId(applicationPublicId);

            AdmissionOffer offer = requireAnswerable(caller, applicationId);
            offer.setStatus(OfferStatus.DECLINED);
            offer.setRespondedAt(LocalDateTime.now());
            offer.setDeclineReason(request == null ? null : request.getReason());

            AdmissionOffer saved = repository.save(CampusAudit.stampChange(offer, caller));
            applications.markOfferDeclined(applicationPublicId);

            logger.info("Offer {} declined", saved.getOfferNumber());
            return decorated(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to decline the offer on application {}",
                    applicationPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AcceptedPlace requireAcceptedPlace(Long applicationId) {
        CallerContext caller = coreUsers.resolveCaller();

        List<AdmissionOffer> accepted = repository.findByCustomerIdAndApplicationIdAndStatus(
                caller.getInstituteId(), applicationId, OfferStatus.ACCEPTED);

        if (accepted.isEmpty()) {
            throw new InvalidReferenceException("applicationPublicId", NOT_ACCEPTED);
        }

        AdmissionOffer offer = accepted.get(0);
        return new AcceptedPlace(offer.getId(), offer.getProgramId(), offer.getBatchId());
    }

    // ---- The work -----------------------------------------------------------

    /** The offer out on an application now, or null. */
    private AdmissionOffer liveOffer(CallerContext caller, Long applicationId) {
        List<AdmissionOffer> issued = repository.findByCustomerIdAndApplicationIdAndStatus(
                caller.getInstituteId(), applicationId, OfferStatus.ISSUED);

        return issued.isEmpty() ? null : issued.get(0);
    }

    /**
     * The offer an answer applies to.
     *
     * <p>Expiry is checked here rather than trusted from the status: an offer whose date has
     * passed is expired even if nothing has been run to say so, and accepting one would give
     * away a place the institution had taken back.
     */
    private AdmissionOffer requireAnswerable(CallerContext caller, Long applicationId) {
        AdmissionOffer offer = liveOffer(caller, applicationId);
        if (offer == null) {
            throw new InvalidReferenceException("applicationPublicId", NOTHING_TO_ANSWER);
        }
        if (offer.getExpiresAt() != null && offer.getExpiresAt().isBefore(LocalDateTime.now())) {
            offer.setStatus(OfferStatus.EXPIRED);
            repository.save(CampusAudit.stampChange(offer, caller));

            throw new InvalidReferenceException("applicationPublicId",
                    String.format(OFFER_EXPIRED, offer.getExpiresAt().toLocalDate()));
        }
        return offer;
    }

    /**
     * The batch a place is being offered in.
     *
     * <p>Through the batch service, which owns them. It has to be a batch of the programme
     * the applicant applied for: an offer into somebody else's programme is not the place
     * they asked for.
     */
    private BatchResponse requireBatch(AdmissionApplicationResponse application,
                                        AdmissionOfferRequest request) {
        BatchResponse batch = batches.findByPublicId(request.getBatchPublicId());

        if (!application.getProgramPublicId().equals(batch.getProgramPublicId())) {
            throw new InvalidReferenceException("batchPublicId", WRONG_PROGRAMME);
        }
        return batch;
    }

    /** The intake's offer validity, which is what makes two applicants' deadlines the same. */
    private int validityFor(AdmissionApplicationResponse application) {
        if (application.getCyclePublicId() == null) {
            return 10;
        }
        Long cycleId = cycles.requireIdByPublicId(application.getCyclePublicId());
        return cycles.offerValidityDaysFor(cycleId);
    }

    /** An offer number nobody has: the year, and how many this institute has issued. */
    private String nextOfferNumber(CallerContext caller) {
        long issued = repository.countByCustomerId(caller.getInstituteId());
        return String.format("OFR-%d-%05d", LocalDateTime.now().getYear(), issued + 1);
    }

    /** The offer, with the programme, the batch and the issuer named. */
    private AdmissionOfferResponse decorated(AdmissionOffer offer) {
        AdmissionOfferResponse response = mapper.toOfferResponse(offer);

        Map<Long, ProgramRef> programRefs = programs.refsByIdForCaller(List.of(offer.getProgramId()));
        ProgramRef program = programRefs.get(offer.getProgramId());
        if (program != null) {
            response.setProgramPublicId(program.publicId());
            response.setProgramName(program.name());
        }

        BatchRef batch = batches.refFor(offer.getBatchId());
        if (batch != null) {
            response.setBatchPublicId(batch.publicId());
            response.setBatchName(batch.name());
        }

        if (offer.getIssuedBy() != null) {
            response.setIssuedByName(
                    userNames.namesByIdFor(java.util.Set.of(offer.getIssuedBy()))
                            .get(offer.getIssuedBy()));
        }
        return response;
    }



    private String newPublicId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }
}
