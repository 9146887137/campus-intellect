package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentResponse;
import com.smartcampus.campusIntellect.campus.dto.CodeSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.InstitutionResponse;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.exception.DuplicateResourceException;
import com.smartcampus.campusIntellect.campus.exception.InvalidFilterException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.mapper.DepartmentMapper;
import com.smartcampus.campusIntellect.campus.model.Department;
import com.smartcampus.campusIntellect.campus.model.DepartmentStatus;
import com.smartcampus.campusIntellect.campus.repository.DepartmentDao;
import com.smartcampus.campusIntellect.campus.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.campus.service.DepartmentCodeGenerator;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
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

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
 * Unit tests for {@link DepartmentServiceImpl}.
 *
 * <p>The repository and the campus-core integration are mocked, so these exercise the service's
 * own decisions - scoping to the institute, rejecting duplicate codes, stamping the audit
 * columns, retiring rather than deleting - and nothing else.
 */
@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {

    private static final Long INSTITUTE_ID = 21L;
    private static final Long USER_ID = 108L;
    private static final String PUBLIC_ID = "abc123def456ghi789jkl01234";
    private static final Long INSTITUTION_ID = 1L;

    @Mock
    private DepartmentRepository repository;

    @Mock
    private DepartmentDao dao;

    @Mock
    private CoreUserIntegrationService coreUsers;

    @Mock
    private CoreUserDirectoryService userNames;

    @Mock
    private InstitutionService institutions;

    private DepartmentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DepartmentServiceImpl(repository, dao, new DepartmentMapper(), coreUsers,
                userNames, institutions, new DepartmentCodeGenerator(3, 4));
        when(coreUsers.resolveCaller()).thenReturn(new CallerContext(USER_ID, INSTITUTE_ID));
    }

    private Department existing() {
        Department department = new Department();
        department.setId(7L);
        department.setPublicId(PUBLIC_ID);
        department.setCustomerId(INSTITUTE_ID);
        department.setInstitutionId(1L);
        department.setCode("CSE");
        department.setName("Computer Science");
        department.setStatus(DepartmentStatus.ACTIVE);
        return department;
    }

    /**
     * The institution the caller's institute runs.
     *
     * <p>Stubbed only by the tests that create, rather than once for all of them: an update
     * never settles an institution - a department does not move - and a stub nothing uses would
     * be reported as one left behind.
     */
    private void institutionResolvesToOurs() {
        when(institutions.resolveForCaller()).thenReturn(INSTITUTION_ID);
    }

    /** The institution a code is built from. */
    private void institutionIsOurs(String code) {
        InstitutionResponse institution = new InstitutionResponse();
        institution.setId(INSTITUTION_ID);
        institution.setCode(code);
        when(institutions.requireCurrent()).thenReturn(institution);
    }

    private DepartmentRequest request(String code, String name) {
        DepartmentRequest request = new DepartmentRequest();
        request.setCode(code);
        request.setName(name);
        return request;
    }

    @Test
    @DisplayName("a new department is stamped with the caller's institute, not anything they sent")
    void createStampsTheCallersInstitute() {
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull("MECH", INSTITUTE_ID)).thenReturn(false);
        when(repository.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));

        institutionResolvesToOurs();
        service.create(request("MECH", "Mechanical"));

        ArgumentCaptor<Department> saved = ArgumentCaptor.forClass(Department.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getCustomerId()).isEqualTo(INSTITUTE_ID);
        assertThat(saved.getValue().getCreator()).isEqualTo(USER_ID);
        assertThat(saved.getValue().getLastModifier()).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("a new department gets a public id, and never exposes the database id")
    void createAssignsAPublicId() {
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull(anyString(), anyLong())).thenReturn(false);
        when(repository.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));

        institutionResolvesToOurs();
        DepartmentResponse response = service.create(request("MECH", "Mechanical"));

        assertThat(response.getPublicId()).isNotBlank().hasSize(26);
    }

    @Test
    @DisplayName("status defaults to ACTIVE when the caller does not choose one")
    void createDefaultsToActive() {
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull(anyString(), anyLong())).thenReturn(false);
        when(repository.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));

        institutionResolvesToOurs();
        DepartmentResponse response = service.create(request("MECH", "Mechanical"));

        assertThat(response.getStatus()).isEqualTo(DepartmentStatus.ACTIVE);
    }

    @Test
    @DisplayName("a code already used at this institute is refused before anything is written")
    void createRejectsADuplicateCode() {
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull("CSE", INSTITUTE_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("CSE", "Computer Science")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("CSE");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("reading a department of another institute is a not-found, not someone else's row")
    void findByPublicIdIsScopedToTheInstitute() {
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByPublicId(PUBLIC_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("an update keeps the original creator and moves only the last modifier")
    void updateKeepsTheOriginalCreator() {
        Department department = existing();
        department.setCreator(99L);
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(department));
        when(repository.existsByCodeAndCustomerIdAndIdNotAndDeletedAtIsNull("CSE", INSTITUTE_ID, 7L))
                .thenReturn(false);
        when(repository.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));

        service.update(PUBLIC_ID, request("CSE", "Computer Science and Engineering"));

        assertThat(department.getCreator()).isEqualTo(99L);
        assertThat(department.getLastModifier()).isEqualTo(USER_ID);
        assertThat(department.getName()).isEqualTo("Computer Science and Engineering");
    }

    @Test
    @DisplayName("an update may keep its own code without tripping the duplicate check")
    void updateIgnoresItsOwnCode() {
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(existing()));
        when(repository.existsByCodeAndCustomerIdAndIdNotAndDeletedAtIsNull("CSE", INSTITUTE_ID, 7L))
                .thenReturn(false);
        when(repository.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));

        service.update(PUBLIC_ID, request("CSE", "Renamed"));

        verify(repository).existsByCodeAndCustomerIdAndIdNotAndDeletedAtIsNull("CSE", INSTITUTE_ID, 7L);
    }

    @Test
    @DisplayName("an update taking a code another department holds is refused")
    void updateRejectsACodeAnotherDepartmentHolds() {
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(existing()));
        when(repository.existsByCodeAndCustomerIdAndIdNotAndDeletedAtIsNull("MECH", INSTITUTE_ID, 7L))
                .thenReturn(true);

        assertThatThrownBy(() -> service.update(PUBLIC_ID, request("MECH", "Mechanical")))
                .isInstanceOf(DuplicateResourceException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("deleting retires the row rather than removing it")
    void deleteIsASoftDelete() {
        Department department = existing();
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(department));
        when(repository.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));

        service.deleteByPublicId(PUBLIC_ID);

        assertThat(department.getDeletedAt()).isNotNull();
        assertThat(department.getLastModifier()).isEqualTo(USER_ID);
        verify(repository, never()).delete(any(Department.class));
        verify(repository, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("deleting something this institute does not have is a not-found")
    void deleteRejectsAnUnknownDepartment() {
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteByPublicId(PUBLIC_ID))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("a search with no filters still runs, and reports the totals")
    void searchToleratesANullRequest() {
        Page<Department> page = new PageImpl<>(List.of(existing()), PageRequest.of(0, 25), 1);
        when(repository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        PagedResponse<DepartmentResponse> response = service.search(null);

        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getTotalElements()).isEqualTo(1);
        assertThat(response.getTotalPages()).isEqualTo(1);
    }

    @Test
    @DisplayName("ordering by something that is not a field is refused, not passed to the database")
    void searchRejectsAnUnknownSortProperty() {
        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setOrderBy("'; DROP TABLE DEPARTMENT; --");

        assertThatThrownBy(() -> service.search(request))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("Cannot order by");

        verify(repository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("a filter naming a field the list does not offer is refused")
    void searchRejectsAnUnknownFilterField() {
        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter("secretColumn==1");

        assertThatThrownBy(() -> service.search(request))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("cannot be filtered on");

        verify(repository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("a filter cannot reach the institute column, whatever it asks for")
    void searchRejectsAFilterOnTheTenant() {
        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter("customerId==99");

        assertThatThrownBy(() -> service.search(request))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("cannot be filtered on");

        verify(repository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("a filter that is not valid FIQL is refused rather than guessed at")
    void searchRejectsMalformedFiql() {
        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter("name==");

        assertThatThrownBy(() -> service.search(request))
                .isInstanceOf(InvalidFilterException.class);

        verify(repository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("a well-formed filter reaches the database, ordered as asked")
    void searchAcceptsAFilter() {
        FiqlSearchRequest request = new FiqlSearchRequest();
        request.setFilter("status==ACTIVE;name==*science*");
        request.setOrderBy("code");
        request.setOrderDirection("DESC");
        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existing()), PageRequest.of(0, 25), 1));

        service.search(request);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(any(Specification.class), pageable.capture());
        assertThat(pageable.getValue().getSort().getOrderFor("code")).isNotNull();
        assertThat(pageable.getValue().getSort().getOrderFor("code").isDescending()).isTrue();
    }

    @Test
    @DisplayName("counting asks the database for a number, not for a page of rows")
    void countDoesNotFetchRows() {
        when(repository.count(any(Specification.class))).thenReturn(12L);

        assertThat(service.count(new FiqlSearchRequest())).isEqualTo(12L);
        verify(repository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("the institution is taken from the signed-in user, not from the payload")
    void createStampsTheInstitutionFromContext() {
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull("MECH", INSTITUTE_ID)).thenReturn(false);
        institutionResolvesToOurs();
        when(repository.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));

        service.create(request("MECH", "Mechanical"));

        ArgumentCaptor<Department> saved = ArgumentCaptor.forClass(Department.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getInstitutionId()).isEqualTo(INSTITUTION_ID);
    }

    @Test
    @DisplayName("a parent this institute does not have is refused, with the field named")
    void createRejectsAnUnknownParent() {
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull("MECH", INSTITUTE_ID)).thenReturn(false);
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull("nosuchparent0000000000000", INSTITUTE_ID))
                .thenReturn(Optional.empty());

        DepartmentRequest request = request("MECH", "Mechanical");
        request.setParentDepartmentPublicId("nosuchparent0000000000000");

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("no department with id");

        verify(repository, never()).save(any(Department.class));
    }

    @Test
    @DisplayName("a department cannot be made its own parent")
    void updateRejectsSelfAsParent() {
        Department department = existing();
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(department));
        when(repository.existsByCodeAndCustomerIdAndIdNotAndDeletedAtIsNull("CSE", INSTITUTE_ID, 7L))
                .thenReturn(false);

        DepartmentRequest request = request("CSE", "Computer Science");
        request.setParentDepartmentPublicId(PUBLIC_ID);

        assertThatThrownBy(() -> service.update(PUBLIC_ID, request))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("cannot be its own parent");

        verify(repository, never()).save(any(Department.class));
    }

    @Test
    @DisplayName("a suggested code is built from the institution and the name")
    void suggestsACodeFromTheInstitutionAndName() {
        institutionIsOurs("DIT-PUNE");
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull("DIT-CSE-01", INSTITUTE_ID))
                .thenReturn(false);

        CodeSuggestionResponse suggestion = service.suggestCode("Computer Science and Engineering");

        assertThat(suggestion.getCode()).isEqualTo("DIT-CSE-01");
        assertThat(suggestion.getAttemptsTried()).isZero();
    }

    @Test
    @DisplayName("a code already in use is skipped, and the next one offered")
    void suggestsTheNextFreeCode() {
        institutionIsOurs("DIT-PUNE");
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull("DIT-CSE-01", INSTITUTE_ID))
                .thenReturn(true);
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull("DIT-CSE-02", INSTITUTE_ID))
                .thenReturn(false);

        CodeSuggestionResponse suggestion = service.suggestCode("Computer Science and Engineering");

        assertThat(suggestion.getCode()).isEqualTo("DIT-CSE-02");
        assertThat(suggestion.getAttemptsTried()).isEqualTo(1);
    }

    @Test
    @DisplayName("a one-word department gets letters rather than a single initial")
    void suggestsLettersForAOneWordName() {
        institutionIsOurs("DIT-PUNE");
        when(repository.existsByCodeAndCustomerIdAndDeletedAtIsNull(anyString(), anyLong()))
                .thenReturn(false);

        assertThat(service.suggestCode("Mathematics").getCode()).isEqualTo("DIT-MATH-01");
    }

    @Test
    @DisplayName("the people behind a row come back by name, not only as ids")
    void readResolvesTheAuditUsersToNames() {
        Department department = existing();
        department.setCreator(USER_ID);
        department.setLastModifier(42L);
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(department));
        when(userNames.namesByIdFor(Set.of(USER_ID, 42L)))
                .thenReturn(Map.of(USER_ID, "Asha Kulkarni", 42L, "Ravi Menon"));

        DepartmentResponse response = service.findByPublicId(PUBLIC_ID);

        assertThat(response.getCreator()).isEqualTo(USER_ID);
        assertThat(response.getCreatorName()).isEqualTo("Asha Kulkarni");
        assertThat(response.getLastModifierName()).isEqualTo("Ravi Menon");
    }

    @Test
    @DisplayName("a name campus-core cannot answer for leaves the id alone rather than failing")
    void readSurvivesAnUnresolvedName() {
        Department department = existing();
        department.setCreator(USER_ID);
        department.setLastModifier(USER_ID);
        when(repository.findByPublicIdAndCustomerIdAndDeletedAtIsNull(PUBLIC_ID, INSTITUTE_ID))
                .thenReturn(Optional.of(department));
        when(userNames.namesByIdFor(Set.of(USER_ID))).thenReturn(Map.of());

        DepartmentResponse response = service.findByPublicId(PUBLIC_ID);

        assertThat(response.getCreator()).isEqualTo(USER_ID);
        assertThat(response.getCreatorName()).isNull();
    }
}
