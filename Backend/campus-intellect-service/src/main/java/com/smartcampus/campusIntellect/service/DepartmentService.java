package com.smartcampus.campusIntellect.service;
import java.util.List;
import java.util.Optional;

import org.springframework.web.multipart.MultipartFile;

import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.service.generic.GenericService;
import com.smartcampus.campusIntellect.dto.DepartmentUpdateWrapper;


public interface DepartmentService extends GenericService<Integer,Department>{
    
    String importDepartments(MultipartFile file,String uniqueId);

    byte[] exportDepartment(String uniqueId);

    List<Department> findAllDepartmentsByInstitute(String uniqueId);

    List<Department> findAllByInstitutionId(Long institutionId);

    Department findByUniqueId(String uniqueId);

    Department update(DepartmentUpdateWrapper wrapper);
    
    Optional<Department> findByLongId(Long id);
    
    Department assignTeachersToDepartment(Long departmentId, java.util.List<Long> teacherIds, Long hodId);
    
    List<Teacher> getDepartmentTeachers(Long departmentId);
    
    String generateDepartmentCode(String departmentName, Long institutionId);
    
    Department createWithDetails(com.smartcampus.campusIntellect.dto.CreateDepartmentRequestDto request);
    
    void deleteDepartmentByUniqueId(String uniqueId);
}

