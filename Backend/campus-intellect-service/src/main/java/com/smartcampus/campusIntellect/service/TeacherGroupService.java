package com.smartcampus.campusIntellect.service;

import java.util.List;

import com.smartcampus.campusIntellect.dto.CreateTeacherGroupRequest;
import com.smartcampus.campusIntellect.dto.TeacherGroupResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherListResponseDto;

public interface TeacherGroupService {
    
    /**
     * Create a new teacher group
     * @param request the create group request
     * @return the created group response
     */
    TeacherGroupResponseDto createGroup(CreateTeacherGroupRequest request);
    
    /**
     * Get list of all teachers for dropdown (with email and department)
     * @param institutionId the institution id
     * @return list of teachers
     */
    List<TeacherListResponseDto> getAllTeachers(Long institutionId);
    
    /**
     * Get all teacher groups by institution
     * @param institutionId the institution id
     * @return list of teacher groups
     */
    List<TeacherGroupResponseDto> getAllGroups(Long institutionId);
    
    /**
     * Get teacher group by id
     * @param id the group id
     * @return the teacher group
     */
    TeacherGroupResponseDto getById(Long id);
    
    /**
     * Update teacher group
     * @param id the group id
     * @param request the update request
     * @return the updated group
     */
    TeacherGroupResponseDto updateGroup(Long id, CreateTeacherGroupRequest request);
    
    /**
     * Delete teacher group
     * @param id the group id
     */
    void deleteGroup(Long id);
}

