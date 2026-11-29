package com.smartcampus.campusIntellect.campus.service.impl;

import com.enttribe.core.generic.dao.IGenericDao;
import com.enttribe.core.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramRef;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentRef;
import com.smartcampus.campusIntellect.campus.dto.StudentRequest;
import com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.integration.CoreIdentityService;
import com.smartcampus.campusIntellect.campus.model.AdmissionType;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.StudentCodeGenerator;
import com.smartcampus.campusIntellect.campus.service.StudentIdentityGuard;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import com.smartcampus.campusIntellect.campus.dto.BatchRef;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.dto.BatchResponse;
import com.smartcampus.campusIntellect.campus.service.BatchService;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentStatusHistoryResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentStatusRequest;
import com.smartcampus.campusIntellect.campus.model.StudentStatusHistory;
import com.smartcampus.campusIntellect.campus.repository.StudentStatusHistoryRepository;
import com.smartcampus.campusIntellect.campus.dto.AddressRequest;
import com.smartcampus.campusIntellect.campus.dto.AddressResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentEducationRequest;
import com.smartcampus.campusIntellect.campus.dto.StudentEducationResponse;
import com.smartcampus.campusIntellect.campus.model.AddressOwnerType;
import com.smartcampus.campusIntellect.campus.model.RecordVerification;
import com.smartcampus.campusIntellect.campus.model.StudentPriorEducation;
import com.smartcampus.campusIntellect.campus.repository.StudentPriorEducationRepository;
import com.smartcampus.campusIntellect.campus.service.PersonAddressService;
import com.smartcampus.campusIntellect.campus.dto.StudentResponse;
import com.smartcampus.campusIntellect.campus.dto.StudentSearchRequest;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.StudentMapper;
import com.smartcampus.campusIntellect.campus.model.Student;
import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import com.smartcampus.campusIntellect.campus.repository.StudentDao;
import com.smartcampus.campusIntellect.campus.repository.StudentRepository;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import com.smartcampus.campusIntellect.campus.specification.StudentSpecification;
import com.smartcampus.campusIntellect.campus.util.PageRequests;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of {@link StudentService}.
 *
 * <p>The department and programme filters are resolved through the services that own those rows
 * - this one never reads the department or programme tables itself.
 */
@Service("campusStudentService")
public class StudentServiceImpl extends AbstractService<Long, Student> implements StudentService {

    private static final Logger logger = LogManager.getLogger(StudentServiceImpl.class);

    private static final String NOT_FOUND = "No student with id %s at this institute.";
    private static final String DEFAULT_SORT = "admissionNumber";

    private static final String SEARCH_FAILED = "The students could not be read.";
    private static final String COUNT_FAILED = "The students could not be counted.";
    private static final String READ_FAILED = "The student could not be read.";
    private static final String SAVE_FAILED = "The student could not be saved.";

    private static final String MARKS_ABOVE_TOTAL =
            "A qualification cannot be marked %s out of %s.";
    private static final String NO_SUCH_BATCH = "This institute has no batch with id %s.";
    private static final String WRONG_PROGRAMME =
            "That batch belongs to another programme. A student's batch has to be one of the "
            + "programme they are on.";
    private static final String NUMBER_IN_USE =
            "This institution already has a student with code %s.";
    private static final String ALREADY_IN_STATE = "This student is already %s.";
    private static final String REASON_NEEDED =
            "Say why. Taking a student off the rolls is a decision somebody will be asked "
            + "to explain, and the record is where the answer lives.";

    /** The states a student is moved into when they stop attending. */
    private static final java.util.Set<StudentStatus> LEAVING = java.util.EnumSet.of(
            StudentStatus.ON_HOLD, StudentStatus.SUSPENDED, StudentStatus.DETAINED,
            StudentStatus.DROPPED_OUT, StudentStatus.TRANSFERRED, StudentStatus.CANCELLED);

    private static final String NO_CODE_LEFT =
            "Every student code this institution's code can produce is taken. Widen the code "
            + "in the institution's settings.";

    private final StudentRepository repository;
    private final StudentDao dao;
    private final StudentMapper mapper;
    private final CoreUserIntegrationService coreUsers;
    private final DepartmentService departments;
    private final ProgramService programs;
    private final InstitutionService institutions;
    private final StudentIdentityGuard identities;
    private final BatchService batches;
    private final CoreUserDirectoryService userNames;
    private final CoreIdentityService coreIdentities;
    private final StudentCodeGenerator codes;
    private final StudentStatusHistoryRepository history;
    private final StudentPriorEducationRepository education;
    private final PersonAddressService addresses;

    public StudentServiceImpl(StudentRepository repository,
                              StudentDao dao,
                              StudentMapper mapper,
                              CoreUserIntegrationService coreUsers,
                              DepartmentService departments,
                              ProgramService programs,
                              InstitutionService institutions,
                              StudentIdentityGuard identities,
                              BatchService batches,
                              CoreUserDirectoryService userNames,
                              CoreIdentityService coreIdentities,
                              StudentCodeGenerator codes,
                              StudentStatusHistoryRepository history,
                              StudentPriorEducationRepository education,
                              PersonAddressService addresses) {
        this.repository = repository;
        this.dao = dao;
        this.mapper = mapper;
        this.coreUsers = coreUsers;
        this.departments = departments;
        this.programs = programs;
        this.institutions = institutions;
        this.identities = identities;
        this.batches = batches;
        this.userNames = userNames;
        this.coreIdentities = coreIdentities;
        this.codes = codes;
        this.history = history;
        this.education = education;
        this.addresses = addresses;
    }

    @Override
    protected IGenericDao<Long, Student> getDao() {
        return dao;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StudentResponse> search(StudentSearchRequest request) {
        logger.info("Inside StudentServiceImpl method search");
        try {
            StudentSearchRequest filters = orDefaults(request);
            CallerContext caller = coreUsers.resolveCaller();

            Page<Student> page = repository.findAll(
                    specificationFor(filters, caller),
                    PageRequests.of(filters, StudentSpecification.SORTABLE, DEFAULT_SORT));

            logger.debug("Read {} of {} students at institute {}",
                    page.getNumberOfElements(), page.getTotalElements(), caller.getInstituteId());

            return toPagedResponse(page);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to search students", unexpected);
            throw new CampusDataAccessException(SEARCH_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long count(StudentSearchRequest request) {
        logger.info("Inside StudentServiceImpl method count");
        try {
            StudentSearchRequest filters = orDefaults(request);
            CallerContext caller = coreUsers.resolveCaller();

            return repository.count(specificationFor(filters, caller));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count students", unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse findByPublicId(String publicId) {
        logger.info("Inside StudentServiceImpl method findByPublicId for student {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();

            Student student = requireStudent(publicId, caller);

            StudentResponse response = decorated(student);
            response.setAddresses(
                    addresses.addressesFor(AddressOwnerType.STUDENT, student.getId(), caller));
            return response;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read student {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public StudentResponse create(StudentRequest request) {
        logger.info("Inside StudentServiceImpl method create for programme {}",
                request.getProgramPublicId());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long institutionId = institutions.resolveForCaller();

            StudentIdentityGuard.Identity identity = identityIn(request);
            identities.refuseDuplicate(identity, institutionId, null);

            Long programId = programs.requireIdByPublicId(request.getProgramPublicId());

            /* Through the batch service, which owns batches: this one needs to know the
               group exists and belongs to the programme, not how batches are stored. */
            BatchResponse batch = batches.findByPublicId(request.getBatchPublicId());
            if (!request.getProgramPublicId().equals(batch.getProgramPublicId())) {
                throw new InvalidReferenceException("batchPublicId", WRONG_PROGRAMME);
            }

            Student student = new Student();
            student.setPublicId(newPublicId());
            student.setInstitutionId(institutionId);
            student.setProgramId(programId);
            student.setBatchId(batches.requireIdByPublicId(batch.getPublicId()));
            applyEditable(student, request, identity);

            student.setAdmissionNumber(blank(request.getStudentCode())
                    ? nextStudentCode(institutionId)
                    : request.getStudentCode().trim());

            if (repository.existsByAdmissionNumberAndInstitutionId(
                    student.getAdmissionNumber(), institutionId)) {
                throw new DuplicateResourceException(
                        String.format(NUMBER_IN_USE, student.getAdmissionNumber()));
            }

            /* Their number in the class list. Allotted from the batch where the institution
               did not bring one, so a student added mid-year is still in the register
               somewhere sensible rather than at the end with no number at all. */
            if (blank(request.getRollNumber())) {
                student.setRollNumber(nextRollNumber(batch, institutionId));
            }

            Student saved = repository.save(CampusAudit.stampNew(student, caller));
            withCorePerson(saved, request, caller);

            logger.info("Entered existing student {} as {}",
                    saved.getPublicId(), saved.getAdmissionNumber());

            return decorated(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to enter a student", unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public StudentResponse update(String publicId, StudentRequest request) {
        logger.info("Inside StudentServiceImpl method update for student {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Student student = repository
                    .findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                    .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));

            /* The form cannot show an Aadhaar - this API only ever returns its last four
               digits - so a blank one on an edit means "unchanged", not "delete it". Without
               this, correcting somebody's phone number would quietly wipe the one number that
               stops them being entered twice. */
            StudentIdentityGuard.Identity sent = identityIn(request);
            StudentIdentityGuard.Identity identity = sent.aadhaar() == null
                    ? new StudentIdentityGuard.Identity(student.getAadhaarNumber(), sent.pan(),
                            sent.email(), sent.phone())
                    : sent;

            identities.refuseDuplicate(identity, student.getInstitutionId(), student.getId());

            applyEditable(student, request, identity);
            Student saved = repository.save(CampusAudit.stampChange(student, caller));
            withCorePerson(saved, request, caller);

            return decorated(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to update student {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public StudentResponse changeStatus(String publicId, StudentStatusRequest request) {
        logger.info("Inside StudentServiceImpl method changeStatus for student {} to {}",
                publicId, request.getStatus());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Student student = repository
                    .findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                    .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));

            StudentStatus from = student.getStatus();
            StudentStatus to = request.getStatus();

            if (from == to) {
                throw new InvalidReferenceException("status",
                        String.format(ALREADY_IN_STATE, words(to)));
            }
            if (LEAVING.contains(to) && blank(request.getReason())) {
                throw new InvalidReferenceException("reason", REASON_NEEDED);
            }

            LocalDate effective = request.getEffectiveDate() == null
                    ? LocalDate.now() : request.getEffectiveDate();

            student.setStatus(to);
            Student saved = repository.save(CampusAudit.stampChange(student, caller));

            /* The change itself, kept. The column says what they are now; this says when they
               became it and why, which is the question somebody actually asks later. */
            StudentStatusHistory line = new StudentStatusHistory();
            line.setStudentId(saved.getId());
            line.setFromStatus(from);
            line.setToStatus(to);
            line.setEffectiveDate(effective);
            line.setReason(trimmed(request.getReason()));
            line.setChangedBy(caller.getUserId());
            history.save(CampusAudit.stampNew(line, caller));

            logger.info("Student {} moved from {} to {}", publicId, from, to);
            return decorated(saved);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to change the status of student {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentStatusHistoryResponse> statusHistory(String publicId) {
        logger.debug("Inside StudentServiceImpl method statusHistory for student {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Student student = repository
                    .findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                    .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));

            List<StudentStatusHistory> lines = history
                    .findByCustomerIdAndStudentIdOrderByEffectiveDateDesc(
                            caller.getInstituteId(), student.getId());

            Map<Long, String> names = userNames.namesByIdFor(lines.stream()
                    .map(StudentStatusHistory::getChangedBy)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet()));

            List<StudentStatusHistoryResponse> responses = new ArrayList<>(lines.size());
            for (StudentStatusHistory line : lines) {
                StudentStatusHistoryResponse response = new StudentStatusHistoryResponse();
                response.setFromStatus(line.getFromStatus());
                response.setToStatus(line.getToStatus());
                response.setEffectiveDate(line.getEffectiveDate());
                response.setReason(line.getReason());
                response.setRecordedAt(line.getCreatedTime());
                response.setChangedByName(line.getChangedBy() == null
                        ? null : names.get(line.getChangedBy()));
                responses.add(response);
            }
            return responses;

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the status history of student {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CodeSuggestionResponse suggestStudentCode() {
        logger.debug("Inside StudentServiceImpl method suggestStudentCode");
        try {
            Long institutionId = institutions.resolveForCaller();
            String institutionCode = institutions.requireCurrent().getCode();
            long taken = repository.countByCustomerId(coreUsers.resolveCaller().getInstituteId());

            for (int attempt = 1; attempt <= 100; attempt++) {
                String candidate = codes.candidate(institutionCode, (int) taken + attempt);
                if (!repository.existsByAdmissionNumberAndInstitutionId(candidate, institutionId)) {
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
            logger.error("Failed to suggest a student code", unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> addressesFor(String publicId) {
        logger.debug("Inside StudentServiceImpl method addressesFor student {}", publicId);
        CallerContext caller = coreUsers.resolveCaller();
        Student student = requireStudent(publicId, caller);

        return addresses.addressesFor(AddressOwnerType.STUDENT, student.getId(), caller);
    }

    @Override
    @Transactional
    public List<AddressResponse> replaceAddresses(String publicId, List<AddressRequest> requests) {
        logger.info("Inside StudentServiceImpl method replaceAddresses for student {} with {} row(s)",
                publicId, requests == null ? 0 : requests.size());

        CallerContext caller = coreUsers.resolveCaller();
        Student student = requireStudent(publicId, caller);

        return addresses.replaceAddresses(AddressOwnerType.STUDENT, student.getId(),
                student.getInstitutionId(), requests, caller);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentEducationResponse> educationFor(String publicId) {
        logger.debug("Inside StudentServiceImpl method educationFor student {}", publicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Student student = requireStudent(publicId, caller);

            return toEducationResponses(education
                    .findByCustomerIdAndStudentIdOrderByPassingYearAsc(
                            caller.getInstituteId(), student.getId()));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the education of student {}", publicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public List<StudentEducationResponse> replaceEducation(
            String publicId, List<StudentEducationRequest> requests) {
        logger.info("Inside StudentServiceImpl method replaceEducation for student {} with {} row(s)",
                publicId, requests == null ? 0 : requests.size());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Student student = requireStudent(publicId, caller);

            if (requests == null) {
                /* Not the same as an empty list: a caller that sent no qualifications at all
                   is editing something else, and should not have what is on file deleted as
                   a side effect. */
                return educationFor(publicId);
            }

            List<StudentPriorEducation> before = education
                    .findByCustomerIdAndStudentIdOrderByPassingYearAsc(
                            caller.getInstituteId(), student.getId());

            education.deleteByCustomerIdAndStudentId(caller.getInstituteId(), student.getId());
            education.flush();

            List<StudentPriorEducation> rows = new ArrayList<>(requests.size());
            for (StudentEducationRequest request : requests) {
                refuseImpossibleMarks(request);

                StudentPriorEducation row = new StudentPriorEducation();
                row.setStudentId(student.getId());
                row.setEducationLevel(request.getEducationLevel());
                row.setBoardOrUniversity(trimmed(request.getBoardOrUniversity()));
                row.setInstitutionName(trimmed(request.getInstitutionName()));
                row.setStream(trimmed(request.getStream()));
                row.setRollNumber(trimmed(request.getRollNumber()));
                row.setPassingYear(request.getPassingYear());
                row.setMarksObtained(request.getMarksObtained());
                row.setMarksTotal(request.getMarksTotal());
                row.setCgpa(request.getCgpa());
                row.setCertificateNumber(trimmed(request.getCertificateNumber()));
                row.setRemarks(trimmed(request.getRemarks()));
                row.setVerificationStatus(verificationFor(request, before));
                rows.add(CampusAudit.stampNew(row, caller));
            }

            return toEducationResponses(education.saveAll(rows));

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to save the education of student {}", publicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    /**
     * Refuses a mark larger than the mark it is out of.
     *
     * <p>The column has the same rule, and without this the caller would get a server error
     * for what is a typing mistake: 400 out of 50 is not a figure anybody meant.
     *
     * @param request one qualification as it was sent
     * @throws InvalidReferenceException when the marks cannot both be true
     */
    private void refuseImpossibleMarks(StudentEducationRequest request) {
        BigDecimal obtained = request.getMarksObtained();
        BigDecimal total = request.getMarksTotal();

        if (obtained != null && total != null && obtained.compareTo(total) > 0) {
            throw new InvalidReferenceException("marksObtained",
                    String.format(MARKS_ABOVE_TOTAL, obtained, total));
        }
    }

    /**
     * Whether a qualification counts as verified after an edit.
     *
     * <p>What the caller said, where they said anything. Otherwise what was already on file
     * for the same qualification - level, board and year together - so correcting a spelling
     * does not quietly un-verify a mark sheet somebody has checked.
     */
    private RecordVerification verificationFor(StudentEducationRequest request,
                                                List<StudentPriorEducation> before) {
        if (request.getVerified() != null) {
            return request.getVerified()
                    ? RecordVerification.VERIFIED : RecordVerification.PENDING;
        }

        for (StudentPriorEducation existing : before) {
            boolean sameQualification = existing.getEducationLevel() == request.getEducationLevel()
                    && java.util.Objects.equals(existing.getPassingYear(), request.getPassingYear())
                    && sameText(existing.getBoardOrUniversity(), request.getBoardOrUniversity());

            if (sameQualification) {
                return existing.getVerificationStatus();
            }
        }
        return RecordVerification.PENDING;
    }

    private boolean sameText(String left, String right) {
        return left != null && right != null && left.trim().equalsIgnoreCase(right.trim());
    }

    private List<StudentEducationResponse> toEducationResponses(List<StudentPriorEducation> rows) {
        List<StudentEducationResponse> responses = new ArrayList<>(rows.size());
        for (StudentPriorEducation row : rows) {
            StudentEducationResponse response = new StudentEducationResponse();
            response.setEducationLevel(row.getEducationLevel());
            response.setBoardOrUniversity(row.getBoardOrUniversity());
            response.setInstitutionName(row.getInstitutionName());
            response.setStream(row.getStream());
            response.setRollNumber(row.getRollNumber());
            response.setPassingYear(row.getPassingYear());
            response.setMarksObtained(row.getMarksObtained());
            response.setMarksTotal(row.getMarksTotal());
            response.setCgpa(row.getCgpa());
            response.setCertificateNumber(row.getCertificateNumber());
            response.setVerificationStatus(row.getVerificationStatus());
            response.setRemarks(row.getRemarks());

            /* The percentage is the database's, worked out from the two marks. Read back
               rather than computed here so the screen and the column agree. */
            if (row.getMarksObtained() != null && row.getMarksTotal() != null
                    && row.getMarksTotal().signum() > 0) {
                response.setPercentage(row.getMarksObtained()
                        .multiply(java.math.BigDecimal.valueOf(100))
                        .divide(row.getMarksTotal(), 2, java.math.RoundingMode.HALF_UP));
            }
            responses.add(response);
        }
        return responses;
    }

    /** One student of this institute, or a 404 that names the id. */
    @Override
    @Transactional(readOnly = true)
    public Long requireIdByPublicId(String publicId) {
        logger.debug("Inside StudentServiceImpl method requireIdByPublicId for student {}",
                publicId);
        return requireStudent(publicId, coreUsers.resolveCaller()).getId();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, StudentRef> refsByIdForCaller(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashMap<>();
        }
        CallerContext caller = coreUsers.resolveCaller();

        Map<Long, StudentRef> refs = new HashMap<>();
        for (Student student : repository.findAllById(ids)) {
            /* Another institute's student is left out rather than refused: the caller is
               naming rows it already has, not asserting that it may see this one. */
            if (!caller.getInstituteId().equals(student.getCustomerId())) {
                continue;
            }
            refs.put(student.getId(),
                    new StudentRef(student.getPublicId(), student.getAdmissionNumber()));
        }
        return refs;
    }

    private Student requireStudent(String publicId, CallerContext caller) {
        return repository.findByPublicIdAndCustomerId(publicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(String.format(NOT_FOUND, publicId)));
    }

    /** What a status is called in a sentence. */
    private String words(StudentStatus status) {
        return status.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
    }

    /** The fields an administrator may set, on both create and update. */
    private void applyEditable(Student student, StudentRequest request,
                               StudentIdentityGuard.Identity identity) {
        student.setAadhaarNumber(identity.aadhaar());
        student.setPanNumber(identity.pan());
        student.setPersonalEmail(identity.email());
        student.setPersonalPhone(identity.phone());
        student.setEnrollmentNumber(trimmed(request.getRegistrationNumber()));
        student.setRollNumber(trimmed(request.getRollNumber()));
        student.setCurrentYearOfStudy(request.getCurrentYearOfStudy());
        student.setAdmissionDate(request.getAdmissionDate());
        student.setAdmissionType(request.getAdmissionType() == null
                ? AdmissionType.REGULAR : request.getAdmissionType());
        student.setHosteller(Boolean.TRUE.equals(request.getHosteller()));
        student.setUsesTransport(Boolean.TRUE.equals(request.getUsesTransport()));

        /* Active unless told otherwise. Somebody entered from the institution's own register
           is studying there; provisional is for a place that has just been taken. */
        student.setStatus(request.getStatus() == null ? StudentStatus.ACTIVE : request.getStatus());
    }

    /** The numbers that say who this is, with the typing normalised away. */
    private StudentIdentityGuard.Identity identityIn(StudentRequest request) {
        return new StudentIdentityGuard.Identity(
                request.getAadhaarNumber(), request.getPanNumber(),
                request.getPersonalEmail(), request.getPersonalPhone()).normalised();
    }

    /**
     * The person, in campus-core.
     *
     * <p>Allowed to fail, as it is at enrolment: core owns people across the platform, and a
     * student core has not heard of yet is one an administrator can still see and fix.
     * Refusing to enter a student because another service was down would be worse.
     */
    private void withCorePerson(Student student, StudentRequest request, CallerContext caller) {
        try {
            InstitutionResponse institution = institutions.requireCurrent();
            ProgramRef program = programOf(student);

            Long userId = coreIdentities.mirrorStudent(new CoreIdentityService.StudentIdentity(
                    student.getPublicId(),
                    request.getFirstName(),
                    request.getLastName(),
                    request.getDateOfBirth(),
                    request.getGender(),
                    student.getPersonalEmail(),
                    student.getPersonalPhone(),
                    student.getAdmissionNumber(),
                    program == null ? null : program.name(),
                    student.getAdmissionDate(),
                    institution == null ? null : institution.getCode(),
                    institution == null ? null : institution.getName()));

            if (!userId.equals(student.getUserId())) {
                student.setUserId(userId);
                repository.save(CampusAudit.stampChange(student, caller));
            }

        } catch (CoreUnavailableException unavailable) {
            logger.warn("Student {} is stored but not yet mirrored into campus-core: {}",
                    student.getPublicId(), unavailable.getMessage());
        }
    }

    /**
     * A student code nobody has.
     *
     * <p>Counted and then checked, rather than trusted: two administrators adding a student at
     * the same moment would otherwise be handed the same code and the second save would fail
     * on the database's unique key.
     */
    private String nextStudentCode(Long institutionId) {
        String institutionCode = institutions.requireCurrent().getCode();
        long taken = repository.countByCustomerId(coreUsers.resolveCaller().getInstituteId());

        for (int attempt = 1; attempt <= 100; attempt++) {
            String candidate = codes.candidate(institutionCode, (int) taken + attempt);
            if (!repository.existsByAdmissionNumberAndInstitutionId(candidate, institutionId)) {
                return candidate;
            }
        }
        throw new DuplicateResourceException(NO_CODE_LEFT);
    }

    /**
     * The next roll number in a batch.
     *
     * <p>After the highest already given out, not after the count: a batch somebody has left
     * would otherwise reissue a number that is printed on somebody's mark sheet. Numbers the
     * institution typed by hand are read too, so "1, 2, 3" typed in is followed by 4 rather
     * than by a code-shaped number nobody expects.
     *
     * <p>A batch belongs to one programme, and a programme to one department, so "the next
     * number in this batch" is already "the next in this class and this branch".
     */
    private String nextRollNumber(BatchResponse batch, Long institutionId) {
        Long batchId = batches.requireIdByPublicId(batch.getPublicId());
        int highest = highestRollIn(
                repository.rollNumbersIn(coreUsers.resolveCaller().getInstituteId(), batchId));

        for (int attempt = 1; attempt <= 100; attempt++) {
            String candidate = codes.rollCandidate(batch.getCode(), highest + attempt);
            if (!repository.existsByRollNumberAndInstitutionId(candidate, institutionId)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * The biggest number anybody in the batch is already using.
     *
     * <p>Read off the end of each roll number, so {@code DM26-007} and a bare {@code 7} both
     * count as seven. Anything with no digits in it contributes nothing rather than breaking
     * the sequence.
     */
    private int highestRollIn(java.util.List<String> rollNumbers) {
        int highest = 0;
        for (String roll : rollNumbers) {
            java.util.regex.Matcher digits =
                    java.util.regex.Pattern.compile("(\\d+)\\s*$").matcher(roll);
            if (digits.find()) {
                highest = Math.max(highest, Integer.parseInt(digits.group(1)));
            }
        }
        return highest;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String trimmed(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String newPublicId() {
        return java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }

    @Override
    @Transactional(readOnly = true)
    public long countForDepartment(Long departmentId, StudentStatus status) {
        logger.debug("Inside StudentServiceImpl method countForDepartment for department {}", departmentId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            List<Long> programIds = programs.idsForDepartment(departmentId);

            if (programIds.isEmpty()) {
                // No programmes means no students, and an empty IN list is not a question worth
                // asking the database.
                return 0L;
            }

            Specification<Student> specification = StudentSpecification.belongsTo(caller.getInstituteId())
                    .and(StudentSpecification.inPrograms(programIds));

            if (status != null) {
                specification = specification.and(StudentSpecification.hasStatus(status));
            }
            return repository.count(specification);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to count the students of department {}", departmentId, unexpected);
            throw new CampusDataAccessException(COUNT_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // The work the public methods delegate to
    // ---------------------------------------------------------------------

    private StudentSearchRequest orDefaults(StudentSearchRequest request) {
        return request != null ? request : new StudentSearchRequest();
    }

    private Specification<Student> specificationFor(StudentSearchRequest filters, CallerContext caller) {
        return StudentSpecification.from(filters, caller.getInstituteId(), programFilter(filters));
    }

    /**
     * Which programmes the filters restrict the list to.
     *
     * <p>Null when neither a programme nor a department was named, which means no restriction. A
     * department with no programmes gives an empty list, which means no students - not every
     * student.
     */
    private List<Long> programFilter(StudentSearchRequest filters) {
        if (filters.getProgramPublicId() != null && !filters.getProgramPublicId().isBlank()) {
            return programIdFor(filters.getProgramPublicId());
        }
        if (filters.getDepartmentPublicId() != null && !filters.getDepartmentPublicId().isBlank()) {
            return programs.idsForDepartment(departments.requireIdByPublicId(filters.getDepartmentPublicId()));
        }
        return null;
    }

    /** The one programme a filter named, as a list, so both paths return the same shape. */
    private List<Long> programIdFor(String programPublicId) {
        return List.of(programs.requireIdByPublicId(programPublicId));
    }

    private PagedResponse<StudentResponse> toPagedResponse(Page<Student> page) {
        return new PagedResponse<>(
                decorated(page.getContent()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements());
    }

    /**
     * A page of students with everything the rows do not store: the programme, the batch and
     * the person's name.
     *
     * <p>One lookup each for the whole page. A name per row would be a call per row, and a
     * list of forty students would spend forty round trips on campus-core.
     */
    private List<StudentResponse> decorated(List<Student> rows) {
        Map<Long, ProgramRef> programRefs = programsOf(rows);

        Map<Long, BatchRef> batchRefs = batches.refsByIdForCaller(rows.stream()
                .map(Student::getBatchId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        Map<Long, String> names = userNames.namesByIdFor(rows.stream()
                .map(Student::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        List<StudentResponse> responses = mapper.toResponses(rows, programRefs);

        for (int index = 0; index < rows.size(); index++) {
            Student row = rows.get(index);
            StudentResponse response = responses.get(index);

            BatchRef batch = row.getBatchId() == null ? null : batchRefs.get(row.getBatchId());
            if (batch != null) {
                response.setBatchPublicId(batch.publicId());
                response.setBatchName(batch.name());
            }
            if (row.getUserId() != null) {
                response.setFullName(names.get(row.getUserId()));
            }
        }
        return responses;
    }

    /** One student, decorated the same way. */
    private StudentResponse decorated(Student student) {
        return decorated(List.of(student)).get(0);
    }

    private ProgramRef programOf(Student student) {
        return programs.refsByIdForCaller(Set.of(student.getProgramId())).get(student.getProgramId());
    }

    /** The programmes named on a page of students, in one lookup for the page. */
    private Map<Long, ProgramRef> programsOf(List<Student> students) {
        Set<Long> ids = students.stream().map(Student::getProgramId).collect(Collectors.toSet());
        return programs.refsByIdForCaller(ids);
    }
}
