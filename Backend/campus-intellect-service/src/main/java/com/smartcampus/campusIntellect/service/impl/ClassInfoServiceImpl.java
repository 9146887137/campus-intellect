package com.smartcampus.campusIntellect.service.impl;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.dto.ClassInfoRequestDto;
import com.smartcampus.campusIntellect.dto.ClassInfoResponseDto;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.ClassInfo;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.repository.ClassInfoRepository;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.service.ClassInfoService;

@Service
public class ClassInfoServiceImpl implements ClassInfoService {

    @Autowired
    private ClassInfoRepository classInfoRepository;
    
    @Autowired
    private InstitutionRepository institutionRepository;
    
    @Autowired
    private DepartmentRepository departmentRepository;
    
    @Autowired
    private TeacherRepository teacherRepository;

    @Override
    public List<ClassInfoResponseDto> findAllByInstitutionId(Long institutionId) {
        List<ClassInfo> classes = classInfoRepository.findAllByInstitutionId(institutionId);
        return classes.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    public List<ClassInfoResponseDto> findAllByDepartmentId(Long departmentId) {
        List<ClassInfo> classes = classInfoRepository.findAllByDepartmentId(departmentId);
        return classes.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ClassInfoResponseDto create(ClassInfoRequestDto request) {
        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
            .orElseThrow(() -> new BusinessException("Institution not found with ID: " + request.getInstitutionId()));
        
        Department department = departmentRepository.findByLongId(request.getDepartmentId())
            .orElseThrow(() -> new BusinessException("Department not found with ID: " + request.getDepartmentId()));
        
        // Verify department belongs to institution
        if (!department.getInstitution().getId().equals(institution.getId())) {
            throw new BusinessException("Department does not belong to the specified institution");
        }
        
        ClassInfo classInfo = new ClassInfo();
        classInfo.setInstitution(institution);
        classInfo.setDepartment(department);
        classInfo.setClassName(request.getClassName());
        classInfo.setAcademicYear(request.getAcademicYear());
        classInfo.setSection(request.getSection());
        classInfo.setClassType(request.getClassType());
        classInfo.setDescription(request.getDescription());
        classInfo.setMaxStudents(request.getMaxStudents());
        classInfo.setUniqueId(UUID.randomUUID().toString());
        
        // Assign class teacher if provided
        if (request.getClassTeacherId() != null) {
            Teacher classTeacher = teacherRepository.findByLongId(request.getClassTeacherId())
                .orElseThrow(() -> new BusinessException("Teacher not found with ID: " + request.getClassTeacherId()));
            
            // Verify teacher belongs to same institution and department
            if (!classTeacher.getInstitution().getId().equals(institution.getId())) {
                throw new BusinessException("Class teacher must belong to the same institution");
            }
            if (classTeacher.getDepartment() == null || !classTeacher.getDepartment().getId().equals(department.getId())) {
                throw new BusinessException("Class teacher must belong to the same department");
            }
            
            // Check if teacher is already assigned as class teacher to another class
            List<ClassInfo> existingClasses = classInfoRepository.findAllByClassTeacherId(request.getClassTeacherId());
            if (!existingClasses.isEmpty()) {
                throw new BusinessException("This teacher is already assigned as class teacher to another class. A teacher can only be class teacher of one class at a time.");
            }
            
            classInfo.setClassTeacher(classTeacher);
        }
        
        classInfo = classInfoRepository.save(classInfo);
        return mapToDto(classInfo);
    }
    
    @Override
    @Transactional
    public ClassInfoResponseDto update(Long classId, ClassInfoRequestDto request) {
        ClassInfo classInfo = classInfoRepository.findByLongId(classId)
            .orElseThrow(() -> new BusinessException("Class not found with ID: " + classId));
        
        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
            .orElseThrow(() -> new BusinessException("Institution not found with ID: " + request.getInstitutionId()));
        
        Department department = departmentRepository.findByLongId(request.getDepartmentId())
            .orElseThrow(() -> new BusinessException("Department not found with ID: " + request.getDepartmentId()));
        
        classInfo.setInstitution(institution);
        classInfo.setDepartment(department);
        classInfo.setClassName(request.getClassName());
        classInfo.setAcademicYear(request.getAcademicYear());
        classInfo.setSection(request.getSection());
        classInfo.setClassType(request.getClassType());
        classInfo.setDescription(request.getDescription());
        classInfo.setMaxStudents(request.getMaxStudents());
        
        // Update class teacher if provided
        if (request.getClassTeacherId() != null) {
            Teacher classTeacher = teacherRepository.findByLongId(request.getClassTeacherId())
                .orElseThrow(() -> new BusinessException("Teacher not found with ID: " + request.getClassTeacherId()));
            
            if (!classTeacher.getInstitution().getId().equals(institution.getId())) {
                throw new BusinessException("Class teacher must belong to the same institution");
            }
            if (classTeacher.getDepartment() == null || !classTeacher.getDepartment().getId().equals(department.getId())) {
                throw new BusinessException("Class teacher must belong to the same department");
            }
            
            // Check if teacher is already assigned as class teacher to another class (excluding current class)
            List<ClassInfo> existingClasses = classInfoRepository.findAllByClassTeacherId(request.getClassTeacherId());
            if (!existingClasses.isEmpty()) {
                // Filter out the current class being updated
                List<ClassInfo> otherClasses = existingClasses.stream()
                    .filter(c -> !c.getId().equals(classId))
                    .collect(Collectors.toList());
                
                if (!otherClasses.isEmpty()) {
                    throw new BusinessException("This teacher is already assigned as class teacher to another class. A teacher can only be class teacher of one class at a time.");
                }
            }
            
            classInfo.setClassTeacher(classTeacher);
        } else {
            classInfo.setClassTeacher(null);
        }
        
        classInfo = classInfoRepository.save(classInfo);
        return mapToDto(classInfo);
    }
    
    @Override
    public ClassInfoResponseDto findById(Long classId) {
        ClassInfo classInfo = classInfoRepository.findByLongId(classId)
            .orElseThrow(() -> new BusinessException("Class not found with ID: " + classId));
        return mapToDto(classInfo);
    }
    
    @Override
    @Transactional
    public void delete(Long classId) {
        ClassInfo classInfo = classInfoRepository.findByLongId(classId)
            .orElseThrow(() -> new BusinessException("Class not found with ID: " + classId));
        classInfoRepository.delete(classInfo);
    }
    
    private ClassInfoResponseDto mapToDto(ClassInfo classInfo) {
        ClassInfoResponseDto dto = new ClassInfoResponseDto();
        dto.setId(classInfo.getId());
        dto.setUniqueId(classInfo.getUniqueId());
        if (classInfo.getInstitution() != null) {
            dto.setInstitutionId(classInfo.getInstitution().getId());
            dto.setInstitutionName(classInfo.getInstitution().getName());
        }
        if (classInfo.getDepartment() != null) {
            dto.setDepartmentId(classInfo.getDepartment().getId());
            dto.setDepartmentName(classInfo.getDepartment().getName());
        }
        dto.setClassName(classInfo.getClassName());
        dto.setAcademicYear(classInfo.getAcademicYear());
        dto.setSection(classInfo.getSection());
        dto.setClassType(classInfo.getClassType());
        dto.setDescription(classInfo.getDescription());
        dto.setMaxStudents(classInfo.getMaxStudents());
        if (classInfo.getClassTeacher() != null) {
            dto.setClassTeacherId(classInfo.getClassTeacher().getId());
            dto.setClassTeacherName(
                classInfo.getClassTeacher().getFirstName() + " " + 
                classInfo.getClassTeacher().getLastName());
        }
        return dto;
    }

    @Override
    public void unassignDepartmentFromAllClasses(Long departmentId, List<ClassInfo> classes) {
        if(classes == null || classes.isEmpty()){
            throw new BusinessException("Classes list cannot be null or empty");
        }
        classes.forEach(classInfo -> {
            classInfo.setDepartment(null);
        });
        classInfoRepository.saveAll(classes);
    }
}
