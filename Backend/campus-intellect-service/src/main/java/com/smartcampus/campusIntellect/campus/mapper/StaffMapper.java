package com.smartcampus.campusIntellect.campus.mapper;

import com.smartcampus.campusIntellect.campus.dto.CorePerson;
import com.smartcampus.campusIntellect.campus.dto.DepartmentRef;
import com.smartcampus.campusIntellect.campus.dto.StaffRequest;
import com.smartcampus.campusIntellect.campus.dto.StaffResponse;
import com.smartcampus.campusIntellect.campus.model.Staff;
import com.smartcampus.campusIntellect.campus.model.StaffStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Converts between the staff entity and the shapes the API speaks.
 *
 * <p>Kept out of the service so the service reads as business steps rather than forty lines of
 * field copying, and so the rules about what a request may and may not set live in one place.
 *
 * <p>The person's own details are not written to the entity at all. They go to campus-core,
 * which owns people; what comes back into a response is read from core per request and never
 * stored here.
 */
@Component("campusStaffMapper")
public class StaffMapper {

    /**
     * Builds a new entity from an appointment request.
     *
     * <p>The tenant, the institution, the audit columns and the public id are not taken from
     * the request - they are the service's to set - so a caller cannot appoint somebody at an
     * institute they do not work at.
     *
     * @param request      what the caller sent
     * @param departmentId the department, resolved from its public id by the service; null for none
     * @return a detached entity, not yet owned by an institute
     */
    public Staff toNewEntity(StaffRequest request, Long departmentId) {
        Staff staff = new Staff();
        applyEditableFields(staff, request, departmentId);
        staff.setStatus(request.getStatus() != null ? request.getStatus() : StaffStatus.ACTIVE);
        return staff;
    }

    /**
     * Applies an edit to a record already loaded.
     *
     * <p>Status is only changed when the caller sends one, and a status that ends the
     * employment is refused by the service: leaving needs a relieving date with it, which is a
     * different operation.
     *
     * @param staff        the row being edited
     * @param request      what the caller sent
     * @param departmentId the department, resolved from its public id by the service; null for none
     */
    public void applyUpdate(Staff staff, StaffRequest request, Long departmentId) {
        applyEditableFields(staff, request, departmentId);
        if (request.getStatus() != null) {
            staff.setStatus(request.getStatus());
        }
    }

    /** The employment fields a caller may set, on both appointment and edit. */
    private void applyEditableFields(Staff staff, StaffRequest request, Long departmentId) {
        staff.setDepartmentId(departmentId);
        staff.setEmployeeCode(request.getEmployeeCode());
        staff.setStaffCategory(request.getStaffCategory());
        staff.setDesignation(request.getDesignation());
        staff.setEmploymentType(request.getEmploymentType());
        staff.setJoiningDate(request.getJoiningDate());
        staff.setConfirmationDate(request.getConfirmationDate());
        staff.setHighestQualification(blankToNull(request.getHighestQualification()));
        staff.setSpecialization(blankToNull(request.getSpecialization()));
        staff.setPriorExperienceMonths(orZero(request.getPriorExperienceMonths()));
        staff.setTeachingLoadHoursPerWeek(request.getTeachingLoadHoursPerWeek());
        staff.setOfficialEmail(blankToNull(request.getOfficialEmail()));
        staff.setOfficialPhone(blankToNull(request.getOfficialPhone()));
    }

    /**
     * One member of staff as the API returns them, employment only.
     *
     * <p>The person's fields come back null. Used where core was not asked.
     *
     * @param staff      the row
     * @param department the department they belong to, or null when they belong to none
     * @return the response
     */
    public StaffResponse toResponse(Staff staff, DepartmentRef department) {
        return toResponse(staff, department, null, Map.of());
    }

    /**
     * One member of staff in full.
     *
     * @param staff         the row
     * @param department    the department they belong to, or null when they belong to none
     * @param person        who they are, from campus-core, or null when core could not be asked
     * @param namesByUserId display names for the audit ids, as far as they could be resolved
     * @return the response
     */
    public StaffResponse toResponse(Staff staff, DepartmentRef department, CorePerson person,
                                    Map<Long, String> namesByUserId) {
        StaffResponse response = new StaffResponse();

        response.setPublicId(staff.getPublicId());
        response.setUserId(staff.getUserId());
        response.setIdentityLinked(staff.getUserId() != null);

        applyPerson(response, person);

        response.setDepartmentPublicId(department == null ? null : department.publicId());
        response.setDepartmentName(department == null ? null : department.name());
        response.setEmployeeCode(staff.getEmployeeCode());
        response.setStaffCategory(staff.getStaffCategory());
        response.setDesignation(staff.getDesignation());
        response.setEmploymentType(staff.getEmploymentType());
        response.setJoiningDate(staff.getJoiningDate());
        response.setConfirmationDate(staff.getConfirmationDate());
        response.setRelievingDate(staff.getRelievingDate());
        response.setHighestQualification(staff.getHighestQualification());
        response.setSpecialization(staff.getSpecialization());
        response.setPriorExperienceMonths(staff.getPriorExperienceMonths());
        response.setTeachingLoadHoursPerWeek(staff.getTeachingLoadHoursPerWeek());
        response.setOfficialEmail(staff.getOfficialEmail());
        response.setOfficialPhone(staff.getOfficialPhone());
        response.setStatus(staff.getStatus());
        response.setRowVersion(staff.getRowVersion());

        response.setCreator(staff.getCreator());
        response.setCreatedTime(staff.getCreatedTime());
        response.setLastModifier(staff.getLastModifier());
        response.setModifiedTime(staff.getModifiedTime());
        response.setCreatorName(nameOf(staff.getCreator(), namesByUserId));
        response.setLastModifierName(nameOf(staff.getLastModifier(), namesByUserId));

        return response;
    }

    /**
     * A page of staff, in the order given.
     *
     * <p>One map of names serves both the people the rows are about and the people who wrote
     * the rows: all of them are campus-core users, and resolving them together is one lookup
     * for the page rather than two.
     *
     * @param staff         the rows
     * @param departments   the departments on the page, keyed by database id
     * @param namesByUserId display names, keyed by core user id, as far as they resolved
     * @return the responses, in the same order
     */
    public List<StaffResponse> toResponses(List<Staff> staff,
                                           Map<Long, DepartmentRef> departments,
                                           Map<Long, String> namesByUserId) {
        List<StaffResponse> responses = new ArrayList<>(staff.size());
        for (Staff row : staff) {
            StaffResponse response =
                    toResponse(row, departmentOf(row.getDepartmentId(), departments), null, namesByUserId);
            response.setFullName(nameOf(row.getUserId(), namesByUserId));
            responses.add(response);
        }
        return responses;
    }

    /** Fills in who the person is, where core could say. */
    private void applyPerson(StaffResponse response, CorePerson person) {
        if (person == null) {
            return;
        }
        response.setCanSignIn(person.canSignIn());
        response.setFirstName(person.firstName());
        response.setLastName(person.lastName());
        response.setFullName(person.fullName());
        response.setPersonalEmail(person.email());
        response.setPersonalPhone(person.phone());
        response.setDateOfBirth(person.dateOfBirth());
        response.setGender(person.gender());
        response.setPhotoUrl(person.photoUrl());
    }

    /** The department of one row, or null when it has none or it was not loaded. */
    private DepartmentRef departmentOf(Long departmentId, Map<Long, DepartmentRef> departments) {
        return departmentId == null ? null : departments.get(departmentId);
    }

    /** The name behind a user id, or null when it is missing or could not be resolved. */
    private String nameOf(Long userId, Map<Long, String> namesByUserId) {
        return userId == null ? null : namesByUserId.get(userId);
    }

    /**
     * Prior experience, with "not given" read as none.
     *
     * <p>The column holds a count and does not accept null; a form left empty means nobody
     * recorded any, which is zero months.
     */
    private Integer orZero(Integer months) {
        return months == null ? 0 : months;
    }

    /**
     * An untouched optional field, as "not given".
     *
     * <p>A form submits an empty string where a caller using the API directly sends null, and
     * the two mean the same thing to everything downstream.
     */
    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
