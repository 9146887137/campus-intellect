package com.smartcampus.campusIntellect.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.dto.ForgotPasswordRequest;
import com.smartcampus.campusIntellect.dto.LoginRequest;
import com.smartcampus.campusIntellect.dto.RegisterRequest;
import com.smartcampus.campusIntellect.dto.TeacherIdentityWrapper;
import com.smartcampus.campusIntellect.enums.StudentStatus;
import com.smartcampus.campusIntellect.enums.TeacherStatus;
import com.smartcampus.campusIntellect.enums.TeacherType;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.identity.service.IdentityService;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.security.AuthenticationService;
import com.smartcampus.campusIntellect.controller.AuthController;
import com.smartcampus.campusIntellect.service.AuthService;
import com.smartcampus.campusIntellect.service.DepartmentService;
import com.smartcampus.campusIntellect.service.InstitutionService;
import com.smartcampus.campusIntellect.service.NotificationIntegrationService;
import com.smartcampus.campusIntellect.service.StudentService;
import com.smartcampus.campusIntellect.service.TeacherService;
import com.smartcampus.campusIntellect.service.UserService;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private UserService userService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private InstitutionService institutionService;

    @Autowired
    private DepartmentService departmentService;

    @Autowired
    private IdentityService identityService;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private NotificationIntegrationService notificationIntegrationService;

    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";

    @Override
    public AuthController.AuthResponse login(LoginRequest loginRequest) {
        String token = authenticationService.authenticate(
                loginRequest.getUsername(), 
                loginRequest.getPassword());
        
        // Support both username and email (matches CustomUserDetailsService lookup)
        User user = userService.findByUsername(loginRequest.getUsername())
            .or(() -> userService.findByEmail(loginRequest.getUsername()))
            .orElseThrow(() -> new BusinessException("User not found"));
        
        boolean needsUpdate = false;
        Long institutionId = null;
        String institutionName = null;
        Long departmentId = null;
        String departmentName = null;
        Long studentId = null;
        String firstName = user.getFirstName();
        String lastName = user.getLastName();
        String[] rolesArray = user.getRoles().stream().map(Enum::name).toArray(String[]::new);
        
        if (user.getRoles().contains(User.Role.STUDENT)) {
            Student student = studentRepository.findByUserId(user.getId()).orElse(null);
            if (student == null) {
                student = studentRepository.findByEmail(user.getEmail()).orElse(null);
            }
            if (student == null || !Boolean.TRUE.equals(student.getProfileComplete())) {
                needsUpdate = true;
            }
            if (student != null) {
                studentId = student.getId();
                if (student.getFirstName() != null) firstName = student.getFirstName();
                if (student.getLastName() != null) lastName = student.getLastName();
                if (student.getInstitution() != null) {
                    institutionId = student.getInstitution().getId();
                    institutionName = student.getInstitution().getName();
                }
                if (student.getDepartment() != null) {
                    departmentId = student.getDepartment().getId();
                    departmentName = student.getDepartment().getName();
                }
            }
        } else if (user.getRoles().contains(User.Role.HOD) || 
            user.getRoles().contains(User.Role.PROFESSOR) || 
            user.getRoles().contains(User.Role.TEACHER) ||
            user.getRoles().contains(User.Role.ADMIN)) {
            Teacher teacher = teacherRepository.findByEmail(user.getEmail()).orElse(null);
            if (teacher == null || !Boolean.TRUE.equals(teacher.getProfileComplete())) {
                needsUpdate = true;
            }
            if (teacher != null) {
                if (teacher.getFirstName() != null) firstName = teacher.getFirstName();
                if (teacher.getLastName() != null) lastName = teacher.getLastName();
                if (teacher.getInstitution() != null) {
                    institutionId = teacher.getInstitution().getId();
                    institutionName = teacher.getInstitution().getName();
                }
                if (teacher.getDepartment() != null) {
                    departmentId = teacher.getDepartment().getId();
                    departmentName = teacher.getDepartment().getName();
                }
            }
        }
        
        // If not found from Teacher/Student, try from User
        if (institutionId == null && user.getInstitution() != null) {
            institutionId = user.getInstitution().getId();
            institutionName = user.getInstitution().getName();
        }
        
        return new AuthController.AuthResponse(
            token, loginRequest.getUsername(), user.getId(), needsUpdate,
            institutionId, institutionName, departmentId, departmentName,
            firstName, lastName, rolesArray, studentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User register(RegisterRequest registerRequest) {
        User user = new User();
        user.setUsername(registerRequest.getUsername());
        user.setEmail(registerRequest.getEmail());
        user.setPassword(registerRequest.getPassword());
        user.setFirstName(registerRequest.getFirstName());
        user.setLastName(registerRequest.getLastName());
        
        if (registerRequest.getInstitutionId() != null) {
            Institution institution = institutionService.findByLongId(registerRequest.getInstitutionId())
                .orElseThrow(() -> new BusinessException("Institution not found with id: " + registerRequest.getInstitutionId()));
            user.setInstitution(institution);
        }
        
        // Determine roles based on userType if roles not provided
        if (registerRequest.getRoles() == null || registerRequest.getRoles().isEmpty()) {
            Set<User.Role> roles = new HashSet<>();
            if (registerRequest.getUserType() != null) {
                String userType = registerRequest.getUserType().toUpperCase();
                if ("TEACHER".equals(userType) || "PROFESSOR".equals(userType)) {
                    roles.add(User.Role.TEACHER);
                } else if ("STUDENT".equals(userType)) {
                    roles.add(User.Role.STUDENT);
                } else if ("ADMIN".equals(userType) || "SUPER_ADMIN".equals(userType)) {
                    roles.add(User.Role.SUPER_ADMIN);
                } else {
                    roles.add(User.Role.STUDENT); // Default to student
                }
            } else {
                roles.add(User.Role.STUDENT); // Default to student
            }
            user.setRoles(roles);
        } else {
            Set<User.Role> mappedRoles = new HashSet<>();
            for (User.Role role : registerRequest.getRoles()) {
                if (role == User.Role.ADMIN) {
                    mappedRoles.add(User.Role.SUPER_ADMIN);
                } else {
                    mappedRoles.add(role);
                }
            }
            user.setRoles(mappedRoles);
        }
        
        User registeredUser = authenticationService.register(user);
        
        // Create teacher or student entry based on userType or roles
        String userType = registerRequest.getUserType() != null ? registerRequest.getUserType().toUpperCase() : null;
        
        if (userType == null) {
            // Determine from roles
            if (registeredUser.getRoles().contains(User.Role.TEACHER) || 
                registeredUser.getRoles().contains(User.Role.PROFESSOR) ||
                registeredUser.getRoles().contains(User.Role.HOD)) {
                userType = "TEACHER";
            } else if (registeredUser.getRoles().contains(User.Role.STUDENT)) {
                userType = "STUDENT";
            }
        }
        
        if ("TEACHER".equals(userType) || "PROFESSOR".equals(userType)) {
            // Create teacher entry
            if (registeredUser.getRoles().contains(User.Role.HOD) && registerRequest.getDepartmentId() != null) {
                createHodTeacher(registeredUser, registerRequest.getDepartmentId());
            } else {
                createTeacher(registeredUser, registerRequest.getDepartmentId());
            }
        } else if ("STUDENT".equals(userType)) {
            createStudent(registeredUser, registerRequest);
        }
        
        return registeredUser;
    }

    private void createHodTeacher(User user, Long departmentId) {
        Department department = departmentService.findByLongId(departmentId)
            .orElseThrow(() -> new BusinessException("Department not found with id: " + departmentId));
        
        Institution institution = department.getInstitution();
        
        // Check if HOD already exists for this department
        if (department.getHod() != null) {
            throw new BusinessException("HOD already exists for this department");
        }
        
        Teacher teacher = new Teacher();
        teacher.setUniqueId(UUID.randomUUID().toString());
        teacher.setInstitution(institution);
        teacher.setDepartment(department);
        teacher.setUser(user);
        teacher.setFirstName(user.getFirstName());
        teacher.setLastName(user.getLastName());
        teacher.setEmail(user.getEmail());
        teacher.setType(TeacherType.HOD);
        teacher.setStatus(TeacherStatus.ACTIVE);
        teacher.setProfileComplete(false);
        
        // Generate teacher ID
        TeacherIdentityWrapper identityWrapper = new TeacherIdentityWrapper();
        identityWrapper.setDepartmentName(department.getName());
        identityWrapper.setInstituteName(institution.getName());
        identityWrapper.setInstituteId(institution.getId());
        identityWrapper.setInstituteCode(institution.getInstitutionCode());
        teacher.setTeacherId(identityService.getTeacherIdentity(identityWrapper));
        
        // Save teacher first
        teacher = teacherRepository.save(teacher);
        
        // Set as HOD of department
        department.setHod(teacher);
        // Save department - using repository in service layer is acceptable
        departmentRepository.save(department);
    }

    private void createTeacher(User user, Long departmentId) {
        Institution institution = null;
        Department department = null;
        
        if (departmentId != null) {
            department = departmentService.findByLongId(departmentId)
                .orElseThrow(() -> new BusinessException("Department not found with id: " + departmentId));
            institution = department.getInstitution();
        } else if (user.getInstitution() != null) {
            institution = user.getInstitution();
        } else {
            throw new BusinessException("Institution or Department is required for teacher registration");
        }
        
        // Check if teacher already exists with this email
        if (teacherRepository.findByEmail(user.getEmail()).isPresent()) {
            throw new BusinessException("Teacher with this email already exists");
        }
        
        Teacher teacher = new Teacher();
        teacher.setUniqueId(UUID.randomUUID().toString());
        teacher.setInstitution(institution);
        teacher.setDepartment(department);
        teacher.setUser(user);
        teacher.setFirstName(user.getFirstName());
        teacher.setLastName(user.getLastName());
        teacher.setEmail(user.getEmail());
        teacher.setType(TeacherType.PROFESSOR);
        teacher.setStatus(TeacherStatus.ACTIVE);
        teacher.setProfileComplete(false);
        
        // Generate teacher ID
        TeacherIdentityWrapper identityWrapper = new TeacherIdentityWrapper();
        identityWrapper.setDepartmentName(department != null ? department.getName() : "General");
        identityWrapper.setInstituteName(institution.getName());
        identityWrapper.setInstituteId(institution.getId());
        identityWrapper.setInstituteCode(institution.getInstitutionCode());
        teacher.setTeacherId(identityService.getTeacherIdentity(identityWrapper));
        
        teacherRepository.save(teacher);
    }

    private void createStudent(User user, RegisterRequest registerRequest) {
        Long institutionId = registerRequest.getInstitutionId();
        Long departmentId = registerRequest.getDepartmentId();
        Institution institution = null;
        
        if (institutionId != null) {
            institution = institutionService.findByLongId(institutionId)
                .orElseThrow(() -> new BusinessException("Institution not found with id: " + institutionId));
        } else if (user.getInstitution() != null) {
            institution = user.getInstitution();
        } else {
            throw new BusinessException("Institution is required for student registration. Please select your institution.");
        }
        
        // Check if student already exists with this email
        if (studentRepository.findByEmail(user.getEmail()).isPresent()) {
            throw new BusinessException("Student with this email already exists");
        }
        
        Department department = null;
        if (departmentId != null) {
            department = departmentService.findByLongId(departmentId)
                .orElseThrow(() -> new BusinessException("Department not found with id: " + departmentId));
        }
        
        if (registerRequest.getDateOfBirth() == null || registerRequest.getAddress() == null || registerRequest.getAddress().isBlank()
            || registerRequest.getFatherName() == null || registerRequest.getFatherName().isBlank()
            || registerRequest.getGender() == null || registerRequest.getBloodGroup() == null) {
            throw new BusinessException("Student registration requires: date of birth, address, father's name, gender, and blood group.");
        }
        
        Student student = new Student();
        student.setUniqueId(UUID.randomUUID().toString());
        student.setInstitution(institution);
        student.setDepartment(department);
        student.setUser(user);
        student.setFirstName(user.getFirstName());
        student.setLastName(user.getLastName());
        student.setEmail(user.getEmail());
        student.setDateOfBirth(registerRequest.getDateOfBirth());
        student.setGender(registerRequest.getGender());
        student.setAddress(registerRequest.getAddress());
        student.setFatherName(registerRequest.getFatherName());
        student.setBloodGroup(registerRequest.getBloodGroup());
        student.setProfileComplete(false);
        student.setStatus(StudentStatus.ACTIVE);
        
        // Generate student ID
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
        
        student.setStudentId(studentId);
        studentRepository.save(student);
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail();
        if (email == null || email.isBlank()) {
            return; // Silently ignore - don't reveal if email exists
        }
        String normalizedEmail = email.trim().toLowerCase();
        var userOpt = userService.findByEmailIgnoreCase(normalizedEmail);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String tempPassword = generateTempPassword();
            user.setPassword(passwordEncoder.encode(tempPassword));
            userService.save(user);
            String name = ((user.getFirstName() != null ? user.getFirstName() : "") + " " + (user.getLastName() != null ? user.getLastName() : "")).trim();
            if (name.isBlank()) name = user.getUsername();
            notificationIntegrationService.sendPasswordResetEmail(user.getEmail(), name, tempPassword);
            return;
        }
        // Teacher by email - handles teachers whose User has different email, or teacher with no User yet
        var teacherOpt = teacherRepository.findByEmailIgnoreCase(normalizedEmail);
        if (teacherOpt.isPresent()) {
            Teacher teacher = teacherOpt.get();
            if (teacher.getUser() != null) {
                User user = teacher.getUser();
                String tempPassword = generateTempPassword();
                user.setPassword(passwordEncoder.encode(tempPassword));
                userService.save(user);
                String name = ((teacher.getFirstName() != null ? teacher.getFirstName() : "") + " " + (teacher.getLastName() != null ? teacher.getLastName() : "")).trim();
                if (name.isBlank()) name = teacher.getEmail();
                notificationIntegrationService.sendPasswordResetEmail(teacher.getEmail(), name, tempPassword);
                return;
            }
        }
        // No User found - check if Student exists (enrolled by admin without User)
        studentRepository.findByEmail(normalizedEmail).filter(s -> s.getUser() == null && s.getEmail() != null && !s.getEmail().isBlank()).ifPresent(student -> {
            String tempPassword = generateTempPassword();
            User newUser = new User();
            newUser.setUsername(student.getEmail() != null ? student.getEmail() : normalizedEmail);
            newUser.setEmail(student.getEmail() != null ? student.getEmail() : normalizedEmail);
            newUser.setPassword(passwordEncoder.encode(tempPassword));
            newUser.setFirstName(student.getFirstName());
            newUser.setLastName(student.getLastName());
            newUser.setInstitution(student.getInstitution());
            newUser.setRoles(Set.of(User.Role.STUDENT));
            newUser.setIsActive(true);
            userService.save(newUser);
            student.setUser(newUser);
            studentRepository.save(student);
            String name = ((student.getFirstName() != null ? student.getFirstName() : "") + " " + (student.getLastName() != null ? student.getLastName() : "")).trim();
            if (name.isBlank()) name = student.getEmail() != null ? student.getEmail() : "Student";
            notificationIntegrationService.sendPasswordResetEmail(student.getEmail(), name, tempPassword);
        });
        // No User found - check if Teacher exists (added by admin without User account)
        teacherRepository.findByEmailIgnoreCase(normalizedEmail).filter(t -> t.getUser() == null && t.getEmail() != null && !t.getEmail().isBlank()).ifPresent(teacher -> {
            String tempPassword = generateTempPassword();
            User newUser = new User();
            newUser.setUsername(teacher.getEmail() != null ? teacher.getEmail() : normalizedEmail);
            newUser.setEmail(teacher.getEmail() != null ? teacher.getEmail() : normalizedEmail);
            newUser.setPassword(passwordEncoder.encode(tempPassword));
            newUser.setFirstName(teacher.getFirstName());
            newUser.setLastName(teacher.getLastName());
            newUser.setInstitution(teacher.getInstitution());
            newUser.setRoles(Set.of(User.Role.TEACHER));
            newUser.setIsActive(true);
            userService.save(newUser);
            teacher.setUser(newUser);
            teacherRepository.save(teacher);
            String name = ((teacher.getFirstName() != null ? teacher.getFirstName() : "") + " " + (teacher.getLastName() != null ? teacher.getLastName() : "")).trim();
            if (name.isBlank()) name = teacher.getEmail() != null ? teacher.getEmail() : "Teacher";
            notificationIntegrationService.sendPasswordResetEmail(teacher.getEmail(), name, tempPassword);
        });
        // Always succeed - never reveal whether email exists
    }

    private String generateTempPassword() {
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(TEMP_PASSWORD_CHARS.charAt(ThreadLocalRandom.current().nextInt(TEMP_PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }
}
