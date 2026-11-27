package com.smartcampus.campusIntellect.service.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.smartcampus.campusIntellect.dto.StudentRequestDto;
import com.smartcampus.campusIntellect.dto.StudentResponseDto;
import com.smartcampus.campusIntellect.enums.ActivityDashboardType;
import com.smartcampus.campusIntellect.enums.RecentActivityType;
import com.smartcampus.campusIntellect.enums.RegistrationStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.ClassInfo;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.repository.ClassInfoRepository;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.service.RecentActivityService;
import com.smartcampus.campusIntellect.service.StudentService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;

@Service
public class StudentServiceImpl implements StudentService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StudentServiceImpl.class);

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private ClassInfoRepository classInfoRepository;

    @Autowired
    private RecentActivityService recentActivityService;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public StudentResponseDto findCurrentStudent() {
        com.smartcampus.campusIntellect.model.User user = securityContextUtils.getCurrentUser();
        if (user == null) {
            throw new BusinessException("User not authenticated");
        }
        Student student = studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BusinessException("No student profile found for the logged-in user"));
        return mapToResponseDto(student);
    }

    @Override
    @Transactional
    public StudentResponseDto create(StudentRequestDto request) {
        Institution institution = institutionRepository.findById(request.getInstitutionId().intValue())
                .orElseThrow(
                        () -> new BusinessException("Institution not found with id: " + request.getInstitutionId()));

        String studentId = request.getStudentId();
        if (studentId == null || studentId.trim().isEmpty()) {
            studentId = generateStudentId(institution);
        }

        log.info("Creating student with ID: {}", studentId);

        if (studentRepository.existsByStudentId(studentId)) {
            throw new BusinessException("Student with ID " + studentId + " already exists");
        }

        Student student = new Student();
        student.setUniqueId(UUID.randomUUID().toString());
        student.setInstitution(institution);
        student.setStudentId(studentId);
        student.setFirstName(request.getFirstName());
        student.setLastName(request.getLastName());
        student.setMiddleName(request.getMiddleName());
        student.setEmail(request.getEmail());
        student.setPhoneNumber(request.getPhoneNumber());
        student.setDateOfBirth(request.getDateOfBirth());
        student.setGender(request.getGender());
        student.setAddress(request.getAddress());
        student.setCity(request.getCity());
        student.setState(request.getState());
        student.setPincode(request.getPincode());
        student.setFatherName(request.getFatherName());
        student.setMotherName(request.getMotherName());
        String fatherPhone = request.getFatherPhone();
        student.setFatherPhone(fatherPhone != null && !fatherPhone.trim().isEmpty() ? fatherPhone : null);
        student.setBloodGroup(request.getBloodGroup());
        student.setStatus(request.getStatus());
        student.setAadharNumber(request.getAadharNumber());
        student.setAadharName(request.getAadharName());
        student.setAadharDateOfBirth(request.getAadharDateOfBirth());
        student.setAadharAddress(request.getAadharAddress());

        // Set department - either from departmentId or derive from class
        if (request.getDepartmentId() != null) {
            Department department = departmentRepository.findByLongId(request.getDepartmentId())
                    .orElseThrow(
                            () -> new BusinessException("Department not found with id: " + request.getDepartmentId()));
            student.setDepartment(department);
        }

        if (request.getClassId() != null) {
            ClassInfo classInfo = classInfoRepository.findByLongId(request.getClassId())
                    .orElseThrow(() -> new BusinessException("Class not found with id: " + request.getClassId()));
            student.setClassInfo(classInfo);

            // If department is not set but class has a department, set it from class
            if (student.getDepartment() == null && classInfo.getDepartment() != null) {
                student.setDepartment(classInfo.getDepartment());
            }
        }

        // Initialize collections to avoid Hibernate shared reference error
        if (student.getMarks() == null)
            student.setMarks(new java.util.ArrayList<>());
        if (student.getDocuments() == null)
            student.setDocuments(new java.util.ArrayList<>());
        if (student.getEducations() == null)
            student.setEducations(new java.util.ArrayList<>());
        if (student.getStudentDocuments() == null)
            student.setStudentDocuments(new java.util.ArrayList<>());
        if (student.getFees() == null)
            student.setFees(new java.util.ArrayList<>());

        student.setPersonalDetailsComplete(true);
        student.setRegistrationDate(LocalDate.now());
        student.setRegistrationStatus(RegistrationStatus.IN_PROGRESS);

        Student savedStudent = studentRepository.save(student);

        // Create recent activity for new student registration
        if (savedStudent.getInstitution() != null && savedStudent.getInstitution().getId() != null) {
            String studentName = ((savedStudent.getFirstName() != null ? savedStudent.getFirstName() : "") + " " + (savedStudent.getLastName() != null ? savedStudent.getLastName() : "")).trim();
            recentActivityService.createActivity(
                    savedStudent.getInstitution().getId(),
                    ActivityDashboardType.ADMISSION,
                    RecentActivityType.STUDENT_REGISTERED,
                    "New Student Registered",
                    "Student '" + studentName + "' started registration (In Progress).",
                    savedStudent.getId(),
                    "STUDENT",
                    savedStudent.getStudentId()
            );
        }

        return mapToResponseDto(savedStudent);
    }

    @Override
    @Transactional
    public StudentResponseDto update(Long id, StudentRequestDto request) {
        log.info("Updating student with id: {}", id);

        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + id));

        if (request.getInstitutionId() != null
                && !student.getInstitution().getId().equals(request.getInstitutionId())) {
            Institution institution = institutionRepository.findById(request.getInstitutionId().intValue())
                    .orElseThrow(() -> new BusinessException(
                            "Institution not found with id: " + request.getInstitutionId()));
            student.setInstitution(institution);
        }

        if (request.getDepartmentId() != null) {
            Department department = departmentRepository.findByLongId(request.getDepartmentId())
                    .orElseThrow(
                            () -> new BusinessException("Department not found with id: " + request.getDepartmentId()));
            student.setDepartment(department);
        }

        if (request.getClassId() != null) {
            ClassInfo classInfo = classInfoRepository.findByLongId(request.getClassId())
                    .orElseThrow(() -> new BusinessException("Class not found with id: " + request.getClassId()));
            student.setClassInfo(classInfo);

            // If department is not set but class has a department, set it from class
            if (student.getDepartment() == null && classInfo.getDepartment() != null) {
                student.setDepartment(classInfo.getDepartment());
            }
        } else if (request.getClassId() == null) {
            // If classId is explicitly set to null, clear the class
            student.setClassInfo(null);
        }
        setRegistrationDetails(student, request);
       
        // Initialize collections to avoid Hibernate shared reference error
        // setOtherDetails(student, request);

        Student updatedStudent = entityManager.merge(student);
        entityManager.flush();
        return mapToResponseDto(updatedStudent);
    }

    private void setRegistrationDetails(Student student, StudentRequestDto request) {
        student.setFirstName(request.getFirstName());
        student.setLastName(request.getLastName());
        student.setMiddleName(request.getMiddleName());
        student.setEmail(request.getEmail());
        student.setPhoneNumber(request.getPhoneNumber());
        student.setDateOfBirth(request.getDateOfBirth());
        student.setGender(request.getGender());
        student.setAddress(request.getAddress());
        student.setCity(request.getCity());
        student.setState(request.getState());
        student.setPincode(request.getPincode());
        student.setFatherName(request.getFatherName());
        student.setMotherName(request.getMotherName());
        String fatherPhone = request.getFatherPhone();
        student.setFatherPhone(fatherPhone != null && !fatherPhone.trim().isEmpty() ? fatherPhone : null);
        student.setBloodGroup(request.getBloodGroup());
        student.setStatus(request.getStatus());
        student.setAadharNumber(request.getAadharNumber());
        student.setAadharName(request.getAadharName());
        student.setAadharDateOfBirth(request.getAadharDateOfBirth());
        student.setAadharAddress(request.getAadharAddress());
    }


    @Override
    public StudentResponseDto findById(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Student not found with id: " + id));
        return mapToResponseDto(student);
    }

    @Override
    public StudentResponseDto findByUniqueId(String uniqueId) {
        Student student = studentRepository.findByUniqueId(uniqueId);
        if (student == null) {
            throw new BusinessException("Student not found with uniqueId: " + uniqueId);
        }
        return mapToResponseDto(student);
    }

    @Override
    public List<StudentResponseDto> findAll() {
        List<Student> students = studentRepository.findAll();
        return students.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentResponseDto> findAllByInstitutionId(Long institutionId) {
        List<Student> students;
        if (securityContextUtils.isTeacherOrHodWithDepartmentScope()) {
            Long deptId = securityContextUtils.getCurrentUserDepartmentId();
            if (deptId != null) {
                students = studentRepository.findAllByInstitutionIdAndDepartmentId(institutionId, deptId);
            } else {
                students = List.of();
            }
        } else {
            students = studentRepository.findAllByInstitutionId(institutionId);
        }
        return students.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentResponseDto> findAllByClassId(Long classId) {
        List<Student> students = studentRepository.findAllByClassId(classId);
        return students.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentResponseDto> findAllByInstitutionIdAndDepartmentId(Long institutionId, Long departmentId) {
        List<Student> students = studentRepository.findAllByInstitutionIdAndDepartmentId(institutionId, departmentId);
        return students.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    public List<StudentResponseDto> search(Map<String, Object> filter, String orderBy, int offset, int limit) {
        List<Student> students = studentRepository.findAll();
        if (filter != null && !filter.isEmpty()) {
            students = students.stream().filter(student -> {
                for (Map.Entry<String, Object> entry : filter.entrySet()) {
                    String key = entry.getKey();
                    Object value = entry.getValue();
                    if (value == null)
                        continue;

                    if (key.equals("firstName_like") && value instanceof String) {
                        String searchTerm = ((String) value).toLowerCase();
                        if (student.getFirstName() == null
                                || !student.getFirstName().toLowerCase().contains(searchTerm)) {
                            return false;
                        }
                    } else if (key.equals("lastName_like") && value instanceof String) {
                        String searchTerm = ((String) value).toLowerCase();
                        if (student.getLastName() == null
                                || !student.getLastName().toLowerCase().contains(searchTerm)) {
                            return false;
                        }
                    } else if (key.equals("studentId") && !student.getStudentId().equals(value)) {
                        return false;
                    } else if (key.equals("institutionId") && student.getInstitution() != null
                            && !student.getInstitution().getId().equals(value)) {
                        return false;
                    }
                }
                return true;
            }).collect(Collectors.toList());
        }

        if (offset > 0 && offset < students.size()) {
            students = students.subList(offset, Math.min(offset + limit, students.size()));
        } else if (limit > 0 && limit < students.size()) {
            students = students.subList(0, limit);
        }

        return students.stream().map(this::mapToResponseDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new BusinessException("Student not found with id: " + id);
        }
        studentRepository.deleteById(id);
    }

    private String generateStudentId(Institution institution) {
        String institutionCode = institution.getInstitutionCode();
        if (institutionCode == null || institutionCode.isEmpty()) {
            institutionCode = "INST";
        }

        List<Student> existingStudents = studentRepository.findAllByInstitutionId(institution.getId());
        int nextSerial = existingStudents.size() + 1;

        String studentId;
        do {
            studentId = institutionCode + "-STU-" + String.format("%06d", nextSerial);
            nextSerial++;
        } while (studentRepository.existsByStudentId(studentId) && nextSerial < 1000000);

        return studentId;
    }

    private StudentResponseDto mapToResponseDto(Student student) {
        StudentResponseDto dto = new StudentResponseDto();
        dto.setId(student.getId());
        dto.setUniqueId(student.getUniqueId());
        if (student.getInstitution() != null) {
            dto.setInstitutionId(student.getInstitution().getId());
            dto.setInstitutionName(student.getInstitution().getName());
        }
        // Set department - prefer direct department, otherwise get from class
        if (student.getDepartment() != null) {
            dto.setDepartmentId(student.getDepartment().getId());
            dto.setDepartmentName(student.getDepartment().getName());
        } else if (student.getClassInfo() != null && student.getClassInfo().getDepartment() != null) {
            // If department is not set directly, get it from the class
            dto.setDepartmentId(student.getClassInfo().getDepartment().getId());
            dto.setDepartmentName(student.getClassInfo().getDepartment().getName());
        }
        if (student.getClassInfo() != null) {
            dto.setClassId(student.getClassInfo().getId());
            dto.setClassName(student.getClassInfo().getClassName());
        }
        dto.setStudentId(student.getStudentId());
        dto.setFirstName(student.getFirstName());
        dto.setLastName(student.getLastName());
        dto.setMiddleName(student.getMiddleName());
        dto.setEmail(student.getEmail());
        dto.setPhoneNumber(student.getPhoneNumber());
        dto.setDateOfBirth(student.getDateOfBirth());
        dto.setGender(student.getGender());
        dto.setAddress(student.getAddress());
        dto.setCity(student.getCity());
        dto.setState(student.getState());
        dto.setPincode(student.getPincode());
        dto.setFatherName(student.getFatherName());
        dto.setMotherName(student.getMotherName());
        dto.setFatherPhone(student.getFatherPhone());
        dto.setBloodGroup(student.getBloodGroup());
        dto.setStatus(student.getStatus());
        return dto;
    }
}
