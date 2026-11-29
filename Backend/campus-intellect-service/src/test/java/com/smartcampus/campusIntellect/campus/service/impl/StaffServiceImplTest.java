package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffRelieveRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffRequest;
import com.smartcampus.campusIntellect.campus.dto.AccountInvitationResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidFilterException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreIdentityService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.StaffMapper;
import com.smartcampus.campusIntellect.campus.model.EmploymentType;
import com.smartcampus.campusIntellect.campus.model.Staff;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import com.smartcampus.campusIntellect.campus.repository.StaffDao;
import com.smartcampus.campusIntellect.campus.repository.StaffProfileDao;
import com.smartcampus.campusIntellect.campus.repository.StaffQualificationRepository;
import com.smartcampus.campusIntellect.campus.repository.StaffRepository;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.PersonAddressService;
import com.smartcampus.campusIntellect.campus.service.StaffCodeGenerator;
import com.smartcampus.campusIntellect.campus.service.WorkloadBands;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link StaffServiceImpl}.
 *
 * <p>The repository and both campus-core integrations are mocked, so these exercise the
 * service's own decisions - scoping to the institute, stamping the audit columns, refusing a
 * duplicate code, refusing dates that contradict each other, keeping an appointment when core
 * is unreachable - and nothing else.
 */
@ExtendWith(MockitoExtension.class)
class StaffServiceImplTest {

    private static final Long INSTITUTE_ID = 21L;
    private static final Long USER_ID = 108L;
    private static final Long CORE_PERSON_ID = 5100L;
    private static final String PUBLIC_ID = "abc123def456ghi789jkl01234";
    private static final String DEPARTMENT_PUBLIC_ID = "dep123def456ghi789jkl01234";
    private static final Long DEPARTMENT_ID = 7L;
    private static final Long INSTITUTION_ID = 1L;

    @Mock
    private StaffRepository repository;

    @Mock
    private StaffDao dao;

    @Mock
    private StaffProfileDao profiles;

    @Mock
    private StaffQualificationRepository qualifications;

    @Mock
    private PersonAddressService addresses;

    @Mock
    private CoreUserIntegrationService coreUsers;

    @Mock
    private CoreUserDirectoryService userNames;

    @Mock
    private CoreIdentityService identities;

    @Mock
    private DepartmentService departments;

    @Mock
    private InstitutionService institutions;

    private StaffServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StaffServiceImpl(repository, dao, profiles, qualifications, addresses,
                new StaffMapper(), coreUsers,
                userNames, identities, departments, institutions,
                new StaffCodeGenerator(3, 4), new WorkloadBands(100, 60));
        when(coreUsers.resolveCaller()).thenReturn(new CallerContext(USER_ID, INSTITUTE_ID));
    }

    // ---- Fixtures -----------------------------------------------------------

    private Staff existing() {
        Staff staff = new Staff();
        staff.setId(31L);
        staff.setPublicId(PUBLIC_ID);
        staff.setCustomerId(INSTITUTE_ID);
        staff.setInstitutionId(INSTITUTION_ID);
        staff.setEmployeeCode("DIT-FAC-0001");
        staff.setStaffCategory(StaffCategory.TEACHING);
        staff.setDesignation("Assistant Professor");
        staff.setEmploymentType(EmploymentType.PERMANENT);
        staff.setJoiningDate(LocalDate.of(2020, 6, 1));
        staff.setStatus(StaffStatus.ACTIVE);
        return staff;
    }

    private StaffRequest request(String employeeCode) {
        StaffRequest request = new StaffRequest();
        request.setFirstName("Ravi");
        request.setLastName("Menon");
        request.setEmployeeCode(employeeCode);
        request.setStaffCategory(StaffCategory.TEACHING);
        request.setDesignation("Assistant Professor");
        request.setEmploymentType(EmploymentType.PERMANENT);
        request.setJoiningDate(LocalDate.of(2024, 7, 1));
        return request;
    }

    /** The institution the caller's institute runs, stubbed only where a write needs it. */
    private void institutionIsOurs() {
        InstitutionResponse institution = new InstitutionResponse();
        institution.setId(INSTITUTION_ID);
        institution.setCode("DIT-PUNE");
        institution.setName("Demo Institute of Technology");
        when(institutions.requireCurrent()).thenReturn(institution);
    }

    private void appointmentSaves() {
        when(repository.existsByEmployeeCodeAndCustomerId(anyString(), anyLong())).thenReturn(false);
        when(repository.save(any(Staff.class))).thenAnswer(call -> call.getArgument(0));
        when(institutions.resolveForCaller()).thenReturn(INSTITUTION_ID);
        institutionIsOurs();
    }

    // ---- Appointing ---------------------------------------------------------

    @Test
    @DisplayName("an appointment is stamped with the caller's institute and signed by the caller")
    void createStampsTheCallersInstitute() {
        appointmentSaves();
        when(identities.mirrorStaff(any())).thenReturn(CORE_PERSON_ID);

        service.create(request("DIT-FAC-0002"));

        ArgumentCaptor<Staff> saved = ArgumentCaptor.forClass(Staff.class);
        verify(repository, org.mockito.Mockito.atLeastOnce()).save(saved.capture());

        Staff written = saved.getValue();
        assertThat(written.getCustomerId()).isEqualTo(INSTITUTE_ID);
        assertThat(written.getCreator()).isEqualTo(USER_ID);
        assertThat(written.getLastModifier()).isEqualTo(USER_ID);
        assertThat(written.getInstitutionId()).isEqualTo(INSTITUTION_ID);
        assertThat(written.getPublicId()).isNotBlank();
    }

    @Test
    @DisplayName("the person is mirrored into campus-core and the id it returns is kept")
    void createLinksTheCoreIdentity() {
        appointmentSaves();
        when(identities.mirrorStaff(any())).thenReturn(CORE_PERSON_ID);

        StaffResponse response = service.create(request("DIT-FAC-0002"));

        assertThat(response.getUserId()).isEqualTo(CORE_PERSON_ID);
        assertThat(response.isIdentityLinked()).isTrue();
        assertThat(response.getFullName()).isEqualTo("Ravi Menon");
    }

    @Test
    @DisplayName("campus-core being unreachable leaves the appointment standing, unlinked")
    void createSurvivesCoreBeingDown() {
        appointmentSaves();
        when(identities.mirrorStaff(any()))
                .thenThrow(new CoreUnavailableException("core is down", null));

        StaffResponse response = service.create(request("DIT-FAC-0002"));

        assertThat(response.getPublicId()).isNotBlank();
        assertThat(response.getUserId()).isNull();
        assertThat(response.isIdentityLinked()).isFalse();
    }

    @Test
    @DisplayName("a code this institute already uses is refused before anything is written")
    void createRejectsADuplicateCode() {
        when(repository.existsByEmployeeCodeAndCustomerId("DIT-FAC-0001", INSTITUTE_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("DIT-FAC-0001")))
                .isInstanceOf(DuplicateResourceException.class);

        verify(repository, never()).save(any(Staff.class));
    }

    @Test
    @DisplayName("a department this institute does not have is refused, with the field named")
    void createRejectsAnotherInstitutesDepartment() {
        when(repository.existsByEmployeeCodeAndCustomerId(anyString(), anyLong())).thenReturn(false);
        when(departments.requireIdByPublicId(DEPARTMENT_PUBLIC_ID)).thenReturn(null);

        StaffRequest request = request("DIT-FAC-0002");
        request.setDepartmentPublicId(DEPARTMENT_PUBLIC_ID);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining(DEPARTMENT_PUBLIC_ID);

        verify(repository, never()).save(any(Staff.class));
    }

    @Test
    @DisplayName("a confirmation date before the joining date is refused")
    void createRejectsContradictoryDates() {
        when(repository.existsByEmployeeCodeAndCustomerId(anyString(), anyLong())).thenReturn(false);

        StaffRequest request = request("DIT-FAC-0002");
        request.setConfirmationDate(request.getJoiningDate().minusDays(1));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(InvalidReferenceException.class);
    }

    @Test
    @DisplayName("ending an employment through the edit form is refused, with the reason")
    void createRejectsALeavingStatus() {
        when(repository.existsByEmployeeCodeAndCustomerId(anyString(), anyLong())).thenReturn(false);

        StaffRequest request = request("DIT-FAC-0002");
        request.setStatus(StaffStatus.RESIGNED);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("relieve");
    }

    // ---- Editing ------------------------------------------------------------

    @Test
    @DisplayName("an edit keeps the original creator and moves only the last modifier")
    void updateKeepsTheOriginalCreator() {
        Staff staff = existing();
        staff.setCreator(99L);
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID)).thenReturn(Optional.of(staff));
        when(repository.existsByEmployeeCodeAndCustomerIdAndIdNot("DIT-FAC-0001", INSTITUTE_ID, 31L))
                .thenReturn(false);
        when(repository.save(any(Staff.class))).thenAnswer(call -> call.getArgument(0));
        when(identities.mirrorStaff(any())).thenReturn(CORE_PERSON_ID);
        institutionIsOurs();

        StaffRequest request = request("DIT-FAC-0001");
        request.setDesignation("Associate Professor");
        service.update(PUBLIC_ID, request);

        assertThat(staff.getCreator()).isEqualTo(99L);
        assertThat(staff.getLastModifier()).isEqualTo(USER_ID);
        assertThat(staff.getDesignation()).isEqualTo("Associate Professor");
    }

    @Test
    @DisplayName("editing somebody of another institute is a not-found, not someone else's row")
    void updateIsScopedToTheInstitute() {
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(PUBLIC_ID, request("DIT-FAC-0001")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---- Leaving ------------------------------------------------------------

    @Test
    @DisplayName("relieving records the status and the date, and never deletes the row")
    void relieveRecordsTheLeaving() {
        Staff staff = existing();
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID)).thenReturn(Optional.of(staff));
        when(repository.save(any(Staff.class))).thenAnswer(call -> call.getArgument(0));

        StaffRelieveRequest request = new StaffRelieveRequest();
        request.setStatus(StaffStatus.RESIGNED);
        request.setRelievingDate(LocalDate.of(2026, 3, 31));

        service.relieve(PUBLIC_ID, request);

        assertThat(staff.getStatus()).isEqualTo(StaffStatus.RESIGNED);
        assertThat(staff.getRelievingDate()).isEqualTo(LocalDate.of(2026, 3, 31));
        assertThat(staff.getLastModifier()).isEqualTo(USER_ID);
        verify(repository, never()).delete(any(Staff.class));
        verify(repository, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("a status that does not mean leaving is refused")
    void relieveRejectsAStatusThatIsNotLeaving() {
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(existing()));

        StaffRelieveRequest request = new StaffRelieveRequest();
        request.setStatus(StaffStatus.ON_LEAVE);
        request.setRelievingDate(LocalDate.of(2026, 3, 31));

        assertThatThrownBy(() -> service.relieve(PUBLIC_ID, request))
                .isInstanceOf(InvalidReferenceException.class);
    }

    @Test
    @DisplayName("a relieving date before the joining date is refused")
    void relieveRejectsADateBeforeJoining() {
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(existing()));

        StaffRelieveRequest request = new StaffRelieveRequest();
        request.setStatus(StaffStatus.RETIRED);
        request.setRelievingDate(LocalDate.of(2019, 1, 1));

        assertThatThrownBy(() -> service.relieve(PUBLIC_ID, request))
                .isInstanceOf(InvalidReferenceException.class);
    }

    // ---- Linking afterwards -------------------------------------------------

    @Test
    @DisplayName("linking an appointment that was left unlinked stores the id core returns")
    void linkIdentityCompletesAnAppointment() {
        Staff staff = existing();
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID)).thenReturn(Optional.of(staff));
        when(repository.save(any(Staff.class))).thenAnswer(call -> call.getArgument(0));
        when(identities.mirrorStaff(any())).thenReturn(CORE_PERSON_ID);
        institutionIsOurs();

        StaffResponse response = service.linkIdentity(PUBLIC_ID);

        assertThat(staff.getUserId()).isEqualTo(CORE_PERSON_ID);
        assertThat(response.isIdentityLinked()).isTrue();
    }

    // ---- Searching ----------------------------------------------------------

    @Test
    @DisplayName("a filter naming a field the list does not offer is refused")
    void searchRejectsAnUnknownFilterField() {
        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter("salary==100000");

        assertThatThrownBy(() -> service.search(request, null))
                .isInstanceOf(InvalidFilterException.class);

        verify(repository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("a filter cannot reach the institute column, whatever it asks for")
    void searchRejectsAFilterOnTheTenant() {
        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter("customerId==99");

        assertThatThrownBy(() -> service.search(request, null))
                .isInstanceOf(InvalidFilterException.class);
    }

    @Test
    @DisplayName("a filter cannot reach the numeric department id either")
    void searchRejectsAFilterOnTheDepartmentId() {
        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter("departmentId==7");

        assertThatThrownBy(() -> service.search(request, null))
                .isInstanceOf(InvalidFilterException.class);
    }

    @Test
    @DisplayName("a well-formed filter reaches the database, scoped to the department asked for")
    void searchAcceptsAFilterAndTheDepartment() {
        when(departments.requireIdByPublicId(DEPARTMENT_PUBLIC_ID)).thenReturn(DEPARTMENT_ID);

        Page<Staff> page = new PageImpl<>(List.of(existing()), PageRequest.of(0, 25), 1);
        when(repository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter("status==ACTIVE;staffCategory==TEACHING");

        PagedResponse<StaffResponse> result = service.search(request, DEPARTMENT_PUBLIC_ID);

        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(departments).requireIdByPublicId(DEPARTMENT_PUBLIC_ID);
        verify(repository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("counting asks the database for a number, not for a page of rows")
    void countDoesNotFetchRows() {
        when(repository.count(any(Specification.class))).thenReturn(12L);

        assertThat(service.count(null, null)).isEqualTo(12L);
        verify(repository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("reading somebody of another institute is a not-found")
    void findByPublicIdIsScopedToTheInstitute() {
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByPublicId(PUBLIC_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---- Proposing a code ---------------------------------------------------

    @Test
    @DisplayName("the first free employee code is proposed")
    void suggestsTheFirstFreeCode() {
        institutionIsOurs();
        when(repository.existsByEmployeeCodeAndCustomerId(anyString(), anyLong())).thenReturn(false);

        CodeSuggestionResponse suggestion = service.suggestEmployeeCode(StaffCategory.TEACHING);

        assertThat(suggestion.getCode()).isEqualTo("DIT-FAC-0001");
        assertThat(suggestion.getAttemptsTried()).isZero();
    }

    @Test
    @DisplayName("a code already in use is skipped, and the next one offered")
    void suggestsTheNextFreeCode() {
        institutionIsOurs();
        when(repository.existsByEmployeeCodeAndCustomerId(eq("DIT-FAC-0001"), anyLong())).thenReturn(true);
        when(repository.existsByEmployeeCodeAndCustomerId(eq("DIT-FAC-0002"), anyLong())).thenReturn(false);

        CodeSuggestionResponse suggestion = service.suggestEmployeeCode(StaffCategory.TEACHING);

        assertThat(suggestion.getCode()).isEqualTo("DIT-FAC-0002");
        assertThat(suggestion.getAttemptsTried()).isEqualTo(1);
    }

    // ---- The profile --------------------------------------------------------

    @Test
    @DisplayName("teaching nothing is reported as unassigned rather than as nought per cent")
    void teachingSaysWhenNothingIsAssigned() {
        Staff staff = existing();
        staff.setTeachingLoadHoursPerWeek(16);
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID)).thenReturn(Optional.of(staff));
        when(profiles.assignmentsFor(INSTITUTE_ID, 31L)).thenReturn(List.of());
        when(profiles.assignedHoursFor(INSTITUTE_ID, 31L)).thenReturn(0d);

        var teaching = service.teachingFor(PUBLIC_ID);

        assertThat(teaching.getBand()).isEqualTo(WorkloadBands.UNASSIGNED);
        assertThat(teaching.getUtilisationPercentage()).isNull();
        assertThat(teaching.getAssignedHoursPerWeek()).isZero();
    }

    @Test
    @DisplayName("re-engaging somebody clears the relieving date rather than leaving both set")
    void updateClearsTheRelievingDateOnReengagement() {
        Staff staff = existing();
        staff.setStatus(StaffStatus.RESIGNED);
        staff.setRelievingDate(LocalDate.of(2026, 3, 31));
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID)).thenReturn(Optional.of(staff));
        when(repository.existsByEmployeeCodeAndCustomerIdAndIdNot("DIT-FAC-0001", INSTITUTE_ID, 31L))
                .thenReturn(false);
        when(repository.save(any(Staff.class))).thenAnswer(call -> call.getArgument(0));
        when(identities.mirrorStaff(any())).thenReturn(CORE_PERSON_ID);
        institutionIsOurs();

        StaffRequest request = request("DIT-FAC-0001");
        request.setStatus(StaffStatus.ACTIVE);
        service.update(PUBLIC_ID, request);

        assertThat(staff.getStatus()).isEqualTo(StaffStatus.ACTIVE);
        assertThat(staff.getRelievingDate()).isNull();
    }

    // ---- Inviting somebody to sign in ---------------------------------------

    @Test
    @DisplayName("inviting an appointment with no core person behind it is refused, not attempted")
    void inviteRefusesAnUnlinkedAppointment() {
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(existing()));

        assertThatThrownBy(() -> service.inviteToSignIn(PUBLIC_ID))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("Link the account first");

        verify(identities, never()).inviteToSignIn(anyLong());
    }

    @Test
    @DisplayName("an invitation that could not be emailed is reported rather than hidden")
    void inviteReportsWhatCoreSaid() {
        Staff staff = existing();
        staff.setUserId(CORE_PERSON_ID);
        when(repository.findByPublicIdAndCustomerId(PUBLIC_ID, INSTITUTE_ID)).thenReturn(Optional.of(staff));
        when(identities.inviteToSignIn(CORE_PERSON_ID)).thenReturn(
                new CoreIdentityService.Invitation(true, false, "The realm has no email server."));

        AccountInvitationResponse response = service.inviteToSignIn(PUBLIC_ID);

        assertThat(response.isHasAccount()).isTrue();
        assertThat(response.isInvitationSent()).isFalse();
        assertThat(response.getMessage()).contains("email server");
        assertThat(response.getStaffPublicId()).isEqualTo(PUBLIC_ID);
    }
}
