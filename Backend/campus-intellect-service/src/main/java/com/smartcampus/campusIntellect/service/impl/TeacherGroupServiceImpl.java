package com.smartcampus.campusIntellect.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.smartcampus.campusIntellect.dto.CreateTeacherGroupRequest;
import com.smartcampus.campusIntellect.dto.TeacherGroupResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherListResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherMemberDto;
import com.smartcampus.campusIntellect.enums.GroupStatus;
import com.smartcampus.campusIntellect.enums.TeacherStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.model.TeacherBusinessUnit;
import com.smartcampus.campusIntellect.model.TeacherGroup;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.TeacherBusinessUnitRepository;
import com.smartcampus.campusIntellect.repository.TeacherGroupRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.repository.UserRepository;
import com.smartcampus.campusIntellect.service.TeacherGroupService;
import com.smartcampus.campusIntellect.service.NotificationService;
import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.model.Notification;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.utils.DataFilteringUtils;

@Service
public class TeacherGroupServiceImpl implements TeacherGroupService {

    private static final Logger log = LoggerFactory.getLogger(TeacherGroupServiceImpl.class);

    @Autowired
    private TeacherGroupRepository teacherGroupRepository;

    @Autowired
    private TeacherBusinessUnitRepository teacherBusinessUnitRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private DataFilteringUtils dataFilteringUtils;

    @Override
    @Transactional
    public TeacherGroupResponseDto createGroup(CreateTeacherGroupRequest request) {
        // Validate institution
        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
            .orElseThrow(() -> new BusinessException("Institution not found with id: " + request.getInstitutionId()));

        // Validate creator user (User uses Long ID)
        User creator = userRepository.findById(request.getCreatorId())
            .orElseThrow(() -> new BusinessException("Creator user not found with id: " + request.getCreatorId()));

        // Find creator's teacher record (if HOD/PROFESSOR/TEACHER) or allow SUPER_ADMIN
        boolean isSuperAdmin = creator.getRoles().contains(User.Role.SUPER_ADMIN);
        Teacher creatorTeacher = teacherRepository.findByEmail(creator.getEmail()).orElse(null);
        if (creatorTeacher == null && !isSuperAdmin) {
            throw new BusinessException("Creator must be a teacher or super admin to create a teacher group");
        }

        // Validate all teachers exist
        List<Teacher> teachers = new ArrayList<>();
        // Auto-add creator as first member if not already in the list (only if creator is a teacher)
        if (creatorTeacher != null) {
            boolean creatorInList = request.getMemberIds().contains(creatorTeacher.getId());
            if (!creatorInList) {
                teachers.add(creatorTeacher);
            }
        }
        
        for (Long teacherId : request.getMemberIds()) {
            // Skip if creator is already in the list
            if (creatorTeacher != null && teacherId.equals(creatorTeacher.getId())) {
                continue;
            }
            // Use custom query method for Long IDs
            Teacher teacher = teacherRepository.findByLongId(teacherId)
                .orElseThrow(() -> new BusinessException("Teacher not found with id: " + teacherId));
            teachers.add(teacher);
        }

        // Set department if provided or if creator is department-level
        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findByLongId(request.getDepartmentId())
                .orElseThrow(() -> new BusinessException("Department not found with id: " + request.getDepartmentId()));
        } else if (creatorTeacher != null && creatorTeacher.getDepartment() != null) {
            // Auto-set department from creator if not provided
            department = creatorTeacher.getDepartment();
        }

        // Create TeacherGroup
        TeacherGroup group = new TeacherGroup();
        group.setGroupName(request.getGroupName());
        group.setDescription(request.getDescription());
        group.setInstitution(institution);
        group.setDepartment(department);
        group.setStatus(GroupStatus.ACTIVE);
        group.setMemberCount(teachers.size());
        group.setCreator(creator);
        
        // Save group first
        TeacherGroup savedGroup = teacherGroupRepository.save(group);

        // Create TeacherBusinessUnit entries for each member
        List<TeacherMemberDto> memberDtos = new ArrayList<>();
        for (int i = 0; i < teachers.size(); i++) {
            Teacher teacher = teachers.get(i);
            TeacherBusinessUnit businessUnit = new TeacherBusinessUnit();
            businessUnit.setTeacher(teacher);
            businessUnit.setTeacherGroup(savedGroup);
            // Creator is always the owner (first in list) - only if creator is a teacher
            boolean isOwner = creatorTeacher != null && teacher.getId().equals(creatorTeacher.getId());
            businessUnit.setIsOwner(isOwner);
            
            teacherBusinessUnitRepository.save(businessUnit);

            // Build member DTO
            TeacherMemberDto memberDto = new TeacherMemberDto();
            memberDto.setId(businessUnit.getId());
            memberDto.setTeacherId(teacher.getId());
            memberDto.setTeacherName(teacher.getFirstName() + " " + teacher.getLastName());
            memberDto.setEmail(teacher.getEmail());
            memberDto.setDepartment(teacher.getDepartment() != null ? teacher.getDepartment().getName() : null);
            memberDto.setIsOwner(isOwner);
            memberDtos.add(memberDto);
        }

        // Send notifications to all participants
        sendGroupCreationNotifications(savedGroup, teachers, institution, creator);

        // Build response
        TeacherGroupResponseDto response = new TeacherGroupResponseDto();
        response.setId(savedGroup.getId());
        response.setGroupName(savedGroup.getGroupName());
        response.setDescription(savedGroup.getDescription());
        response.setStatus(savedGroup.getStatus().name());
        response.setMemberCount(savedGroup.getMemberCount());
        response.setCreatorId(request.getCreatorId());
        response.setMembers(memberDtos);

        return response;
    }

    private void sendGroupCreationNotifications(TeacherGroup group, List<Teacher> teachers, Institution institution, User creator) {
        String title = "New Teacher Group Created: " + group.getGroupName();
        String message = "You have been added to the teacher group \"" + group.getGroupName() + "\". " +
                (group.getDescription() != null && !group.getDescription().isEmpty() 
                    ? "Description: " + group.getDescription() 
                    : "");

        for (Teacher teacher : teachers) {
            try {
                // Find user by email
                User user = userRepository.findByEmail(teacher.getEmail()).orElse(null);
                if (user != null) {
                    NotificationRequestDto notificationRequest = new NotificationRequestDto();
                    notificationRequest.setTitle(title);
                    notificationRequest.setMessage(message);
                    notificationRequest.setType(Notification.NotificationType.PROFESSOR);
                    notificationRequest.setInstitutionId(institution.getId());
                    notificationRequest.setUserId(user.getId());
                    notificationRequest.setActionUrl("/groups-list?type=TEACHER");
                    
                    notificationService.create(notificationRequest);
                }
            } catch (Exception e) {
                // Log error but don't fail group creation if notification fails
                log.error("Failed to send notification to teacher {}: {}", teacher.getEmail(), e.getMessage());
            }
        }
    }

    @Override
    public List<TeacherListResponseDto> getAllTeachers(Long institutionId) {
        // Get all teachers for the institution using custom query
        List<Teacher> teachers = teacherRepository.findAllByInstitutionId(institutionId);

        return teachers.stream().map(teacher -> {
            TeacherListResponseDto dto = new TeacherListResponseDto();
            dto.setId(teacher.getId());
            dto.setTeacherId(teacher.getTeacherId());
            dto.setFirstName(teacher.getFirstName());
            dto.setLastName(teacher.getLastName());
            dto.setMiddleName(teacher.getMiddleName());
            dto.setEmail(teacher.getEmail());
            dto.setDepartment(teacher.getDepartment() != null ? teacher.getDepartment().getId().toString() : null);
            dto.setDepartmentName(teacher.getDepartment() != null ? teacher.getDepartment().getName() : null);
            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    public List<TeacherGroupResponseDto> getAllGroups(Long institutionId) {
        List<TeacherGroup> groups;
        
        // Apply automatic filtering based on user's level
        Long filterInstitutionId = dataFilteringUtils.getFilterInstitutionId();
        Long filterDepartmentId = dataFilteringUtils.getFilterDepartmentId();
        
        // If user is department-level, filter by department
        if (filterDepartmentId != null) {
            if (filterInstitutionId != null) {
                groups = teacherGroupRepository.findAllByInstitutionIdAndDepartmentId(filterInstitutionId, filterDepartmentId);
            } else {
                groups = teacherGroupRepository.findAllByDepartmentId(filterDepartmentId);
            }
        } else if (filterInstitutionId != null) {
            // Filter by institution only
            groups = teacherGroupRepository.findAllByInstitutionId(filterInstitutionId);
        } else {
            // Super admin or no filter - use provided institutionId
            groups = teacherGroupRepository.findAllByInstitutionId(institutionId);
        }
        
        return groups.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public TeacherGroupResponseDto getById(Long id) {
        TeacherGroup group = teacherGroupRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Teacher group not found with id: " + id));
        return mapToResponseDto(group);
    }

    @Override
    @Transactional
    public TeacherGroupResponseDto updateGroup(Long id, CreateTeacherGroupRequest request) {
        TeacherGroup group = teacherGroupRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Teacher group not found with id: " + id));

        group.setGroupName(request.getGroupName());
        group.setDescription(request.getDescription());

        List<Teacher> teachers = new ArrayList<>();
        for (Long teacherId : request.getMemberIds()) {
            Teacher teacher = teacherRepository.findByLongId(teacherId)
                .orElseThrow(() -> new BusinessException("Teacher not found with id: " + teacherId));
            teachers.add(teacher);
        }

        List<TeacherBusinessUnit> existingMembers = teacherBusinessUnitRepository.findAllByGroupId(id);
        teacherBusinessUnitRepository.deleteAll(existingMembers);

        List<TeacherMemberDto> memberDtos = new ArrayList<>();
        for (int i = 0; i < teachers.size(); i++) {
            Teacher teacher = teachers.get(i);
            TeacherBusinessUnit businessUnit = new TeacherBusinessUnit();
            businessUnit.setTeacher(teacher);
            businessUnit.setTeacherGroup(group);
            businessUnit.setIsOwner(i == 0);
            teacherBusinessUnitRepository.save(businessUnit);

            TeacherMemberDto memberDto = new TeacherMemberDto();
            memberDto.setId(businessUnit.getId());
            memberDto.setTeacherId(teacher.getId());
            memberDto.setTeacherName(teacher.getFirstName() + " " + teacher.getLastName());
            memberDto.setEmail(teacher.getEmail());
            memberDto.setDepartment(teacher.getDepartment() != null ? teacher.getDepartment().getName() : null);
            memberDto.setIsOwner(i == 0);
            memberDtos.add(memberDto);
        }

        group.setMemberCount(teachers.size());
        TeacherGroup savedGroup = teacherGroupRepository.save(group);

        TeacherGroupResponseDto response = mapToResponseDto(savedGroup);
        response.setMembers(memberDtos);
        return response;
    }

    @Override
    @Transactional
    public void deleteGroup(Long id) {
        TeacherGroup group = teacherGroupRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Teacher group not found with id: " + id));
        
        List<TeacherBusinessUnit> members = teacherBusinessUnitRepository.findAllByGroupId(id);
        teacherBusinessUnitRepository.deleteAll(members);
        teacherGroupRepository.delete(group);
    }

    private TeacherGroupResponseDto mapToResponseDto(TeacherGroup group) {
        TeacherGroupResponseDto dto = new TeacherGroupResponseDto();
        dto.setId(group.getId());
        dto.setGroupName(group.getGroupName());
        dto.setDescription(group.getDescription());
        dto.setStatus(group.getStatus().name());
        dto.setMemberCount(group.getMemberCount());
        dto.setCreatedTime(group.getCreatedTime());
        if (group.getCreator() != null) {
            dto.setCreatorId(group.getCreator().getId());
        }
        if (group.getDepartment() != null) {
            dto.setDepartmentId(group.getDepartment().getId());
            dto.setDepartmentName(group.getDepartment().getName());
        }

        List<TeacherBusinessUnit> members = teacherBusinessUnitRepository.findAllByGroupId(group.getId());
        List<TeacherMemberDto> memberDtos = members.stream().map(member -> {
            TeacherMemberDto memberDto = new TeacherMemberDto();
            memberDto.setId(member.getId());
            memberDto.setTeacherId(member.getTeacher().getId());
            memberDto.setTeacherName(member.getTeacher().getFirstName() + " " + member.getTeacher().getLastName());
            memberDto.setEmail(member.getTeacher().getEmail());
            memberDto.setDepartment(member.getTeacher().getDepartment() != null ? member.getTeacher().getDepartment().getName() : null);
            memberDto.setIsOwner(member.getIsOwner());
            return memberDto;
        }).collect(Collectors.toList());
        dto.setMembers(memberDtos);

        // Calculate active and inactive teacher counts
        long activeCount = members.stream()
            .filter(member -> member.getTeacher().getStatus() != null && 
                    member.getTeacher().getStatus() == TeacherStatus.ACTIVE)
            .count();
        long inactiveCount = members.stream()
            .filter(member -> member.getTeacher().getStatus() != null && 
                    member.getTeacher().getStatus() != TeacherStatus.ACTIVE)
            .count();
        
        dto.setActiveTeacherCount((int) activeCount);
        dto.setInactiveTeacherCount((int) inactiveCount);

        return dto;
    }
}

