package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.BatchRef;
import com.smartcampus.campusIntellect.campus.dto.BatchRequest;
import com.smartcampus.campusIntellect.campus.dto.BatchResponse;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.model.Batch;
import com.smartcampus.campusIntellect.campus.model.BatchStatus;
import com.smartcampus.campusIntellect.campus.repository.AdmissionLookupDao;
import com.smartcampus.campusIntellect.campus.repository.BatchRepository;
import com.smartcampus.campusIntellect.campus.repository.StudentRepository;
import com.smartcampus.campusIntellect.campus.service.BatchService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Implementation of {@link BatchService}.
 *
 * <p>Owns {@code BATCH}. The programme behind each one comes from the programme service and the
 * head count from the student repository: a batch knows which programme it belongs to, and how
 * full it is, without either of them being stored here and going stale.
 */
@Service("campusBatchService")
public class BatchServiceImpl implements BatchService {

    private static final Logger logger = LogManager.getLogger(BatchServiceImpl.class);

    private static final String NOT_FOUND = "No batch with id %s at this institute.";
    private static final String READ_FAILED = "The batches could not be read.";
    private static final String SAVE_FAILED = "The batch could not be saved.";
    private static final String CODE_IN_USE = "This institution already has a batch with code %s.";
    private static final String NO_CALENDAR =
            "This institution has no academic year yet. A batch is admitted in one, so the "
            + "calendar has to exist first.";
    private static final String NO_CODE_LEFT =
            "Every code this programme and year can produce is taken. Name the batch yourself.";

    /** Enough tries that a busy institution is never stuck, and few enough to end. */
    private static final int MAX_CODE_ATTEMPTS = 50;

    private final BatchRepository repository;
    private final StudentRepository students;
    private final ProgramService programs;
    private final InstitutionService institutions;
    private final AdmissionLookupDao lookups;
    private final CoreUserIntegrationService coreUsers;
    private final CoreUserDirectoryService userNames;

    public BatchServiceImpl(BatchRepository repository,
                            StudentRepository students,
                            ProgramService programs,
                            InstitutionService institutions,
                            AdmissionLookupDao lookups,
                            CoreUserIntegrationService coreUsers,
                            CoreUserDirectoryService userNames) {
        this.repository = repository;
        this.students = students;
        this.programs = programs;
        this.institutions = institutions;
        this.lookups = lookups;
        this.coreUsers = coreUsers;
        this.userNames = userNames;
    }

    // ---- Reading ------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<BatchResponse> findAll(String programPublicId, boolean activeOnly) {
        logger.debug("Inside BatchServiceImpl method findAll for programme {} activeOnly={}",
                programPublicId, activeOnly);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long programId = programPublicId == null || programPublicId.isBlank()
                    ? null : programs.requireIdByPublicId(programPublicId);

            List<Batch> batches = batchesFor(caller, programId, activeOnly);
            return decorate(batches, caller);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the batches of programme {}", programPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    private List<Batch> batchesFor(CallerContext caller, Long programId, boolean activeOnly) {
        Long institute = caller.getInstituteId();

        if (programId != null && activeOnly) {
            return repository.findByCustomerIdAndProgramIdAndStatusOrderByIdDesc(
                    institute, programId, BatchStatus.ACTIVE);
        }
        if (programId != null) {
            return repository.findByCustomerIdAndProgramIdOrderByIdDesc(institute, programId);
        }
        if (activeOnly) {
            return repository.findByCustomerIdAndStatusOrderByIdDesc(institute, BatchStatus.ACTIVE);
        }
        return repository.findByCustomerIdOrderByIdDesc(institute);
    }

    @Override
    @Transactional(readOnly = true)
    public BatchResponse findByPublicId(String publicId) {
        logger.debug("Inside BatchServiceImpl method findByPublicId for batch {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            return decorate(List.of(requireBatch(publicId, caller)), caller).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read batch {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CodeSuggestionResponse suggestCode(String programPublicId) {
        logger.debug("Inside BatchServiceImpl method suggestCode for programme {}", programPublicId);
        try {
            ProgramResponse program = programs.findByPublicId(programPublicId);
            Long institutionId = institutions.resolveForCaller();
            int year = LocalDate.now().getYear();

            String base = codeBaseOf(program.getCode(), year);

            for (int attempt = 1; attempt <= MAX_CODE_ATTEMPTS; attempt++) {
                String candidate = attempt == 1 ? base : base + "-" + attempt;
                if (!repository.existsByCodeAndInstitutionId(candidate, institutionId)) {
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
            logger.error("Failed to suggest a batch code for programme {}",
                    programPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /**
     * The code a batch is proposed: the programme's own, and the year it admits.
     *
     * <p>{@code BTECH-CSE} admitting in 2026 gives {@code BTECH-CSE-2026}, which is what the
     * notice board says. Trimmed to what the column holds, from the front of the programme
     * code rather than the back, because the year is the part that must survive.
     */
    private String codeBaseOf(String programCode, int year) {
        String cleaned = (programCode == null ? "B" : programCode)
                .replaceAll("[^A-Za-z0-9-]", "")
                .toUpperCase(Locale.ROOT);

        String suffix = "-" + year;
        int room = 30 - suffix.length() - 3;

        String prefix = cleaned.length() <= room ? cleaned : cleaned.substring(0, Math.max(room, 1));
        return prefix + suffix;
    }

    // ---- Writing ------------------------------------------------------------

    @Override
    @Transactional
    public BatchResponse create(BatchRequest request) {
        logger.info("Inside BatchServiceImpl method create for batch {}", request.getCode());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long institutionId = institutions.resolveForCaller();
            Long programId = programs.requireIdByPublicId(request.getProgramPublicId());

            String code = request.getCode().trim();
            if (repository.existsByCodeAndInstitutionId(code, institutionId)) {
                throw new DuplicateResourceException(String.format(CODE_IN_USE, code));
            }

            Long academicYearId = lookups.currentAcademicYearId(caller.getInstituteId(), institutionId);
            if (academicYearId == null) {
                throw new InvalidReferenceException("academicYear", NO_CALENDAR);
            }

            Batch batch = new Batch();
            batch.setPublicId(newPublicId());
            batch.setInstitutionId(institutionId);
            batch.setProgramId(programId);
            batch.setAdmissionYearId(academicYearId);
            applyEditable(batch, request);
            batch.setExpectedGraduationYear(request.getExpectedGraduationYear() == null
                    ? graduationYearFor(request.getProgramPublicId())
                    : request.getExpectedGraduationYear());

            Batch saved = repository.save(CampusAudit.stampNew(batch, caller));
            logger.info("Opened batch {} ({}) on programme {}",
                    saved.getPublicId(), saved.getCode(), request.getProgramPublicId());

            return decorate(List.of(saved), caller).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to open batch {}", request.getCode(), unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public BatchResponse update(String publicId, BatchRequest request) {
        logger.info("Inside BatchServiceImpl method update for batch {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Batch batch = requireBatch(publicId, caller);

            String code = request.getCode().trim();
            if (!batch.getCode().equals(code)
                    && repository.existsByCodeAndInstitutionId(code, batch.getInstitutionId())) {
                throw new DuplicateResourceException(String.format(CODE_IN_USE, code));
            }

            /* The programme is deliberately not applied. Moving a batch to another programme
               would move every student in it, which is a transfer and not an edit. */
            applyEditable(batch, request);
            if (request.getExpectedGraduationYear() != null) {
                batch.setExpectedGraduationYear(request.getExpectedGraduationYear());
            }

            Batch saved = repository.save(CampusAudit.stampChange(batch, caller));
            return decorate(List.of(saved), caller).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to update batch {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public BatchResponse complete(String publicId) {
        logger.info("Inside BatchServiceImpl method complete for batch {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Batch batch = requireBatch(publicId, caller);

            batch.setStatus(BatchStatus.COMPLETED);
            Batch saved = repository.save(CampusAudit.stampChange(batch, caller));

            return decorate(List.of(saved), caller).get(0);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to complete batch {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public BatchRef refFor(Long batchId) {
        if (batchId == null) {
            return null;
        }
        return refsByIdForCaller(List.of(batchId)).get(batchId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, BatchRef> refsByIdForCaller(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashMap<>();
        }
        CallerContext caller = coreUsers.resolveCaller();

        Map<Long, BatchRef> refs = new HashMap<>();
        for (Batch batch : repository.findAllById(ids)) {
            if (!caller.getInstituteId().equals(batch.getCustomerId())) {
                continue;
            }
            refs.put(batch.getId(),
                    new BatchRef(batch.getPublicId(), batch.getCode(), batch.getName()));
        }
        return refs;
    }

    @Override
    @Transactional(readOnly = true)
    public Long requireIdByPublicId(String publicId) {
        return requireBatch(publicId, coreUsers.resolveCaller()).getId();
    }

    // ---- The work -----------------------------------------------------------

    private Batch requireBatch(String publicId, CallerContext caller) {
        return repository.findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    private void applyEditable(Batch batch, BatchRequest request) {
        batch.setCode(request.getCode().trim());
        batch.setName(request.getName().trim());
        batch.setIntakeCapacity(request.getIntakeCapacity());

        if (request.getStatus() != null) {
            batch.setStatus(request.getStatus());
        }
    }

    /** This year plus however long the programme runs, rounded up to a whole year. */
    private Integer graduationYearFor(String programPublicId) {
        ProgramResponse program = programs.findByPublicId(programPublicId);
        BigDecimal years = program.getDurationYears();

        if (years == null) {
            return null;
        }
        return LocalDate.now().getYear() + years.setScale(0, java.math.RoundingMode.CEILING).intValue();
    }

    /**
     * The batches, with the programme they belong to, how full they are and who touched them.
     *
     * <p>One query per thing for the whole list rather than per row, the same way every other
     * list here resolves what it did not store.
     */
    private List<BatchResponse> decorate(List<Batch> batches, CallerContext caller) {
        Map<Long, com.smartcampus.campusIntellect.campus.dto.ProgramRef> programRefs =
                programs.refsByIdForCaller(batches.stream()
                        .map(Batch::getProgramId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet()));

        Map<Long, String> names = userNames.namesByIdFor(batches.stream()
                .flatMap(batch -> Stream.of(batch.getCreator(), batch.getLastModifier()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        List<BatchResponse> responses = new ArrayList<>(batches.size());
        for (Batch batch : batches) {
            BatchResponse response = new BatchResponse();
            response.setPublicId(batch.getPublicId());
            response.setCode(batch.getCode());
            response.setName(batch.getName());
            response.setIntakeCapacity(batch.getIntakeCapacity());
            response.setExpectedGraduationYear(batch.getExpectedGraduationYear());
            response.setStatus(batch.getStatus());
            response.setRowVersion(batch.getRowVersion());
            response.setCreator(batch.getCreator());
            response.setCreatedTime(batch.getCreatedTime());
            response.setLastModifier(batch.getLastModifier());
            response.setModifiedTime(batch.getModifiedTime());

            var program = programRefs.get(batch.getProgramId());
            if (program != null) {
                response.setProgramPublicId(program.publicId());
                response.setProgramName(program.name());
            }

            long inBatch = students.countByCustomerIdAndBatchId(
                    caller.getInstituteId(), batch.getId());
            response.setStudents(inBatch);
            response.setPlacesLeft(batch.getIntakeCapacity() == null
                    ? 0 : Math.max(0, batch.getIntakeCapacity() - inBatch));

            response.setCreatorName(nameOf(names, batch.getCreator()));
            response.setLastModifierName(nameOf(names, batch.getLastModifier()));
            responses.add(response);
        }
        return responses;
    }

    /** Null-safe both ways: the directory answers with an immutable map when core is down. */
    private String nameOf(Map<Long, String> names, Long userId) {
        return userId == null ? null : names.get(userId);
    }

    private String newPublicId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }
}
