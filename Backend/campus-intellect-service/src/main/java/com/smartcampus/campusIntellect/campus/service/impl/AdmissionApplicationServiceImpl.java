package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationRequest;
import com.smartcampus.campusIntellect.campus.dto.AdmissionCycleRef;
import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.AdmissionFunnelResponse;
import com.smartcampus.campusIntellect.campus.dto.ApplicationDecisionRequest;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramRef;
import com.smartcampus.campusIntellect.campus.dto.StudentRef;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.AdmissionMapper;
import com.smartcampus.campusIntellect.campus.model.AdmissionApplication;
import com.smartcampus.campusIntellect.campus.model.ApplicationDecision;
import com.smartcampus.campusIntellect.campus.model.ApplicationStage;
import com.smartcampus.campusIntellect.campus.model.ApplicationStatus;
import com.smartcampus.campusIntellect.campus.repository.AdmissionApplicationRepository;
import com.smartcampus.campusIntellect.campus.search.CampusSearch;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.AdmissionCycleService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.service.StudentIdentityGuard;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import com.smartcampus.campusIntellect.campus.specification.AdmissionApplicationSpecification;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Implementation of {@link AdmissionApplicationService}.
 *
 * <p>Owns {@code ADMISSION_APPLICATION} and, with it, the order the process runs in. Every
 * method that moves an application states which stages it may be called from and refuses the
 * rest by name, so "you cannot do that yet" is a sentence an administrator can act on rather
 * than a constraint violation.
 *
 * <p>What it deliberately does not do is create a student. The chain ends at
 * {@code markEnrolled}, which records the student somebody else made - and the only somebody
 * else is the enrolment service, reached from an accepted offer.
 */
@Service("campusAdmissionApplicationService")
public class AdmissionApplicationServiceImpl implements AdmissionApplicationService {

    private static final Logger logger = LogManager.getLogger(AdmissionApplicationServiceImpl.class);

    private static final String DEFAULT_SORT = "createdTime";

    private static final String NOT_FOUND = "No application with id %s at this institute.";
    private static final String SEARCH_FAILED = "The applications could not be read.";
    private static final String COUNT_FAILED = "The applications could not be counted.";
    private static final String READ_FAILED = "The application could not be read.";
    private static final String SAVE_FAILED = "The application could not be saved.";

    private static final String CYCLE_CLOSED =
            "That intake is not taking applications. Open it first, or file this under an open one.";
    private static final String NO_PROGRAMME =
            "Say which programme this application is for before submitting it.";
    private static final String NO_CONTACT =
            "An application needs an email address or a phone number before it can be submitted: "
            + "a decision nobody can be told about is not a decision.";
    private static final String ALREADY_SUBMITTED =
            "This application was submitted on %s.";
    private static final String NOT_SUBMITTED =
            "This application has not been submitted yet, so there is nothing to decide on.";
    private static final String ALREADY_DECIDED =
            "This application was already decided: %s.";
    private static final String DECIDED_EDIT =
            "This application has been decided and can no longer be edited. The figures behind a "
            + "decision are what make it readable later.";
    private static final String REJECTION_NEEDS_REASON =
            "Say why the application was rejected. It is the decision somebody will be asked to explain.";
    private static final String NOT_SELECTED =
            "An offer can only be issued to a selected application. This one is %s.";
    private static final String NO_OFFER_OUT =
            "No offer has been issued on this application.";
    private static final String NOT_ACCEPTED =
            "This applicant has not accepted an offer, so there is no place to enrol them into.";
    private static final String ALREADY_ENROLLED =
            "This application has already been enrolled as a student.";
    private static final String CANNOT_WITHDRAW =
            "An enrolled application cannot be withdrawn. The student record is what changes now.";

    /** The stages an application may still be filled in at. */
    private static final Set<ApplicationStage> BEFORE_SUBMISSION = EnumSet.of(
            ApplicationStage.ENQUIRY, ApplicationStage.FORM_STARTED,
            ApplicationStage.DOCUMENTS_PENDING);

    /** The stages a decision may be made at. */
    private static final Set<ApplicationStage> AWAITING_DECISION = EnumSet.of(
            ApplicationStage.SUBMITTED, ApplicationStage.UNDER_VERIFICATION,
            ApplicationStage.INTERVIEW_SCHEDULED, ApplicationStage.MERIT_LIST);

    private final AdmissionApplicationRepository repository;
    private final AdmissionMapper mapper;
    private final AdmissionCycleService cycles;
    private final ProgramService programs;
    private final InstitutionService institutions;
    private final CoreUserIntegrationService coreUsers;
    private final CoreUserDirectoryService userNames;
    private final StudentIdentityGuard identities;

    /** Asked only to name the student an enrolled application became. */
    private final StudentService students;

    public AdmissionApplicationServiceImpl(AdmissionApplicationRepository repository,
                                           AdmissionMapper mapper,
                                           AdmissionCycleService cycles,
                                           ProgramService programs,
                                           InstitutionService institutions,
                                           CoreUserIntegrationService coreUsers,
                                           CoreUserDirectoryService userNames,
                                           StudentIdentityGuard identities,
                                           StudentService students) {
        this.repository = repository;
        this.mapper = mapper;
        this.cycles = cycles;
        this.programs = programs;
        this.institutions = institutions;
        this.coreUsers = coreUsers;
        this.userNames = userNames;
        this.identities = identities;
        this.students = students;
    }

    // ---- Reading ------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AdmissionApplicationResponse> search(FiqlSearchRequest request,
                                                              String cyclePublicId,
                                                              String programPublicId) {
        logger.info("Inside AdmissionApplicationServiceImpl method search with filter {}",
                request == null ? null : request.getFilter());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            CampusSearch<AdmissionApplication> search =
                    searchFor(caller, cyclePublicId, programPublicId);

            Page<AdmissionApplication> page = repository.findAll(
                    search.specificationFor(request),
                    search.pageableFor(request, DEFAULT_SORT));

            return search.toPagedResponse(page, request, this::toResponses);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to search applications by filter", unexpected);
            throw new CampusDataAccessException(SEARCH_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long count(FiqlSearchRequest request, String cyclePublicId, String programPublicId) {
        logger.debug("Inside AdmissionApplicationServiceImpl method count");
        try {
            CallerContext caller = coreUsers.resolveCaller();
            return repository.count(
                    searchFor(caller, cyclePublicId, programPublicId).specificationFor(request));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count applications by filter", unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AdmissionApplicationResponse findByPublicId(String publicId) {
        logger.debug("Inside AdmissionApplicationServiceImpl method findByPublicId for {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            return toResponses(List.of(requireApplication(publicId, caller))).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read application {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AdmissionFunnelResponse funnel(String cyclePublicId) {
        logger.debug("Inside AdmissionApplicationServiceImpl method funnel for cycle {}",
                cyclePublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long cycleId = cyclePublicId == null || cyclePublicId.isBlank()
                    ? null : cycles.requireIdByPublicId(cyclePublicId);

            Specification<AdmissionApplication> scope =
                    AdmissionApplicationSpecification.belongsTo(caller.getInstituteId());
            Specification<AdmissionApplication> inCycle =
                    AdmissionApplicationSpecification.inCycle(cycleId);
            if (inCycle != null) {
                scope = scope.and(inCycle);
            }

            AdmissionFunnelResponse funnel = new AdmissionFunnelResponse();
            funnel.setCyclePublicId(cyclePublicId);
            funnel.setTotal(repository.count(scope));

            List<AdmissionFunnelResponse.StageCount> counts = new ArrayList<>();
            for (ApplicationStage stage : ApplicationStage.values()) {
                long applications = repository.count(
                        scope.and(AdmissionApplicationSpecification.atStage(stage)));

                AdmissionFunnelResponse.StageCount count = new AdmissionFunnelResponse.StageCount();
                count.setStage(stage.name());
                count.setApplications(applications);
                counts.add(count);

                if (stage == ApplicationStage.ENROLLED) {
                    funnel.setEnrolled(applications);
                }
                if (stage == ApplicationStage.CLOSED) {
                    funnel.setClosed(applications);
                }
            }
            funnel.setStages(counts);
            return funnel;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count the admission funnel", unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    // ---- Writing ------------------------------------------------------------

    @Override
    @Transactional
    public AdmissionApplicationResponse create(AdmissionApplicationRequest request) {
        logger.info("Inside AdmissionApplicationServiceImpl method create for cycle {}",
                request.getCyclePublicId());
        try {
            CallerContext caller = coreUsers.resolveCaller();

            Long cycleId = cycles.requireIdByPublicId(request.getCyclePublicId());
            if (!cycles.isOpen(cycleId)) {
                throw new InvalidReferenceException("cyclePublicId", CYCLE_CLOSED);
            }

            Long programId = programIdFrom(request);

            /* Somebody who is already a student here is not a new admission. Caught at the
               counter, where the person is standing, rather than at enrolment weeks later. */
            identities.refuseDuplicate(identityIn(request), institutions.resolveForCaller(), null);

            AdmissionApplication application =
                    mapper.toNewApplication(request, cycleId, programId);
            application.setPublicId(newPublicId());
            application.setInstitutionId(institutions.resolveForCaller());
            application.setApplicationNumber(nextApplicationNumber(caller, cycleId, application));
            application.setStage(ApplicationStage.FORM_STARTED);
            application.setStatus(ApplicationStatus.IN_PROGRESS);

            AdmissionApplication saved = repository.save(CampusAudit.stampNew(application, caller));
            logger.info("Took application {} into cycle {}",
                    saved.getApplicationNumber(), request.getCyclePublicId());

            return toResponses(List.of(saved)).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to take an application into cycle {}",
                    request.getCyclePublicId(), unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionApplicationResponse update(String publicId, AdmissionApplicationRequest request) {
        logger.info("Inside AdmissionApplicationServiceImpl method update for {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            AdmissionApplication application = requireApplication(publicId, caller);

            if (application.getDecision() != null) {
                throw new InvalidReferenceException("publicId", DECIDED_EDIT);
            }

            identities.refuseDuplicate(identityIn(request), application.getInstitutionId(), null);
            mapper.applyApplicationUpdate(application, request, programIdFrom(request));
            AdmissionApplication saved = repository.save(CampusAudit.stampChange(application, caller));

            return toResponses(List.of(saved)).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to update application {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionApplicationResponse submit(String publicId) {
        logger.info("Inside AdmissionApplicationServiceImpl method submit for {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            AdmissionApplication application = requireApplication(publicId, caller);

            if (!BEFORE_SUBMISSION.contains(application.getStage())) {
                throw new InvalidReferenceException("stage",
                        String.format(ALREADY_SUBMITTED, application.getSubmittedAt()));
            }
            if (application.getProgramId() == null) {
                throw new InvalidReferenceException("programPublicId", NO_PROGRAMME);
            }
            if (blank(application.getApplicantEmail()) && blank(application.getApplicantPhone())) {
                throw new InvalidReferenceException("applicantEmail", NO_CONTACT);
            }

            application.setStage(ApplicationStage.UNDER_VERIFICATION);
            application.setStatus(ApplicationStatus.IN_PROGRESS);
            application.setSubmittedAt(LocalDateTime.now());

            AdmissionApplication saved = repository.save(CampusAudit.stampChange(application, caller));
            logger.info("Application {} submitted for verification", saved.getApplicationNumber());

            return toResponses(List.of(saved)).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to submit application {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionApplicationResponse decide(String publicId, ApplicationDecisionRequest request) {
        logger.info("Inside AdmissionApplicationServiceImpl method decide for {} as {}",
                publicId, request.getDecision());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            AdmissionApplication application = requireApplication(publicId, caller);

            if (application.getSubmittedAt() == null) {
                throw new InvalidReferenceException("stage", NOT_SUBMITTED);
            }
            if (!AWAITING_DECISION.contains(application.getStage())) {
                throw new InvalidReferenceException("stage",
                        String.format(ALREADY_DECIDED, application.getStage()));
            }
            if (request.getDecision() == ApplicationDecision.REJECTED && blank(request.getRemarks())) {
                throw new InvalidReferenceException("remarks", REJECTION_NEEDS_REASON);
            }

            application.setDecision(request.getDecision());
            application.setDecidedAt(LocalDateTime.now());
            application.setDecidedBy(caller.getUserId());
            application.setDecisionRemarks(request.getRemarks());

            if (request.getMeritScore() != null) {
                application.setMeritScore(request.getMeritScore());
            }
            if (request.getMeritRank() != null) {
                application.setMeritRank(request.getMeritRank());
            }

            if (request.getDecision() == ApplicationDecision.REJECTED) {
                application.setStage(ApplicationStage.CLOSED);
                application.setStatus(ApplicationStatus.REJECTED);
            } else {
                /* Selected and waitlisted both sit on the merit list. What separates them is
                   the decision itself, which is what the offer step reads. */
                application.setStage(ApplicationStage.MERIT_LIST);
            }

            AdmissionApplication saved = repository.save(CampusAudit.stampChange(application, caller));
            logger.info("Application {} decided: {}", saved.getApplicationNumber(), saved.getDecision());

            return toResponses(List.of(saved)).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to decide application {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public AdmissionApplicationResponse withdraw(String publicId) {
        logger.info("Inside AdmissionApplicationServiceImpl method withdraw for {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            AdmissionApplication application = requireApplication(publicId, caller);

            if (application.getStage() == ApplicationStage.ENROLLED) {
                throw new InvalidReferenceException("stage", CANNOT_WITHDRAW);
            }

            application.setStage(ApplicationStage.CLOSED);
            application.setStatus(ApplicationStatus.WITHDRAWN);

            AdmissionApplication saved = repository.save(CampusAudit.stampChange(application, caller));
            return toResponses(List.of(saved)).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to withdraw application {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    // ---- Steps the offer and enrolment services drive -----------------------

    @Override
    @Transactional
    public void markOfferIssued(String publicId) {
        CallerContext caller = coreUsers.resolveCaller();
        AdmissionApplication application = requireApplication(publicId, caller);

        if (application.getDecision() != ApplicationDecision.SELECTED) {
            throw new InvalidReferenceException("decision", String.format(NOT_SELECTED,
                    application.getDecision() == null ? "not decided yet"
                            : application.getDecision().name().toLowerCase()));
        }

        application.setStage(ApplicationStage.OFFER_ISSUED);
        repository.save(CampusAudit.stampChange(application, caller));
    }

    @Override
    @Transactional
    public void markOfferAccepted(String publicId) {
        CallerContext caller = coreUsers.resolveCaller();
        AdmissionApplication application = requireApplication(publicId, caller);

        if (application.getStage() != ApplicationStage.OFFER_ISSUED) {
            throw new InvalidReferenceException("stage", NO_OFFER_OUT);
        }

        application.setStage(ApplicationStage.OFFER_ACCEPTED);
        repository.save(CampusAudit.stampChange(application, caller));
    }

    @Override
    @Transactional
    public void markOfferDeclined(String publicId) {
        CallerContext caller = coreUsers.resolveCaller();
        AdmissionApplication application = requireApplication(publicId, caller);

        if (application.getStage() != ApplicationStage.OFFER_ISSUED) {
            throw new InvalidReferenceException("stage", NO_OFFER_OUT);
        }

        /* Turning a place down ends the application. The seat goes back to the intake, and
           the applicant is counted as withdrawn rather than rejected: the institution said
           yes, and they said no. */
        application.setStage(ApplicationStage.CLOSED);
        application.setStatus(ApplicationStatus.WITHDRAWN);
        repository.save(CampusAudit.stampChange(application, caller));
    }

    @Override
    @Transactional
    public void markEnrolled(String publicId, Long studentId) {
        CallerContext caller = coreUsers.resolveCaller();
        AdmissionApplication application = requireApplication(publicId, caller);

        if (application.getEnrolledStudentId() != null) {
            throw new InvalidReferenceException("publicId", ALREADY_ENROLLED);
        }
        if (application.getStage() != ApplicationStage.OFFER_ACCEPTED
                && application.getStage() != ApplicationStage.FEE_PENDING) {
            throw new InvalidReferenceException("stage", NOT_ACCEPTED);
        }

        application.setStage(ApplicationStage.ENROLLED);
        application.setStatus(ApplicationStatus.COMPLETED);
        application.setEnrolledStudentId(studentId);
        repository.save(CampusAudit.stampChange(application, caller));

        logger.info("Application {} enrolled as student {}",
                application.getApplicationNumber(), studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public Long requireIdByPublicId(String publicId) {
        return requireApplication(publicId, coreUsers.resolveCaller()).getId();
    }

    // ---- The work -----------------------------------------------------------

    private AdmissionApplication requireApplication(String publicId, CallerContext caller) {
        return repository.findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    private CampusSearch<AdmissionApplication> searchFor(CallerContext caller,
                                                          String cyclePublicId,
                                                          String programPublicId) {
        Specification<AdmissionApplication> always =
                AdmissionApplicationSpecification.belongsTo(caller.getInstituteId());

        if (cyclePublicId != null && !cyclePublicId.isBlank()) {
            always = always.and(AdmissionApplicationSpecification
                    .inCycle(cycles.requireIdByPublicId(cyclePublicId)));
        }
        if (programPublicId != null && !programPublicId.isBlank()) {
            always = always.and(AdmissionApplicationSpecification
                    .forProgram(programs.requireIdByPublicId(programPublicId)));
        }
        return CampusSearch.of(AdmissionApplicationSpecification.SEARCHABLE, always);
    }

    /**
     * The numbers that say who an applicant is.
     *
     * <p>The same four the student guard checks, so "already a student here" is one answer
     * rather than two that can drift apart.
     */
    private StudentIdentityGuard.Identity identityIn(AdmissionApplicationRequest request) {
        return new StudentIdentityGuard.Identity(
                request.getApplicantAadhaar(), request.getApplicantPan(),
                request.getApplicantEmail(), request.getApplicantPhone()).normalised();
    }

    private Long programIdFrom(AdmissionApplicationRequest request) {
        if (request.getProgramPublicId() == null || request.getProgramPublicId().isBlank()) {
            return null;
        }
        return programs.requireIdByPublicId(request.getProgramPublicId());
    }

    /**
     * The next number for an intake: its code, and how many are already in it.
     *
     * <p>Counted rather than kept, and checked before it is used. Two clerks taking an
     * application at the same moment would otherwise be given the same number, and the
     * database's unique key would turn that into a failure for whoever saved second.
     */
    private String nextApplicationNumber(CallerContext caller, Long cycleId,
                                          AdmissionApplication application) {
        String prefix = prefixFor(cycleId);
        long taken = repository.countByCustomerIdAndCycleId(caller.getInstituteId(), cycleId);

        for (int attempt = 1; attempt <= 50; attempt++) {
            String candidate = String.format("%s-%04d", prefix, taken + attempt);
            if (!repository.existsByApplicationNumberAndInstitutionId(
                    candidate, application.getInstitutionId())) {
                return candidate;
            }
        }
        /* Fifty in a row taken is not a busy desk, it is something wrong. A random tail keeps
           the application takeable rather than losing the applicant in front of somebody. */
        return String.format("%s-%s", prefix, UUID.randomUUID().toString().substring(0, 6));
    }

    /** The intake's own code, short enough to leave room for the number. */
    private String prefixFor(Long cycleId) {
        AdmissionCycleRef cycle = cycles.refsByIdForCaller(List.of(cycleId)).get(cycleId);
        String code = cycle == null ? "APP" : cycle.code();
        return code.length() > 20 ? code.substring(0, 20) : code;
    }

    /**
     * The applications as responses, with the programme, the intake and the names filled in.
     *
     * <p>One lookup for the page rather than one per row, the same way every other list here
     * resolves what it did not store.
     */
    private List<AdmissionApplicationResponse> toResponses(List<AdmissionApplication> rows) {
        Map<Long, ProgramRef> programRefs = programs.refsByIdForCaller(rows.stream()
                .map(AdmissionApplication::getProgramId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        Map<Long, AdmissionCycleRef> cycleRefs = cycles.refsByIdForCaller(rows.stream()
                .map(AdmissionApplication::getCycleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        /* The students these applications became, so a reader can follow an admission
           through to the record it produced. */
        Map<Long, StudentRef> studentRefs = students.refsByIdForCaller(rows.stream()
                .map(AdmissionApplication::getEnrolledStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        Map<Long, String> names = userNames.namesByIdFor(rows.stream()
                .flatMap(row -> Stream.of(row.getCreator(), row.getLastModifier(), row.getDecidedBy()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        List<AdmissionApplicationResponse> responses = new ArrayList<>(rows.size());
        for (AdmissionApplication row : rows) {
            AdmissionApplicationResponse response = mapper.toApplicationResponse(row);

            ProgramRef program = row.getProgramId() == null ? null : programRefs.get(row.getProgramId());
            if (program != null) {
                response.setProgramPublicId(program.publicId());
                response.setProgramName(program.name());
            }

            AdmissionCycleRef cycle = cycleRefs.get(row.getCycleId());
            if (cycle != null) {
                response.setCyclePublicId(cycle.publicId());
                response.setCycleName(cycle.name());
            }

            StudentRef student = row.getEnrolledStudentId() == null
                    ? null : studentRefs.get(row.getEnrolledStudentId());
            if (student != null) {
                response.setEnrolledStudentPublicId(student.publicId());
                response.setAdmissionNumber(student.admissionNumber());
            }

            response.setCreatorName(nameOf(names, row.getCreator()));
            response.setLastModifierName(nameOf(names, row.getLastModifier()));
            response.setDecidedByName(nameOf(names, row.getDecidedBy()));
            response.setAllowedActions(allowedActionsFor(row));
            responses.add(response);
        }
        return responses;
    }

    /**
     * One name from the lookup, for an id that may not be there.
     *
     * <p>Null-safe on both sides. A nobody-touched-it-yet row has no creator, and the
     * directory returns an immutable map when campus-core could not be reached - which throws
     * rather than answering null when asked about a null id.
     */
    private String nameOf(Map<Long, String> names, Long userId) {
        return userId == null ? null : names.get(userId);
    }

    /**
     * What may be done to an application now.
     *
     * <p>Worked out here, from the stage, so the screen and the server cannot disagree about
     * which buttons should be there. The offer actions are listed when the stage says an offer
     * is out; whether that offer is still live is the offer's own business, and the screen gets
     * that from the offer beside it.
     */
    private List<String> allowedActionsFor(AdmissionApplication application) {
        List<String> actions = new ArrayList<>();

        if (BEFORE_SUBMISSION.contains(application.getStage())) {
            actions.add("EDIT");
            actions.add("SUBMIT");
        }
        if (application.getSubmittedAt() != null && AWAITING_DECISION.contains(application.getStage())
                && application.getDecision() == null) {
            actions.add("DECIDE");
        }
        if (application.getDecision() == ApplicationDecision.SELECTED
                && application.getStage() == ApplicationStage.MERIT_LIST) {
            actions.add("ISSUE_OFFER");
        }
        if (application.getStage() == ApplicationStage.OFFER_ISSUED) {
            actions.add("ACCEPT_OFFER");
            actions.add("DECLINE_OFFER");
        }
        if (application.getStage() == ApplicationStage.OFFER_ACCEPTED
                || application.getStage() == ApplicationStage.FEE_PENDING) {
            actions.add("ENROL");
        }
        if (application.getStage() != ApplicationStage.ENROLLED
                && application.getStage() != ApplicationStage.CLOSED) {
            actions.add("WITHDRAW");
        }
        return actions;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String newPublicId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }
}
