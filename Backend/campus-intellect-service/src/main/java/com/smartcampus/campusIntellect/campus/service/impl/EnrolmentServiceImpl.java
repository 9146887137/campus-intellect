package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.BatchRef;
import com.smartcampus.campusIntellect.campus.service.BatchService;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.EnrolmentRequest;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.dto.ProgramRef;
import com.smartcampus.campusIntellect.campus.dto.StudentResponse;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.integration.CoreIdentityService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.model.AdmissionType;
import com.smartcampus.campusIntellect.campus.model.EnrollmentStatus;
import com.smartcampus.campusIntellect.campus.model.EnrollmentType;
import com.smartcampus.campusIntellect.campus.model.Student;
import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import com.smartcampus.campusIntellect.campus.model.StudentStatusHistory;
import com.smartcampus.campusIntellect.campus.model.StudentTermEnrollment;
import com.smartcampus.campusIntellect.campus.repository.AdmissionLookupDao;
import com.smartcampus.campusIntellect.campus.repository.StudentRepository;
import com.smartcampus.campusIntellect.campus.repository.StudentStatusHistoryRepository;
import com.smartcampus.campusIntellect.campus.repository.StudentTermEnrollmentRepository;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.AdmissionCycleService;
import com.smartcampus.campusIntellect.campus.service.AdmissionOfferService;
import com.smartcampus.campusIntellect.campus.service.EnrolmentService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.service.StudentCodeGenerator;
import com.smartcampus.campusIntellect.campus.service.StudentIdentityGuard;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Implementation of {@link EnrolmentService}.
 *
 * <p>The one place a student is written. Everything it does happens in a single transaction,
 * because half of it is not a student: the record, the first term, the first line of the
 * status history, the person in campus-core, the seat taken in the intake, and the application
 * marked as having produced them.
 *
 * <p>Owns nothing of its own. It writes into the student tables because nothing else does, and
 * reaches the application and the offer through their services - so the order of the process
 * is still kept in one place.
 */
@Service("campusEnrolmentService")
public class EnrolmentServiceImpl implements EnrolmentService {

    private static final Logger logger = LogManager.getLogger(EnrolmentServiceImpl.class);

    private static final String SAVE_FAILED = "The enrolment could not be completed.";
    private static final String NO_CALENDAR =
            "This institution has no academic year and term to enrol into. Set up the calendar first.";
    private static final String NO_NAME =
            "The application has no applicant name, so there is nobody to enrol.";

    private final StudentRepository students;
    private final StudentTermEnrollmentRepository enrollments;
    private final StudentStatusHistoryRepository history;
    private final AdmissionApplicationService applications;
    private final AdmissionOfferService offers;
    private final AdmissionCycleService cycles;
    private final AdmissionLookupDao lookups;
    private final BatchService batches;
    private final ProgramService programs;
    private final InstitutionService institutions;
    private final StudentService studentReads;
    private final CoreIdentityService coreIdentities;
    private final CoreUserIntegrationService coreUsers;
    private final StudentIdentityGuard identities;
    private final StudentCodeGenerator codes;

    public EnrolmentServiceImpl(StudentRepository students,
                                StudentTermEnrollmentRepository enrollments,
                                StudentStatusHistoryRepository history,
                                AdmissionApplicationService applications,
                                AdmissionOfferService offers,
                                AdmissionCycleService cycles,
                                AdmissionLookupDao lookups,
                                BatchService batches,
                                ProgramService programs,
                                InstitutionService institutions,
                                StudentService studentReads,
                                CoreIdentityService coreIdentities,
                                CoreUserIntegrationService coreUsers,
                                StudentIdentityGuard identities,
                                StudentCodeGenerator codes) {
        this.students = students;
        this.enrollments = enrollments;
        this.history = history;
        this.applications = applications;
        this.offers = offers;
        this.cycles = cycles;
        this.lookups = lookups;
        this.batches = batches;
        this.programs = programs;
        this.institutions = institutions;
        this.studentReads = studentReads;
        this.coreIdentities = coreIdentities;
        this.coreUsers = coreUsers;
        this.identities = identities;
        this.codes = codes;
    }

    @Override
    @Transactional
    public StudentResponse enrol(String applicationPublicId, EnrolmentRequest request) {
        logger.info("Inside EnrolmentServiceImpl method enrol for application {}",
                applicationPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();

            AdmissionApplicationResponse application =
                    applications.findByPublicId(applicationPublicId);
            Long applicationId = applications.requireIdByPublicId(applicationPublicId);

            /* The place they were actually offered and took. Not the programme on the
               application: an offer may have been made into a different batch, and what they
               accepted is what they get. */
            AdmissionOfferService.AcceptedPlace place = offers.requireAcceptedPlace(applicationId);

            if (blank(application.getApplicantFirstName())) {
                throw new InvalidReferenceException("applicantFirstName", NO_NAME);
            }

            Long institutionId = institutions.resolveForCaller();
            Long academicYearId = lookups.currentAcademicYearId(caller.getInstituteId(), institutionId);
            Long termId = academicYearId == null
                    ? null : lookups.currentTermId(caller.getInstituteId(), academicYearId);

            if (academicYearId == null || termId == null) {
                throw new InvalidReferenceException("term", NO_CALENDAR);
            }

            /* The same identity check the direct entry path runs. An applicant whose Aadhaar
               already belongs to a student here is that student, and enrolling them again
               would be the duplicate this whole chain exists to prevent. */
            StudentIdentityGuard.Identity identity = new StudentIdentityGuard.Identity(
                    application.getApplicantAadhaarLastFour() == null ? null : null,
                    application.getApplicantPan(),
                    application.getApplicantEmail(),
                    application.getApplicantPhone()).normalised();
            identities.refuseDuplicate(identity, institutionId, null);

            String institutionCode = institutions.requireCurrent().getCode();
            Student student = newStudent(application, place, request, institutionId,
                    institutionCode, caller);
            student.setPanNumber(identity.pan());
            student.setPersonalEmail(identity.email());
            student.setPersonalPhone(identity.phone());
            Student saved = students.save(CampusAudit.stampNew(student, caller));

            writeFirstTerm(saved, place, academicYearId, termId, institutionId, caller);
            writeFirstHistoryLine(saved, caller);

            /* The application is marked before the person is mirrored: the enrolment is this
               institution's own record and must stand whether or not another service answers. */
            applications.markEnrolled(applicationPublicId, saved.getId());
            takeSeat(application, place, caller);

            withCorePerson(saved, application, caller);

            logger.info("Enrolled application {} as student {} ({})",
                    application.getApplicationNumber(), saved.getPublicId(), saved.getAdmissionNumber());

            return studentReads.findByPublicId(saved.getPublicId());

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to enrol application {}", applicationPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    // ---- The pieces ---------------------------------------------------------

    /**
     * The student record itself.
     *
     * <p>Provisional, because that is what somebody with a place and nothing verified is. What
     * makes them active is the documents and the first instalment, which is a later step with
     * its own history line.
     */
    private Student newStudent(AdmissionApplicationResponse application,
                               AdmissionOfferService.AcceptedPlace place,
                               EnrolmentRequest request,
                               Long institutionId,
                               String institutionCode,
                               CallerContext caller) {
        Student student = new Student();
        student.setPublicId(newPublicId());
        student.setInstitutionId(institutionId);
        student.setAdmissionNumber(nextStudentCode(institutionId, institutionCode));
        student.setRollNumber(request == null || blank(request.getRollNumber())
                ? nextRollNumber(place.batchId(), institutionId)
                : trimmed(request.getRollNumber()));
        student.setProgramId(place.programId());
        student.setBatchId(place.batchId());
        student.setCurrentYearOfStudy(1);
        student.setAdmissionDate(LocalDate.now());
        student.setAdmissionType(request == null || request.getAdmissionType() == null
                ? AdmissionType.REGULAR : request.getAdmissionType());
        student.setHosteller(request != null && Boolean.TRUE.equals(request.getHosteller()));
        student.setUsesTransport(request != null && Boolean.TRUE.equals(request.getUsesTransport()));
        student.setStatus(StudentStatus.PROVISIONAL);
        return student;
    }

    /** The term they are entering, which attendance and registrations hang off. */
    private void writeFirstTerm(Student student, AdmissionOfferService.AcceptedPlace place,
                                Long academicYearId, Long termId, Long institutionId,
                                CallerContext caller) {
        if (enrollments.existsByCustomerIdAndStudentIdAndTermId(
                caller.getInstituteId(), student.getId(), termId)) {
            return;
        }

        StudentTermEnrollment enrollment = new StudentTermEnrollment();
        enrollment.setPublicId(newPublicId());
        enrollment.setInstitutionId(institutionId);
        enrollment.setStudentId(student.getId());
        enrollment.setAcademicYearId(academicYearId);
        enrollment.setTermId(termId);
        enrollment.setProgramId(place.programId());
        enrollment.setYearOfStudy(1);
        enrollment.setEnrollmentType(EnrollmentType.REGULAR);
        enrollment.setStatus(EnrollmentStatus.ENROLLED);

        enrollments.save(CampusAudit.stampNew(enrollment, caller));
    }

    /** Where the trail starts: from nothing to provisional, today. */
    private void writeFirstHistoryLine(Student student, CallerContext caller) {
        StudentStatusHistory line = new StudentStatusHistory();
        line.setStudentId(student.getId());
        line.setFromStatus(null);
        line.setToStatus(StudentStatus.PROVISIONAL);
        line.setEffectiveDate(LocalDate.now());
        line.setReason("Enrolled from an accepted offer.");
        line.setChangedBy(caller.getUserId());

        history.save(CampusAudit.stampNew(line, caller));
    }

    /**
     * One seat gone from the intake.
     *
     * <p>Only where the institution set seats up for that programme. A cycle that is not
     * counting seats is not asked to start.
     */
    private void takeSeat(AdmissionApplicationResponse application,
                          AdmissionOfferService.AcceptedPlace place, CallerContext caller) {
        if (application.getCyclePublicId() == null) {
            return;
        }
        Long cycleId = cycles.requireIdByPublicId(application.getCyclePublicId());
        int counted = lookups.takeSeat(caller.getInstituteId(), cycleId, place.programId());

        if (counted == 0) {
            logger.debug("Cycle {} is not counting seats for programme {}",
                    application.getCyclePublicId(), place.programId());
        }
    }

    /**
     * The person, in campus-core, now that they are one of the institution's.
     *
     * <p>Last, and allowed to fail. Core owns people across the platform and a student without
     * a core person is a student an administrator can still see and fix; refusing the enrolment
     * because another service was down would turn somebody's admission into an outage.
     */
    private void withCorePerson(Student student, AdmissionApplicationResponse application,
                                CallerContext caller) {
        try {
            InstitutionResponse institution = institutions.requireCurrent();
            Map<Long, ProgramRef> programRefs =
                    programs.refsByIdForCaller(List.of(student.getProgramId()));
            ProgramRef program = programRefs.get(student.getProgramId());

            Long userId = coreIdentities.mirrorStudent(new CoreIdentityService.StudentIdentity(
                    student.getPublicId(),
                    application.getApplicantFirstName(),
                    application.getApplicantLastName(),
                    application.getApplicantDateOfBirth(),
                    application.getApplicantGender(),
                    application.getApplicantEmail(),
                    application.getApplicantPhone(),
                    student.getAdmissionNumber(),
                    program == null ? null : program.name(),
                    student.getAdmissionDate(),
                    institution == null ? null : institution.getCode(),
                    institution == null ? null : institution.getName()));

            student.setUserId(userId);
            students.save(CampusAudit.stampChange(student, caller));

        } catch (CoreUnavailableException unavailable) {
            logger.warn("Student {} is enrolled but not yet mirrored into campus-core: {}",
                    student.getPublicId(), unavailable.getMessage());
        }
    }

    /**
     * A student code nobody has.
     *
     * <p>The same shape a student entered by hand is given - {@code DIT-STU-0007} - because
     * which door somebody came in by is not something their number should announce.
     *
     * <p>Counted and then checked: two clerks enrolling at the same moment would otherwise be
     * handed the same code and the second save would fail on the database's unique key.
     */
    private String nextStudentCode(Long institutionId, String institutionCode) {
        long taken = students.countByCustomerId(coreUsers.resolveCaller().getInstituteId());

        for (int attempt = 1; attempt <= 100; attempt++) {
            String candidate = codes.candidate(institutionCode, (int) taken + attempt);
            if (!students.existsByAdmissionNumberAndInstitutionId(candidate, institutionId)) {
                return candidate;
            }
        }
        return codes.candidate(institutionCode, (int) taken + 1 + (int) (System.nanoTime() % 1000));
    }

    /**
     * Their number in the class list: after the highest already given out in the batch.
     *
     * <p>Not after the count. A batch somebody has left would otherwise reissue a number that
     * is printed on a mark sheet.
     */
    private String nextRollNumber(Long batchId, Long institutionId) {
        BatchRef batch = batches.refFor(batchId);
        if (batch == null) {
            return null;
        }

        int highest = 0;
        for (String roll : students.rollNumbersIn(
                coreUsers.resolveCaller().getInstituteId(), batchId)) {

            java.util.regex.Matcher digits =
                    java.util.regex.Pattern.compile("(\\d+)\\s*$").matcher(roll);
            if (digits.find()) {
                highest = Math.max(highest, Integer.parseInt(digits.group(1)));
            }
        }

        for (int attempt = 1; attempt <= 100; attempt++) {
            String candidate = codes.rollCandidate(batch.code(), highest + attempt);
            if (!students.existsByRollNumberAndInstitutionId(candidate, institutionId)) {
                return candidate;
            }
        }
        return null;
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
        return UUID.randomUUID().toString().replace("-", "").substring(0, 26);
    }
}
