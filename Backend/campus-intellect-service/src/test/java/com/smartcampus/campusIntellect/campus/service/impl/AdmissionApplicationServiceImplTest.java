package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionApplicationResponse;
import com.smartcampus.campusIntellect.campus.dto.ApplicationDecisionRequest;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.AdmissionMapper;
import com.smartcampus.campusIntellect.campus.model.AdmissionApplication;
import com.smartcampus.campusIntellect.campus.model.ApplicationDecision;
import com.smartcampus.campusIntellect.campus.model.ApplicationStage;
import com.smartcampus.campusIntellect.campus.model.ApplicationStatus;
import com.smartcampus.campusIntellect.campus.repository.AdmissionApplicationRepository;
import com.smartcampus.campusIntellect.campus.service.AdmissionCycleService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.ProgramService;
import com.smartcampus.campusIntellect.campus.service.StudentIdentityGuard;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AdmissionApplicationServiceImpl}.
 *
 * <p>These are the order of the process, written down. An application cannot be decided before
 * it is submitted, offered a place before it is selected, or enrolled before the offer is
 * accepted - and each of those refusals is what keeps the student records honest, because the
 * only way to a student record is through all of them.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdmissionApplicationServiceImplTest {

    private static final Long INSTITUTE_ID = 21L;
    private static final Long USER_ID = 108L;
    private static final CallerContext CALLER = new CallerContext(USER_ID, INSTITUTE_ID);

    private static final String APPLICATION = "appl00000000000000000001";

    @Mock
    private AdmissionApplicationRepository repository;

    @Mock
    private AdmissionCycleService cycles;

    @Mock
    private ProgramService programs;

    @Mock
    private InstitutionService institutions;

    @Mock
    private CoreUserIntegrationService coreUsers;

    @Mock
    private CoreUserDirectoryService userNames;

    @Mock
    private StudentIdentityGuard identities;

    @Mock
    private StudentService students;

    private AdmissionApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdmissionApplicationServiceImpl(repository, new AdmissionMapper(), cycles,
                programs, institutions, coreUsers, userNames, identities, students);

        when(coreUsers.resolveCaller()).thenReturn(CALLER);
        when(repository.save(any(AdmissionApplication.class))).thenAnswer(call -> call.getArgument(0));
        when(programs.refsByIdForCaller(anyCollection())).thenReturn(Map.of());
        when(cycles.refsByIdForCaller(anyCollection())).thenReturn(Map.of());
        when(userNames.namesByIdFor(anyCollection())).thenReturn(Map.of());
    }

    /** An application as it is the moment somebody has filled the form in. */
    private AdmissionApplication filledIn() {
        AdmissionApplication application = new AdmissionApplication();
        application.setId(5L);
        application.setPublicId(APPLICATION);
        application.setInstitutionId(1L);
        application.setCycleId(3L);
        application.setProgramId(11L);
        application.setApplicationNumber("ADM26-0001");
        application.setApplicantFirstName("Priya");
        application.setApplicantLastName("Deshmukh");
        application.setApplicantEmail("priya@example.com");
        application.setStage(ApplicationStage.FORM_STARTED);
        application.setStatus(ApplicationStatus.IN_PROGRESS);

        when(repository.findByPublicIdAndCustomerId(APPLICATION, INSTITUTE_ID))
                .thenReturn(Optional.of(application));
        return application;
    }

    private ApplicationDecisionRequest decision(ApplicationDecision what, String remarks) {
        ApplicationDecisionRequest request = new ApplicationDecisionRequest();
        request.setDecision(what);
        request.setRemarks(remarks);
        return request;
    }

    // ---- Submission ---------------------------------------------------------

    @Test
    @DisplayName("submits a filled-in application for verification")
    void submitsAnApplication() {
        AdmissionApplication application = filledIn();

        AdmissionApplicationResponse response = service.submit(APPLICATION);

        assertThat(application.getStage()).isEqualTo(ApplicationStage.UNDER_VERIFICATION);
        assertThat(application.getSubmittedAt()).isNotNull();
        assertThat(response.getAllowedActions()).contains("DECIDE");
    }

    @Test
    @DisplayName("refuses to submit without a programme")
    void refusesToSubmitWithoutAProgramme() {
        AdmissionApplication application = filledIn();
        application.setProgramId(null);

        assertThatThrownBy(() -> service.submit(APPLICATION))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("which programme");
    }

    @Test
    @DisplayName("refuses to submit with no way to reach the applicant")
    void refusesToSubmitWithoutContact() {
        AdmissionApplication application = filledIn();
        application.setApplicantEmail(null);
        application.setApplicantPhone(null);

        assertThatThrownBy(() -> service.submit(APPLICATION))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("email address or a phone number");
    }

    // ---- The decision -------------------------------------------------------

    @Test
    @DisplayName("refuses a decision on something nobody has submitted")
    void refusesToDecideBeforeSubmission() {
        filledIn();

        assertThatThrownBy(() -> service.decide(APPLICATION, decision(ApplicationDecision.SELECTED, null)))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("not been submitted");
    }

    @Test
    @DisplayName("records a selection with who decided it and when")
    void recordsASelection() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.UNDER_VERIFICATION);
        application.setSubmittedAt(LocalDateTime.now().minusDays(2));

        service.decide(APPLICATION, decision(ApplicationDecision.SELECTED, null));

        assertThat(application.getDecision()).isEqualTo(ApplicationDecision.SELECTED);
        assertThat(application.getStage()).isEqualTo(ApplicationStage.MERIT_LIST);
        assertThat(application.getDecidedBy()).isEqualTo(USER_ID);
        assertThat(application.getDecidedAt()).isNotNull();
    }

    @Test
    @DisplayName("insists on a reason for a rejection")
    void aRejectionNeedsAReason() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.UNDER_VERIFICATION);
        application.setSubmittedAt(LocalDateTime.now().minusDays(2));

        assertThatThrownBy(() -> service.decide(APPLICATION, decision(ApplicationDecision.REJECTED, " ")))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("why");
    }

    @Test
    @DisplayName("a rejection closes the application rather than deleting it")
    void aRejectionClosesTheApplication() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.UNDER_VERIFICATION);
        application.setSubmittedAt(LocalDateTime.now().minusDays(2));

        service.decide(APPLICATION, decision(ApplicationDecision.REJECTED, "Below the cut-off."));

        assertThat(application.getStage()).isEqualTo(ApplicationStage.CLOSED);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
    }

    // ---- The offer and the enrolment ---------------------------------------

    @Test
    @DisplayName("refuses an offer to somebody who has not been selected")
    void refusesAnOfferWithoutASelection() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.MERIT_LIST);
        application.setDecision(ApplicationDecision.WAITLISTED);

        assertThatThrownBy(() -> service.markOfferIssued(APPLICATION))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("selected application");
    }

    @Test
    @DisplayName("refuses to enrol an applicant who has not accepted a place")
    void refusesToEnrolWithoutAnAcceptance() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.OFFER_ISSUED);

        assertThatThrownBy(() -> service.markEnrolled(APPLICATION, 77L))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("not accepted an offer");
    }

    @Test
    @DisplayName("records the student an accepted application became")
    void recordsTheStudent() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.OFFER_ACCEPTED);

        service.markEnrolled(APPLICATION, 77L);

        assertThat(application.getStage()).isEqualTo(ApplicationStage.ENROLLED);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.COMPLETED);
        assertThat(application.getEnrolledStudentId()).isEqualTo(77L);
    }

    @Test
    @DisplayName("refuses to enrol the same application twice")
    void refusesASecondEnrolment() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.OFFER_ACCEPTED);
        application.setEnrolledStudentId(77L);

        assertThatThrownBy(() -> service.markEnrolled(APPLICATION, 78L))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("already been enrolled");
    }

    @Test
    @DisplayName("an enrolled application cannot be withdrawn")
    void cannotWithdrawAnEnrolledApplication() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.ENROLLED);

        assertThatThrownBy(() -> service.withdraw(APPLICATION))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("student record");
    }

    // ---- What the screen is told it may do ----------------------------------

    @Test
    @DisplayName("offers only the actions the stage allows")
    void saysWhatMayBeDoneNext() {
        AdmissionApplication application = filledIn();
        application.setStage(ApplicationStage.OFFER_ACCEPTED);

        AdmissionApplicationResponse response = service.findByPublicId(APPLICATION);

        assertThat(response.getAllowedActions()).containsExactlyInAnyOrder("ENROL", "WITHDRAW");
    }
}
