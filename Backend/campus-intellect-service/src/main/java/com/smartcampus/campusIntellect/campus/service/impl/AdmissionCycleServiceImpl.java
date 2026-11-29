package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleRef;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleResponse;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.AdmissionMapper;
import com.smartcampus.campusIntellect.campus.model.AdmissionCycle;
import com.smartcampus.campusIntellect.campus.model.AdmissionCycleStatus;
import com.smartcampus.campusIntellect.campus.repository.AdmissionApplicationRepository;
import com.smartcampus.campusIntellect.campus.repository.AdmissionCycleRepository;
import com.smartcampus.campusIntellect.campus.repository.AdmissionLookupDao;
import com.smartcampus.campusIntellect.campus.service.AdmissionCycleService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Implementation of {@link AdmissionCycleService}.
 *
 * <p>Owns {@code ADMISSION_CYCLE}. The applications filed into an intake belong to the
 * application service, which is asked for its counts rather than read around.
 */
@Service("campusAdmissionCycleService")
public class AdmissionCycleServiceImpl implements AdmissionCycleService {

    private static final Logger logger = LogManager.getLogger(AdmissionCycleServiceImpl.class);

    private static final String NOT_FOUND = "No admission cycle with id %s at this institute.";
    private static final String READ_FAILED = "The admission cycles could not be read.";
    private static final String SAVE_FAILED = "The admission cycle could not be saved.";
    private static final String CODE_IN_USE = "This institute already has an admission cycle with code %s.";
    private static final String BAD_WINDOW = "closesOn must be on or after opensOn.";
    private static final String NO_CODE_LEFT =
            "Every intake code for this year is taken. Choose one by hand.";

    /** How many codes to try before giving up and asking the caller to choose. */
    private static final int MAX_CODE_ATTEMPTS = 50;

    private static final String NO_ACADEMIC_YEAR =
            "This institution has no academic year yet. An intake admits to a year, so one has to exist first.";

    private final AdmissionCycleRepository repository;
    private final AdmissionApplicationRepository applications;
    private final AdmissionLookupDao lookups;
    private final AdmissionMapper mapper;
    private final CoreUserIntegrationService coreUsers;
    private final CoreUserDirectoryService userNames;
    private final InstitutionService institutions;

    public AdmissionCycleServiceImpl(AdmissionCycleRepository repository,
                                     AdmissionApplicationRepository applications,
                                     AdmissionLookupDao lookups,
                                     AdmissionMapper mapper,
                                     CoreUserIntegrationService coreUsers,
                                     CoreUserDirectoryService userNames,
                                     InstitutionService institutions) {
        this.repository = repository;
        this.applications = applications;
        this.lookups = lookups;
        this.mapper = mapper;
        this.coreUsers = coreUsers;
        this.userNames = userNames;
        this.institutions = institutions;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdmissionCycleResponse> findAll(boolean openOnly) {
        logger.debug("Inside AdmissionCycleServiceImpl method findAll openOnly={}", openOnly);
        try {
            CallerContext caller = coreUsers.resolveCaller();

            List<AdmissionCycle> cycles = openOnly
                    ? repository.findByCustomerIdAndStatusOrderByOpensOnDesc(
                            caller.getInstituteId(), AdmissionCycleStatus.OPEN)
                    : repository.findByCustomerIdOrderByOpensOnDesc(caller.getInstituteId());

            return withNames(cycles, caller);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the admission cycles", unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AdmissionCycleResponse findByPublicId(String publicId) {
        logger.debug("Inside AdmissionCycleServiceImpl method findByPublicId for cycle {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            return withNames(List.of(requireCycle(publicId, caller)), caller).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read admission cycle {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionCycleResponse create(AdmissionCycleRequest request) {
        logger.info("Inside AdmissionCycleServiceImpl method create for cycle {}", request.getCode());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            refuseBadWindow(request);

            if (repository.existsByCodeAndCustomerId(request.getCode(), caller.getInstituteId())) {
                throw new DuplicateResourceException(String.format(CODE_IN_USE, request.getCode()));
            }

            Long institutionId = institutions.resolveForCaller();
            Long academicYearId = lookups.currentAcademicYearId(caller.getInstituteId(), institutionId);
            if (academicYearId == null) {
                throw new InvalidReferenceException("academicYear", NO_ACADEMIC_YEAR);
            }

            AdmissionCycle cycle = mapper.toNewCycle(request, academicYearId);
            cycle.setPublicId(newPublicId());
            cycle.setInstitutionId(institutionId);
            cycle.setStatus(AdmissionCycleStatus.DRAFT);

            AdmissionCycle saved = repository.save(CampusAudit.stampNew(cycle, caller));
            logger.info("Created admission cycle {} ({})", saved.getPublicId(), saved.getCode());

            return mapper.toCycleResponse(saved, 0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to create admission cycle {}", request.getCode(), unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionCycleResponse update(String publicId, AdmissionCycleRequest request) {
        logger.info("Inside AdmissionCycleServiceImpl method update for cycle {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            refuseBadWindow(request);

            AdmissionCycle cycle = requireCycle(publicId, caller);

            if (!cycle.getCode().equals(request.getCode())
                    && repository.existsByCodeAndCustomerId(request.getCode(), caller.getInstituteId())) {
                throw new DuplicateResourceException(String.format(CODE_IN_USE, request.getCode()));
            }

            mapper.applyCycleUpdate(cycle, request);
            AdmissionCycle saved = repository.save(CampusAudit.stampChange(cycle, caller));

            return mapper.toCycleResponse(saved, countApplications(saved, caller));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to update admission cycle {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionCycleResponse setOpen(String publicId, boolean open) {
        logger.info("Inside AdmissionCycleServiceImpl method setOpen for cycle {} to {}",
                publicId, open);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            AdmissionCycle cycle = requireCycle(publicId, caller);

            cycle.setStatus(open ? AdmissionCycleStatus.OPEN : AdmissionCycleStatus.CLOSED);
            AdmissionCycle saved = repository.save(CampusAudit.stampChange(cycle, caller));

            logger.info("Admission cycle {} is now {}", publicId, saved.getStatus());

            return mapper.toCycleResponse(saved, countApplications(saved, caller));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to change admission cycle {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Long requireIdByPublicId(String publicId) {
        logger.debug("Inside AdmissionCycleServiceImpl method requireIdByPublicId for cycle {}",
                publicId);
        return requireCycle(publicId, coreUsers.resolveCaller()).getId();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, AdmissionCycleRef> refsByIdForCaller(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashMap<>();
        }
        CallerContext caller = coreUsers.resolveCaller();

        Map<Long, AdmissionCycleRef> refs = new HashMap<>();
        for (AdmissionCycle cycle : repository.findAllById(ids)) {
            if (!caller.getInstituteId().equals(cycle.getCustomerId())) {
                continue;
            }
            refs.put(cycle.getId(), new AdmissionCycleRef(
                    cycle.getPublicId(), cycle.getCode(), cycle.getName(),
                    cycle.getOfferValidityDays() == null ? 10 : cycle.getOfferValidityDays()));
        }
        return refs;
    }

    @Override
    @Transactional(readOnly = true)
    public CodeSuggestionResponse suggestCode() {
        logger.debug("Inside AdmissionCycleServiceImpl method suggestCode");
        try {
            CallerContext caller = coreUsers.resolveCaller();
            String base = "ADM-" + java.time.LocalDate.now().getYear();

            for (int attempt = 1; attempt <= MAX_CODE_ATTEMPTS; attempt++) {
                /* ADM-2026 for the first intake of the year, ADM-2026-2 for a second one.
                   An institution admitting twice a year reads the second as what it is. */
                String candidate = attempt == 1 ? base : base + "-" + attempt;

                if (!repository.existsByCodeAndCustomerId(candidate, caller.getInstituteId())) {
                    CodeSuggestionResponse suggestion = new CodeSuggestionResponse();
                    suggestion.setCode(candidate);
                    suggestion.setAttemptsTried(attempt - 1);
                    return suggestion;
                }
            }
            throw new DuplicateResourceException(NO_CODE_LEFT);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to suggest an admission cycle code", unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public int offerValidityDaysFor(Long cycleId) {
        return repository.findById(cycleId)
                .map(AdmissionCycle::getOfferValidityDays)
                .orElse(10);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOpen(Long cycleId) {
        return repository.findById(cycleId)
                .map(cycle -> cycle.getStatus() == AdmissionCycleStatus.OPEN)
                .orElse(false);
    }

    // ---- The work -----------------------------------------------------------

    private AdmissionCycle requireCycle(String publicId, CallerContext caller) {
        return repository.findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    /** A window that ends before it begins is a typo, and the database would not say which. */
    private void refuseBadWindow(AdmissionCycleRequest request) {
        if (request.getOpensOn() != null && request.getClosesOn() != null
                && request.getClosesOn().isBefore(request.getOpensOn())) {
            throw new InvalidReferenceException("closesOn", BAD_WINDOW);
        }
    }

    private long countApplications(AdmissionCycle cycle, CallerContext caller) {
        return applications.countByCustomerIdAndCycleId(caller.getInstituteId(), cycle.getId());
    }

    /**
     * The intakes, with their counts and the names of the people who touched them.
     *
     * <p>Names resolved in one call for the whole list, as everywhere else: a page of intakes
     * written by the same registrar costs one lookup rather than one per row.
     */
    private List<AdmissionCycleResponse> withNames(List<AdmissionCycle> cycles, CallerContext caller) {
        Set<Long> userIds = cycles.stream()
                .flatMap(cycle -> Stream.of(cycle.getCreator(), cycle.getLastModifier()))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> names = userNames.namesByIdFor(userIds);

        List<AdmissionCycleResponse> responses = new ArrayList<>(cycles.size());
        for (AdmissionCycle cycle : cycles) {
            AdmissionCycleResponse response =
                    mapper.toCycleResponse(cycle, countApplications(cycle, caller));
            response.setCreatorName(names.get(cycle.getCreator()));
            response.setLastModifierName(names.get(cycle.getLastModifier()));
            responses.add(response);
        }
        return responses;
    }

    private String newPublicId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }
}
