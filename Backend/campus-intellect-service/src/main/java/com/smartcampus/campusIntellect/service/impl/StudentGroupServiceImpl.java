package com.smartcampus.campusIntellect.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.smartcampus.campusIntellect.dto.CreateStudentGroupRequest;
import com.smartcampus.campusIntellect.dto.StudentGroupResponseDto;
import com.smartcampus.campusIntellect.dto.StudentMemberDto;
import com.smartcampus.campusIntellect.enums.GroupStatus;
import com.smartcampus.campusIntellect.enums.StudentStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.ClassInfo;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.StudentBusinessUnit;
import com.smartcampus.campusIntellect.model.StudentGroup;
import com.smartcampus.campusIntellect.model.Subject;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.ClassInfoRepository;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.repository.StudentBusinessUnitRepository;
import com.smartcampus.campusIntellect.repository.StudentGroupRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.repository.SubjectRepository;
import com.smartcampus.campusIntellect.repository.UserRepository;
import com.smartcampus.campusIntellect.service.StudentGroupService;
import com.smartcampus.campusIntellect.service.NotificationService;
import com.smartcampus.campusIntellect.service.StudentService;
import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.dto.StudentResponseDto;
import com.smartcampus.campusIntellect.model.Notification;

@Service
public class StudentGroupServiceImpl implements StudentGroupService {

    private static final Logger log = LoggerFactory.getLogger(StudentGroupServiceImpl.class);

    @Autowired
    private StudentGroupRepository studentGroupRepository;

    @Autowired
    private StudentBusinessUnitRepository studentBusinessUnitRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private ClassInfoRepository classInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private TeacherRepository teacherRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public StudentGroupResponseDto createGroup(CreateStudentGroupRequest request) {
        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
            .orElseThrow(() -> new BusinessException("Institution not found with id: " + request.getInstitutionId()));

        User creator = userRepository.findById(request.getCreatorId())
            .orElseThrow(() -> new BusinessException("Creator user not found with id: " + request.getCreatorId()));

        // Verify creator is a teacher or SUPER_ADMIN (SUPER_ADMIN can create any group)
        boolean isSuperAdmin = creator.getRoles().contains(User.Role.SUPER_ADMIN);
        Teacher creatorTeacher = teacherRepository.findByEmail(creator.getEmail()).orElse(null);
        if (creatorTeacher == null && !isSuperAdmin) {
            throw new BusinessException("Only teachers or super admins can create student groups");
        }

        List<Student> students = new ArrayList<>();
        for (Long studentId : request.getMemberIds()) {
            Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));
            students.add(student);
        }

        StudentGroup group = new StudentGroup();
        group.setGroupName(request.getGroupName());
        group.setDescription(request.getDescription());
        group.setInstitution(institution);
        group.setStatus(GroupStatus.ACTIVE);
        group.setMemberCount(students.size());
        group.setCreator(creator);

        if (request.getDepartmentId() != null) {
            Department department = departmentRepository.findByLongId(request.getDepartmentId())
                .orElseThrow(() -> new BusinessException("Department not found with id: " + request.getDepartmentId()));
            group.setDepartment(department);
        }

        if (request.getSubjectId() != null) {
            Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new BusinessException("Subject not found with id: " + request.getSubjectId()));
            group.setSubject(subject);
        }

        if (request.getClassId() != null) {
            ClassInfo classInfo = classInfoRepository.findByLongId(request.getClassId())
                .orElseThrow(() -> new BusinessException("Class not found with id: " + request.getClassId()));
            group.setClassInfo(classInfo);
        }

        StudentGroup savedGroup = studentGroupRepository.save(group);

        List<StudentMemberDto> memberDtos = new ArrayList<>();
        // Students are participants, creator (teacher) is the owner but not a student member
        // Only students are added as members
        for (Student student : students) {
            StudentBusinessUnit businessUnit = new StudentBusinessUnit();
            businessUnit.setStudent(student);
            businessUnit.setStudentGroup(savedGroup);
            businessUnit.setIsOwner(false); // Students are never owners
            businessUnit.setCreator(creator);

            studentBusinessUnitRepository.save(businessUnit);

            StudentMemberDto memberDto = new StudentMemberDto();
            memberDto.setId(businessUnit.getId());
            memberDto.setStudentId(student.getId());
            memberDto.setStudentName(student.getFirstName() + " " + student.getLastName());
            memberDto.setEmail(student.getEmail());
            memberDto.setStudentIdCode(student.getStudentId());
            memberDto.setIsOwner(false);
            memberDtos.add(memberDto);
        }

        StudentGroupResponseDto response = new StudentGroupResponseDto();
        response.setId(savedGroup.getId());
        response.setGroupName(savedGroup.getGroupName());
        response.setDescription(savedGroup.getDescription());
        response.setStatus(savedGroup.getStatus().name());
        response.setMemberCount(savedGroup.getMemberCount());
        response.setCreatorId(creator.getId());
        response.setInstitutionId(institution.getId());
        if (savedGroup.getDepartment() != null) {
            response.setDepartmentId(savedGroup.getDepartment().getId());
            response.setDepartmentName(savedGroup.getDepartment().getName());
        }
        if (savedGroup.getSubject() != null) {
            response.setSubjectId(savedGroup.getSubject().getId());
            response.setSubjectName(savedGroup.getSubject().getSubjectName());
        }
        if (savedGroup.getClassInfo() != null) {
            response.setClassId(savedGroup.getClassInfo().getId());
            response.setClassName(savedGroup.getClassInfo().getClassName());
        }
        response.setMembers(memberDtos);

        // Send notifications to all participants
        sendGroupCreationNotifications(savedGroup, students, institution, creator);

        return response;
    }

    private void sendGroupCreationNotifications(StudentGroup group, List<Student> students, Institution institution, User creator) {
        String title = "New Student Group Created: " + group.getGroupName();
        String message = "You have been added to the student group \"" + group.getGroupName() + "\". " +
                (group.getDescription() != null && !group.getDescription().isEmpty() 
                    ? "Description: " + group.getDescription() 
                    : "");

        for (Student student : students) {
            try {
                // Find user by email
                User user = student.getEmail() != null 
                    ? userRepository.findByEmail(student.getEmail()).orElse(null)
                    : null;
                if (user != null) {
                    NotificationRequestDto notificationRequest = new NotificationRequestDto();
                    notificationRequest.setTitle(title);
                    notificationRequest.setMessage(message);
                    notificationRequest.setType(Notification.NotificationType.STUDENT);
                    notificationRequest.setInstitutionId(institution.getId());
                    notificationRequest.setUserId(user.getId());
                    notificationRequest.setActionUrl("/groups-list?type=STUDENT");
                    
                    notificationService.create(notificationRequest);
                }
            } catch (Exception e) {
                // Log error but don't fail group creation if notification fails
                log.error("Failed to send notification to student {}: {}", student.getEmail(), e.getMessage());
            }
        }
    }

    @Override
    public List<StudentGroupResponseDto> findAllByInstitutionId(Long institutionId) {
        List<StudentGroup> groups = studentGroupRepository.findAllByInstitutionId(institutionId);
        return groups.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentGroupResponseDto> findAllByDepartmentId(Long departmentId) {
        List<StudentGroup> groups = studentGroupRepository.findAllByDepartmentId(departmentId);
        return groups.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentGroupResponseDto> findAllBySubjectId(Long subjectId) {
        List<StudentGroup> groups = studentGroupRepository.findAllBySubjectId(subjectId);
        return groups.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentGroupResponseDto> findAllByClassId(Long classId) {
        List<StudentGroup> groups = studentGroupRepository.findAllByClassId(classId);
        return groups.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentGroupResponseDto> getAllGroups(Long institutionId) {
        List<StudentGroup> groups = studentGroupRepository.findAllByInstitutionId(institutionId);
        return groups.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentGroupResponseDto> getGroupsByStudentId(Long studentId) {
        List<StudentGroup> groups = studentGroupRepository.findAllByStudentId(studentId);
        return groups.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public StudentGroupResponseDto getById(Long id) {
        StudentGroup group = studentGroupRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Student group not found with id: " + id));
        return mapToResponseDto(group);
    }

    @Override
    @Transactional
    public StudentGroupResponseDto updateGroup(Long id, CreateStudentGroupRequest request) {
        StudentGroup group = studentGroupRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Student group not found with id: " + id));

        group.setGroupName(request.getGroupName());
        group.setDescription(request.getDescription());

        // Remove duplicates from member IDs
        List<Long> uniqueMemberIds = request.getMemberIds().stream()
            .distinct()
            .collect(Collectors.toList());

        List<Student> students = new ArrayList<>();
        for (Long studentId : uniqueMemberIds) {
            Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));
            students.add(student);
        }

        // Get existing members
        List<StudentBusinessUnit> existingMembers = studentBusinessUnitRepository.findAllByGroupId(id);
        
        // Create sets for efficient lookup
        Set<Long> existingStudentIds = existingMembers.stream()
            .map(m -> m.getStudent().getId())
            .collect(Collectors.toSet());
        
        Set<Long> newStudentIds = uniqueMemberIds.stream()
            .collect(Collectors.toSet());

        // Find members to remove (exist in DB but not in new list)
        List<StudentBusinessUnit> membersToRemove = existingMembers.stream()
            .filter(m -> !newStudentIds.contains(m.getStudent().getId()))
            .collect(Collectors.toList());

        // Find students to add (in new list but not in DB)
        List<Long> studentsToAdd = newStudentIds.stream()
            .filter(studentId -> !existingStudentIds.contains(studentId))
            .collect(Collectors.toList());

        // Remove members that are no longer in the group
        if (!membersToRemove.isEmpty()) {
            // Initialize and clear the members collection from the group entity to avoid shared reference issues
            if (group.getMembers() != null) {
                // Remove each member from the collection to properly manage the bidirectional relationship
                group.getMembers().removeAll(membersToRemove);
            }
            // Delete the members from database
            for (StudentBusinessUnit member : membersToRemove) {
                studentBusinessUnitRepository.delete(member);
            }
            studentBusinessUnitRepository.flush(); // Flush to ensure deletion is committed
        }

        User creator = userRepository.findById(request.getCreatorId())
            .orElseThrow(() -> new BusinessException("Creator user not found with id: " + request.getCreatorId()));

        // Add new members and build response DTOs
        List<StudentMemberDto> memberDtos = new ArrayList<>();
        
        // First, add new members to the database
        for (Long studentId : studentsToAdd) {
            Student student = students.stream()
                .filter(s -> s.getId().equals(studentId))
                .findFirst()
                .orElse(null);
            
            if (student != null) {
                StudentBusinessUnit businessUnit = new StudentBusinessUnit();
                businessUnit.setStudent(student);
                businessUnit.setStudentGroup(group);
                businessUnit.setIsOwner(false); // Students are never owners
                businessUnit.setCreator(creator);
                studentBusinessUnitRepository.save(businessUnit);
            }
        }
        
        // Flush to ensure all inserts are committed before querying
        studentBusinessUnitRepository.flush();
        
        // Now get all current members (including newly added ones) and build DTOs
        List<StudentBusinessUnit> allCurrentMembers = studentBusinessUnitRepository.findAllByGroupId(id);
        for (StudentBusinessUnit businessUnit : allCurrentMembers) {
            Student student = businessUnit.getStudent();
            StudentMemberDto memberDto = new StudentMemberDto();
            memberDto.setId(businessUnit.getId());
            memberDto.setStudentId(student.getId());
            memberDto.setStudentName(student.getFirstName() + " " + student.getLastName());
            memberDto.setEmail(student.getEmail());
            memberDto.setStudentIdCode(student.getStudentId());
            memberDto.setIsOwner(businessUnit.getIsOwner() != null && businessUnit.getIsOwner());
            memberDtos.add(memberDto);
        }

        group.setMemberCount(students.size());
        StudentGroup savedGroup = studentGroupRepository.save(group);

        StudentGroupResponseDto response = mapToResponseDto(savedGroup);
        response.setMembers(memberDtos);
        return response;
    }

    @Override
    @Transactional
    public void deleteGroup(Long id) {
        StudentGroup group = studentGroupRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Student group not found with id: " + id));
        
        List<StudentBusinessUnit> members = studentBusinessUnitRepository.findAllByGroupId(id);
        studentBusinessUnitRepository.deleteAll(members);
        studentGroupRepository.delete(group);
    }

    @Override
    @Transactional
    public void leaveGroup(Long groupId, Long studentId) {
        StudentGroup group = studentGroupRepository.findById(groupId)
            .orElseThrow(() -> new BusinessException("Student group not found with id: " + groupId));
        
        studentRepository.findById(studentId)
            .orElseThrow(() -> new BusinessException("Student not found with id: " + studentId));

        List<StudentBusinessUnit> members = studentBusinessUnitRepository.findAllByGroupId(groupId);
        StudentBusinessUnit memberToRemove = members.stream()
            .filter(m -> m.getStudent().getId().equals(studentId))
            .findFirst()
            .orElseThrow(() -> new BusinessException("Student is not a member of this group"));

        studentBusinessUnitRepository.delete(memberToRemove);
        group.setMemberCount(group.getMemberCount() - 1);
        studentGroupRepository.save(group);
    }

    private StudentGroupResponseDto mapToResponseDto(StudentGroup group) {
        StudentGroupResponseDto dto = new StudentGroupResponseDto();
        dto.setId(group.getId());
        dto.setGroupName(group.getGroupName());
        dto.setDescription(group.getDescription());
        dto.setStatus(group.getStatus().name());
        dto.setMemberCount(group.getMemberCount());
        dto.setCreatedTime(group.getCreatedTime());
        if (group.getCreator() != null) {
            dto.setCreatorId(group.getCreator().getId());
        }
        if (group.getInstitution() != null) {
            dto.setInstitutionId(group.getInstitution().getId());
        }
        if (group.getDepartment() != null) {
            dto.setDepartmentId(group.getDepartment().getId());
            dto.setDepartmentName(group.getDepartment().getName());
        }
        if (group.getSubject() != null) {
            dto.setSubjectId(group.getSubject().getId());
            dto.setSubjectName(group.getSubject().getSubjectName());
        }
        if (group.getClassInfo() != null) {
            dto.setClassId(group.getClassInfo().getId());
            dto.setClassName(group.getClassInfo().getClassName());
        }

        List<StudentBusinessUnit> members = studentBusinessUnitRepository.findAllByGroupId(group.getId());
        List<StudentMemberDto> memberDtos = members.stream().map(member -> {
            StudentMemberDto memberDto = new StudentMemberDto();
            memberDto.setId(member.getId());
            memberDto.setStudentId(member.getStudent().getId());
            memberDto.setStudentName(member.getStudent().getFirstName() + " " + member.getStudent().getLastName());
            memberDto.setEmail(member.getStudent().getEmail());
            memberDto.setStudentIdCode(member.getStudent().getStudentId());
            memberDto.setIsOwner(member.getIsOwner());
            return memberDto;
        }).collect(Collectors.toList());
        dto.setMembers(memberDtos);

        // Calculate active and inactive student counts
        long activeCount = members.stream()
            .filter(member -> member.getStudent().getStatus() != null && 
                    member.getStudent().getStatus() == StudentStatus.ACTIVE)
            .count();
        long inactiveCount = members.stream()
            .filter(member -> member.getStudent().getStatus() != null && 
                    member.getStudent().getStatus() != StudentStatus.ACTIVE)
            .count();
        
        dto.setActiveStudentCount((int) activeCount);
        dto.setInactiveStudentCount((int) inactiveCount);

        return dto;
    }

    @Override
    public List<StudentResponseDto> getAllStudents(Long institutionId) {
        return studentService.findAllByInstitutionId(institutionId);
    }
}
