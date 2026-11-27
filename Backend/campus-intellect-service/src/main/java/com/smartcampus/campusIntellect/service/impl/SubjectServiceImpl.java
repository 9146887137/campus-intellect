package com.smartcampus.campusIntellect.service.impl;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.dto.SubjectRequestDto;
import com.smartcampus.campusIntellect.dto.SubjectResponseDto;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.ClassInfo;
import com.smartcampus.campusIntellect.model.Subject;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.repository.ClassInfoRepository;
import com.smartcampus.campusIntellect.repository.SubjectRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.service.SubjectService;

@Service
public class SubjectServiceImpl implements SubjectService {

    @Autowired
    private SubjectRepository subjectRepository;
    
    @Autowired
    private ClassInfoRepository classInfoRepository;
    
    @Autowired
    private TeacherRepository teacherRepository;

    @Override
    @Transactional
    public SubjectResponseDto create(SubjectRequestDto request) {
        ClassInfo classInfo = classInfoRepository.findByLongId(request.getClassId())
            .orElseThrow(() -> new BusinessException("Class not found with ID: " + request.getClassId()));
        
        Subject subject = new Subject();
        subject.setClassInfo(classInfo);
        subject.setSubjectName(request.getSubjectName());
        subject.setSubjectCode(request.getSubjectCode());
        subject.setAcademicType(request.getAcademicType());
        subject.setDescription(request.getDescription());
        subject.setCredits(request.getCredits());
        subject.setMaxMarks(request.getMaxMarks());
        subject.setUniqueId(UUID.randomUUID().toString());
        
        // Assign subject teacher if provided
        if (request.getSubjectTeacherId() != null) {
            Teacher subjectTeacher = teacherRepository.findByLongId(request.getSubjectTeacherId())
                .orElseThrow(() -> new BusinessException("Teacher not found with ID: " + request.getSubjectTeacherId()));
            
            // Verify teacher belongs to same institution and department as class
            if (!subjectTeacher.getInstitution().getId().equals(classInfo.getInstitution().getId())) {
                throw new BusinessException("Subject teacher must belong to the same institution");
            }
            if (classInfo.getDepartment() != null && 
                (subjectTeacher.getDepartment() == null || 
                 !subjectTeacher.getDepartment().getId().equals(classInfo.getDepartment().getId()))) {
                throw new BusinessException("Subject teacher must belong to the same department as the class");
            }
            
            subject.setSubjectTeacher(subjectTeacher);
        }
        
        subject = subjectRepository.save(subject);
        return mapToDto(subject);
    }

    @Override
    @Transactional
    public SubjectResponseDto update(Long subjectId, SubjectRequestDto request) {
        Subject subject = subjectRepository.findById(subjectId)
            .orElseThrow(() -> new BusinessException("Subject not found with ID: " + subjectId));
        
        ClassInfo classInfo = classInfoRepository.findByLongId(request.getClassId())
            .orElseThrow(() -> new BusinessException("Class not found with ID: " + request.getClassId()));
        
        subject.setClassInfo(classInfo);
        subject.setSubjectName(request.getSubjectName());
        subject.setSubjectCode(request.getSubjectCode());
        subject.setAcademicType(request.getAcademicType());
        subject.setDescription(request.getDescription());
        subject.setCredits(request.getCredits());
        subject.setMaxMarks(request.getMaxMarks());
        
        // Update subject teacher if provided
        if (request.getSubjectTeacherId() != null) {
            Teacher subjectTeacher = teacherRepository.findByLongId(request.getSubjectTeacherId())
                .orElseThrow(() -> new BusinessException("Teacher not found with ID: " + request.getSubjectTeacherId()));
            
            if (!subjectTeacher.getInstitution().getId().equals(classInfo.getInstitution().getId())) {
                throw new BusinessException("Subject teacher must belong to the same institution");
            }
            if (classInfo.getDepartment() != null && 
                (subjectTeacher.getDepartment() == null || 
                 !subjectTeacher.getDepartment().getId().equals(classInfo.getDepartment().getId()))) {
                throw new BusinessException("Subject teacher must belong to the same department as the class");
            }
            
            subject.setSubjectTeacher(subjectTeacher);
        } else {
            subject.setSubjectTeacher(null);
        }
        
        subject = subjectRepository.save(subject);
        return mapToDto(subject);
    }

    @Override
    public SubjectResponseDto findById(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
            .orElseThrow(() -> new BusinessException("Subject not found with ID: " + subjectId));
        return mapToDto(subject);
    }

    @Override
    public List<SubjectResponseDto> findAllByClassId(Long classId) {
        List<Subject> subjects = subjectRepository.findAllByClassId(classId);
        return subjects.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void delete(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
            .orElseThrow(() -> new BusinessException("Subject not found with ID: " + subjectId));
        subjectRepository.delete(subject);
    }

    private SubjectResponseDto mapToDto(Subject subject) {
        SubjectResponseDto dto = new SubjectResponseDto();
        dto.setId(subject.getId());
        dto.setUniqueId(subject.getUniqueId());
        if (subject.getClassInfo() != null) {
            dto.setClassId(subject.getClassInfo().getId());
            dto.setClassName(subject.getClassInfo().getClassName());
        }
        dto.setSubjectName(subject.getSubjectName());
        dto.setSubjectCode(subject.getSubjectCode());
        dto.setAcademicType(subject.getAcademicType());
        dto.setDescription(subject.getDescription());
        dto.setCredits(subject.getCredits());
        dto.setMaxMarks(subject.getMaxMarks());
        if (subject.getSubjectTeacher() != null) {
            dto.setSubjectTeacherId(subject.getSubjectTeacher().getId());
            dto.setSubjectTeacherName(
                subject.getSubjectTeacher().getFirstName() + " " + 
                subject.getSubjectTeacher().getLastName());
        }
        return dto;
    }
}
