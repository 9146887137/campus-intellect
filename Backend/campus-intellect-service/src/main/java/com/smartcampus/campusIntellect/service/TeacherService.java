package com.smartcampus.campusIntellect.service;

import java.util.List;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.service.generic.GenericService;

public interface TeacherService extends GenericService<Long,Teacher>{
    
    Object create(Teacher teacher,Boolean fromDept);

    List<Teacher> findAllByInstitutionId(Long deptId);
    
    List<Teacher> findAllByDepartmentId(Long departmentId);

    /**
     * Teachers available for department assignment: unassigned or already in the given department.
     * Excludes teachers assigned to other departments.
     * @param institutionId institution id
     * @param departmentId when null, returns only unassigned teachers; when set, returns unassigned + teachers in this department
     */
    List<Teacher> findAvailableForDepartmentAssignment(Long institutionId, Long departmentId);
    
    Teacher assignTeacherToDepartment(Long teacherId, Long departmentId);
    
    Teacher setHOD(Long teacherId, Long departmentId);

    void unassignTeacherFromDepartment(Long departmentId,List<Teacher> teachers);

}
