package com.smartcampus.campusIntellect.campus.mapper;

import com.smartcampus.campusIntellect.campus.dto.DepartmentRequest;
import com.smartcampus.campusIntellect.campus.dto.DepartmentResponse;
import com.smartcampus.campusIntellect.campus.model.Department;
import com.smartcampus.campusIntellect.campus.model.DepartmentStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Converts between the department entity and the shapes the API speaks.
 *
 * <p>Kept out of the service so the service reads as business steps rather than forty lines of
 * field copying, and so the rules about what a request may and may not set live in one place.
 */
@Component("campusDepartmentMapper")
public class DepartmentMapper {

    /**
     * Builds a new entity from a create request.
     *
     * <p>The tenant, the audit columns and the public id are not taken from the request - they
     * are the service's to set - so a caller cannot choose which institute a department lands in.
     *
     * @param request        what the caller sent
     * @param parentId       the parent, resolved from its public id by the service; null for none
     * @return a detached entity, not yet owned by an institute
     */
    public Department toNewEntity(DepartmentRequest request, Long parentId) {
        Department department = new Department();
        applyEditableFields(department, request, parentId);
        department.setStatus(request.getStatus() != null ? request.getStatus() : DepartmentStatus.ACTIVE);
        return department;
    }

    /**
     * Applies an update to an existing entity.
     *
     * <p>Status is only changed when the caller sends one: an update that omits it should not
     * silently reactivate a retired department.
     *
     * @param department the row being edited
     * @param request    what the caller sent
     * @param parentId   the parent, resolved from its public id by the service; null for none
     */
    public void applyUpdate(Department department, DepartmentRequest request, Long parentId) {
        applyEditableFields(department, request, parentId);
        if (request.getStatus() != null) {
            department.setStatus(request.getStatus());
        }
    }

    /**
     * The fields a caller is allowed to set, on both create and update.
     *
     * <p>The institution is not among them. It is settled by the service from the signed-in
     * user, and a department never moves between institutions - that would quietly take its
     * programmes, staff and students with it.
     */
    private void applyEditableFields(Department department, DepartmentRequest request, Long parentId) {
        department.setParentDepartmentId(parentId);
        department.setCode(request.getCode());
        department.setName(request.getName());
        department.setDescription(blankToNull(request.getDescription()));
        /* The head of department is deliberately not here. Who runs a department is an
           appointment with a date and an eligibility rule behind it, not a field somebody can
           change while correcting a phone number - see DepartmentHeadService. Leaving it
           untouched also means an edit cannot vacate the post by omitting it. */
        department.setEmail(blankToNull(request.getEmail()));
        department.setPhone(blankToNull(request.getPhone()));
        department.setEstablishedYear(request.getEstablishedYear());
    }

    /**
     * An untouched optional field, as "not given".
     *
     * <p>A form submits an empty string where a caller using the API directly sends null, and
     * the two mean the same thing. The database does not agree: its CHECK constraints allow null
     * or a well-formed value, and an empty string is neither.
     *
     * @param value what the caller sent
     * @return the value, or null when it holds nothing
     */
    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    /**
     * The shape the API returns, for a department whose parent is not to hand.
     *
     * <p>The parent fields come back null. Used where the caller does not need them.
     *
     * @param department the row
     * @return its public representation
     */
    public DepartmentResponse toResponse(Department department) {
        return toResponse(department, null, Map.of());
    }

    /**
     * The shape the API returns, without names for the audit ids.
     *
     * @param department the row
     * @param parent     the department above it, or null when there is none or it was not loaded
     * @return its public representation
     */
    public DepartmentResponse toResponse(Department department, Department parent) {
        return toResponse(department, parent, Map.of());
    }

    /**
     * The shape the API returns.
     *
     * @param department   the row
     * @param parent       the department above it, or null when there is none or it was not loaded
     * @param namesByUserId display names for the audit ids, as far as they could be resolved
     * @return its public representation
     */
    public DepartmentResponse toResponse(Department department, Department parent,
                                         Map<Long, String> namesByUserId) {
        DepartmentResponse response = new DepartmentResponse();
        response.setPublicId(department.getPublicId());
        response.setInstitutionId(department.getInstitutionId());
        response.setParentDepartmentPublicId(parent != null ? parent.getPublicId() : null);
        response.setParentDepartmentName(parent != null ? parent.getName() : null);
        response.setCode(department.getCode());
        response.setName(department.getName());
        response.setDescription(department.getDescription());
        response.setHeadVacant(department.getHodStaffId() == null);
        response.setEmail(department.getEmail());
        response.setPhone(department.getPhone());
        response.setEstablishedYear(department.getEstablishedYear());
        response.setStatus(department.getStatus());
        response.setRowVersion(department.getRowVersion());
        response.setCreator(department.getCreator());
        response.setCreatedTime(department.getCreatedTime());
        response.setLastModifier(department.getLastModifier());
        response.setModifiedTime(department.getModifiedTime());
        response.setCreatorName(nameOf(department.getCreator(), namesByUserId));
        response.setLastModifierName(nameOf(department.getLastModifier(), namesByUserId));
        return response;
    }

    /**
     * The same, for a page of rows.
     *
     * @param departments  the rows, in order
     * @param parentsById  the parents of those rows, keyed by database id; a row whose parent is
     *                     absent from the map comes back without parent details
     * @return their public representations, in the same order
     */
    public List<DepartmentResponse> toResponses(List<Department> departments,
                                                Map<Long, Department> parentsById) {
        return toResponses(departments, parentsById, Map.of());
    }

    /**
     * The same, for a page of rows, with names for the audit ids.
     *
     * @param departments   the rows, in order
     * @param parentsById   the parents of those rows, keyed by database id; a row whose parent is
     *                      absent from the map comes back without parent details
     * @param namesByUserId display names for the audit ids, as far as they could be resolved
     * @return their public representations, in the same order
     */
    public List<DepartmentResponse> toResponses(List<Department> departments,
                                                Map<Long, Department> parentsById,
                                                Map<Long, String> namesByUserId) {
        List<DepartmentResponse> responses = new ArrayList<>(departments.size());
        for (Department department : departments) {
            responses.add(toResponse(department, parentOf(department, parentsById), namesByUserId));
        }
        return responses;
    }

    /** The name behind an audit id, or null when it is missing or could not be resolved. */
    private String nameOf(Long userId, Map<Long, String> namesByUserId) {
        return userId == null ? null : namesByUserId.get(userId);
    }

    /** The parent of one row, or null when it has none or it was not loaded. */
    private Department parentOf(Department department, Map<Long, Department> parentsById) {
        Long parentId = department.getParentDepartmentId();
        return parentId == null ? null : parentsById.get(parentId);
    }
}
