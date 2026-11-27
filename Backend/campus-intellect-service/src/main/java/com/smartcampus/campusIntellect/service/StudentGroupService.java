package com.smartcampus.campusIntellect.service;

import java.util.List;

import com.smartcampus.campusIntellect.dto.CreateStudentGroupRequest;
import com.smartcampus.campusIntellect.dto.StudentGroupResponseDto;

public interface StudentGroupService {
    StudentGroupResponseDto createGroup(CreateStudentGroupRequest request);
    List<StudentGroupResponseDto> findAllByInstitutionId(Long institutionId);
    List<StudentGroupResponseDto> findAllByDepartmentId(Long departmentId);
    List<StudentGroupResponseDto> findAllBySubjectId(Long subjectId);
    List<StudentGroupResponseDto> findAllByClassId(Long classId);
    
    /**
     * Get all student groups by institution
     * @param institutionId the institution id
     * @return list of student groups
     */
    List<StudentGroupResponseDto> getAllGroups(Long institutionId);
    
    /**
     * Get student groups where a specific student is a member
     * @param studentId the student id
     * @return list of student groups
     */
    List<StudentGroupResponseDto> getGroupsByStudentId(Long studentId);
    
    /**
     * Get student group by id
     * @param id the group id
     * @return the student group
     */
    StudentGroupResponseDto getById(Long id);
    
    /**
     * Update student group
     * @param id the group id
     * @param request the update request
     * @return the updated group
     */
    StudentGroupResponseDto updateGroup(Long id, CreateStudentGroupRequest request);
    
    /**
     * Delete student group
     * @param id the group id
     */
    void deleteGroup(Long id);
    
    /**
     * Leave a student group
     * @param groupId the group id
     * @param studentId the student id
     */
    void leaveGroup(Long groupId, Long studentId);

    /**
     * Get all students for dropdown (for student group creation)
     * @param institutionId the institution id
     * @return list of students
     */
    List<com.smartcampus.campusIntellect.dto.StudentResponseDto> getAllStudents(Long institutionId);
}
