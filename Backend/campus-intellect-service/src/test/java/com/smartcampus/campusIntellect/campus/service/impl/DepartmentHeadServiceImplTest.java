package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentHeadResponse;
import com.smartcampus.campusIntellect.campus.dto.StaffRef;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.model.DepartmentRole;
import com.smartcampus.campusIntellect.campus.model.EmploymentType;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import com.smartcampus.campusIntellect.campus.model.StaffDepartmentRole;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import com.smartcampus.campusIntellect.campus.repository.StaffDepartmentRoleRepository;
import com.smartcampus.campusIntellect.campus.service.DepartmentService;
import com.smartcampus.campusIntellect.campus.service.StaffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DepartmentHeadServiceImpl}.
 *
 * <p>The rules are the point of this service, so the tests are the rules: who may hold the post,
 * and what an appointment does to the one before it. A product that lets a visiting lecturer
 * head a department, or that leaves two live appointments behind, is wrong in a way no screen
 * will show until somebody asks who signed something.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DepartmentHeadServiceImplTest {

    private static final Long INSTITUTE_ID = 21L;
    private static final Long USER_ID = 108L;
    private static final CallerContext CALLER = new CallerContext(USER_ID, INSTITUTE_ID);

    private static final String DEPARTMENT = "dept0000000000000000000001";
    private static final Long DEPARTMENT_ID = 7L;

    private static final String STAFF = "staff000000000000000000001";
    private static final Long STAFF_ID = 42L;

    @Mock
    private StaffDepartmentRoleRepository roles;

    @Mock
    private DepartmentService departments;

    @Mock
    private StaffService staff;

    @Mock
    private CoreUserIntegrationService coreUsers;

    private DepartmentHeadServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DepartmentHeadServiceImpl(roles, departments, staff, coreUsers);

        when(coreUsers.resolveCaller()).thenReturn(CALLER);
        when(departments.requireIdByPublicId(DEPARTMENT)).thenReturn(DEPARTMENT_ID);
        when(staff.requireIdByPublicId(STAFF)).thenReturn(STAFF_ID);
        when(roles.save(any(StaffDepartmentRole.class))).thenAnswer(call -> call.getArgument(0));
        when(staff.refsByIdForCaller(anyCollection())).thenReturn(Map.of(
                STAFF_ID, new StaffRef(STAFF, "DIT-FAC-0002", "Vinod More", "Professor")));
    }

    /** A teacher who may hold the post; each test spoils one thing about them. */
    private StaffResponse eligible() {
        StaffResponse member = new StaffResponse();
        member.setPublicId(STAFF);
        member.setEmployeeCode("DIT-FAC-0002");
        member.setFullName("Vinod More");
        member.setDesignation("Professor");
        member.setStaffCategory(StaffCategory.TEACHING);
        member.setEmploymentType(EmploymentType.PERMANENT);
        member.setStatus(StaffStatus.ACTIVE);
        member.setDepartmentPublicId(DEPARTMENT);
        return member;
    }

    private DepartmentHeadRequest request() {
        DepartmentHeadRequest request = new DepartmentHeadRequest();
        request.setStaffPublicId(STAFF);
        return request;
    }

    private void givenTheCandidateIs(StaffResponse member) {
        when(staff.findByPublicId(STAFF)).thenReturn(member);
    }

    private void givenTheDepartmentHasNoHead() {
        when(roles.findByCustomerIdAndDepartmentIdAndRoleInDepartmentAndValidTillIsNullOrderByValidFromDesc(
                INSTITUTE_ID, DEPARTMENT_ID, DepartmentRole.HOD)).thenReturn(List.of());
    }

    // ---- Who may hold the post ---------------------------------------------

    @Test
    @DisplayName("appoints an active, permanent teacher of the department")
    void appointsAnEligibleTeacher() {
        givenTheCandidateIs(eligible());
        givenTheDepartmentHasNoHead();

        DepartmentHeadResponse head = service.appoint(DEPARTMENT, request());

        assertThat(head.isVacant()).isFalse();
        assertThat(head.getStaffPublicId()).isEqualTo(STAFF);
        assertThat(head.getSince()).isEqualTo(LocalDate.now());

        ArgumentCaptor<StaffDepartmentRole> written = ArgumentCaptor.forClass(StaffDepartmentRole.class);
        verify(roles).save(written.capture());
        assertThat(written.getValue().getRoleInDepartment()).isEqualTo(DepartmentRole.HOD);
        assertThat(written.getValue().getDepartmentId()).isEqualTo(DEPARTMENT_ID);
        assertThat(written.getValue().getValidTill()).isNull();

        verify(departments).recordHead(DEPARTMENT, STAFF_ID);
    }

    @Test
    @DisplayName("refuses non-teaching staff, saying so")
    void refusesNonTeachingStaff() {
        StaffResponse clerk = eligible();
        clerk.setStaffCategory(StaffCategory.ADMINISTRATIVE);
        givenTheCandidateIs(clerk);
        givenTheDepartmentHasNoHead();

        assertThatThrownBy(() -> service.appoint(DEPARTMENT, request()))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("academic post");

        verify(roles, never()).save(any());
        verify(departments, never()).recordHead(any(), any());
    }

    @Test
    @DisplayName("refuses anybody who is not permanent")
    void refusesATemporaryAppointment() {
        StaffResponse visiting = eligible();
        visiting.setEmploymentType(EmploymentType.VISITING);
        givenTheCandidateIs(visiting);
        givenTheDepartmentHasNoHead();

        assertThatThrownBy(() -> service.appoint(DEPARTMENT, request()))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("permanent");

        verify(roles, never()).save(any());
    }

    @Test
    @DisplayName("refuses anybody who is not active")
    void refusesSomebodyOnLeave() {
        StaffResponse away = eligible();
        away.setStatus(StaffStatus.ON_LEAVE);
        givenTheCandidateIs(away);
        givenTheDepartmentHasNoHead();

        assertThatThrownBy(() -> service.appoint(DEPARTMENT, request()))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("active");
    }

    @Test
    @DisplayName("refuses somebody who has been relieved, even while the record says active")
    void refusesSomebodyWhoHasLeft() {
        StaffResponse leaving = eligible();
        leaving.setRelievingDate(LocalDate.now().minusDays(1));
        givenTheCandidateIs(leaving);
        givenTheDepartmentHasNoHead();

        assertThatThrownBy(() -> service.appoint(DEPARTMENT, request()))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("relieved");
    }

    @Test
    @DisplayName("refuses a teacher from another department")
    void refusesAnOutsider() {
        StaffResponse outsider = eligible();
        outsider.setDepartmentPublicId("dept0000000000000000000002");
        givenTheCandidateIs(outsider);
        givenTheDepartmentHasNoHead();

        assertThatThrownBy(() -> service.appoint(DEPARTMENT, request()))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("another department");
    }

    // ---- What an appointment does to the one before it ----------------------

    @Test
    @DisplayName("closes the outgoing appointment the day before the new one starts")
    void closesTheOutgoingAppointment() {
        givenTheCandidateIs(eligible());

        StaffDepartmentRole outgoing = new StaffDepartmentRole();
        outgoing.setStaffId(99L);
        outgoing.setDepartmentId(DEPARTMENT_ID);
        outgoing.setRoleInDepartment(DepartmentRole.HOD);
        outgoing.setValidFrom(LocalDate.now().minusYears(2));

        when(roles.findByCustomerIdAndDepartmentIdAndRoleInDepartmentAndValidTillIsNullOrderByValidFromDesc(
                INSTITUTE_ID, DEPARTMENT_ID, DepartmentRole.HOD)).thenReturn(List.of(outgoing));

        LocalDate from = LocalDate.now();
        DepartmentHeadRequest request = request();
        request.setEffectiveFrom(from);

        service.appoint(DEPARTMENT, request);

        assertThat(outgoing.getValidTill()).isEqualTo(from.minusDays(1));
    }

    @Test
    @DisplayName("never ends an appointment before it began")
    void doesNotEndAnAppointmentBeforeItBegan() {
        givenTheCandidateIs(eligible());

        LocalDate today = LocalDate.now();
        StaffDepartmentRole appointedToday = new StaffDepartmentRole();
        appointedToday.setStaffId(99L);
        appointedToday.setDepartmentId(DEPARTMENT_ID);
        appointedToday.setRoleInDepartment(DepartmentRole.HOD);
        appointedToday.setValidFrom(today);

        when(roles.findByCustomerIdAndDepartmentIdAndRoleInDepartmentAndValidTillIsNullOrderByValidFromDesc(
                INSTITUTE_ID, DEPARTMENT_ID, DepartmentRole.HOD)).thenReturn(List.of(appointedToday));

        DepartmentHeadRequest request = request();
        request.setEffectiveFrom(today);

        service.appoint(DEPARTMENT, request);

        assertThat(appointedToday.getValidTill()).isEqualTo(today);
    }

    @Test
    @DisplayName("refuses to appoint the person who already holds the post")
    void refusesToReappointTheSamePerson() {
        givenTheCandidateIs(eligible());

        StaffDepartmentRole current = new StaffDepartmentRole();
        current.setStaffId(STAFF_ID);
        current.setDepartmentId(DEPARTMENT_ID);
        current.setRoleInDepartment(DepartmentRole.HOD);
        current.setValidFrom(LocalDate.now().minusYears(1));

        when(roles.findByCustomerIdAndDepartmentIdAndRoleInDepartmentAndValidTillIsNullOrderByValidFromDesc(
                INSTITUTE_ID, DEPARTMENT_ID, DepartmentRole.HOD)).thenReturn(List.of(current));

        assertThatThrownBy(() -> service.appoint(DEPARTMENT, request()))
                .isInstanceOf(InvalidReferenceException.class)
                .hasMessageContaining("already heads");

        assertThat(current.getValidTill()).isNull();
    }

    @Test
    @DisplayName("vacating closes the appointment and clears the department's own column")
    void vacatingLeavesThePostEmpty() {
        StaffDepartmentRole current = new StaffDepartmentRole();
        current.setStaffId(STAFF_ID);
        current.setDepartmentId(DEPARTMENT_ID);
        current.setRoleInDepartment(DepartmentRole.HOD);
        current.setValidFrom(LocalDate.now().minusYears(1));

        when(roles.findByCustomerIdAndDepartmentIdAndRoleInDepartmentAndValidTillIsNullOrderByValidFromDesc(
                INSTITUTE_ID, DEPARTMENT_ID, DepartmentRole.HOD)).thenReturn(List.of(current));

        DepartmentHeadResponse head = service.vacate(DEPARTMENT);

        assertThat(head.isVacant()).isTrue();
        assertThat(head.getPreviousHeadName()).isEqualTo("Vinod More");
        assertThat(current.getValidTill()).isEqualTo(LocalDate.now());
        verify(departments).recordHead(DEPARTMENT, null);
    }

    @Test
    @DisplayName("a department between heads reads as vacant rather than as missing")
    void aVacantPostIsAnAnswer() {
        givenTheDepartmentHasNoHead();

        DepartmentHeadResponse head = service.current(DEPARTMENT);

        assertThat(head.isVacant()).isTrue();
        assertThat(head.getStaffPublicId()).isNull();
        assertThat(head.getDepartmentPublicId()).isEqualTo(DEPARTMENT);
    }
}
