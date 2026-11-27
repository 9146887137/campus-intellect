package com.smartcampus.campusIntellect.utils;

import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityContextUtils {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    public String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && !authentication.getName().equals("anonymousUser")) {
            return authentication.getName();
        }
        return null;
    }

    /** Get current user ID without loading User entity (avoids Hibernate shared collection issues) */
    public Long getCurrentUserId() {
        String username = getCurrentUsername();
        if (username != null) {
            return userRepository.findIdByUsername(username).orElse(null);
        }
        return null;
    }

    /** Check if current user has STUDENT role using authorities (avoids loading User.roles collection) */
    public boolean isCurrentUserStudent() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities() != null) {
            return auth.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_STUDENT".equals(a.getAuthority()));
        }
        return false;
    }

    /** Teacher, Professor, or HOD - teaching staff with department-scoped access */
    public boolean isTeacher() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities() != null) {
            return auth.getAuthorities().stream()
                    .anyMatch(a -> {
                        String r = a.getAuthority();
                        return "ROLE_TEACHER".equals(r) || "ROLE_PROFESSOR".equals(r) || "ROLE_HOD".equals(r);
                    });
        }
        return false;
    }

    /** HOD - head of department with additional permissions */
    public boolean isHod() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities() != null) {
            return auth.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_HOD".equals(a.getAuthority()));
        }
        return false;
    }

    /** Teacher/HOD who is NOT institution admin - has department-scoped data access */
    public boolean isTeacherOrHodWithDepartmentScope() {
        return (isTeacher() || isHod()) && !isInstitutionAdmin();
    }

    public User getCurrentUser() {
        String username = getCurrentUsername();
        if (username != null) {
            return userRepository.findByUsername(username).orElse(null);
        }
        return null;
    }

    public String getCurrentUserDisplayName() {
        User user = getCurrentUser();
        if (user != null) {
            if (user.getFirstName() != null && user.getLastName() != null) {
                return user.getFirstName() + " " + user.getLastName();
            } else if (user.getFirstName() != null) {
                return user.getFirstName();
            } else {
                return user.getUsername();
            }
        }
        return null;
    }

    /**
     * Get current user's institution ID
     * Returns null if user doesn't have an institution
     */
    public Long getCurrentUserInstitutionId() {
        User user = getCurrentUser();
        if (user != null) {
            if (user.getInstitution() != null) {
                return user.getInstitution().getId();
            }
            // Try to get from Teacher or Student
            Teacher teacher = teacherRepository.findByEmail(user.getEmail()).orElse(null);
            if (teacher != null && teacher.getInstitution() != null) {
                return teacher.getInstitution().getId();
            }
            Student student = studentRepository.findByEmail(user.getEmail()).orElse(null);
            if (student != null && student.getInstitution() != null) {
                return student.getInstitution().getId();
            }
        }
        return null;
    }

    /**
     * Get current user's department ID
     * Returns null if user doesn't have a department
     */
    public Long getCurrentUserDepartmentId() {
        User user = getCurrentUser();
        if (user != null) {
            // Try to get from Teacher
            Teacher teacher = teacherRepository.findByEmail(user.getEmail()).orElse(null);
            if (teacher != null && teacher.getDepartment() != null) {
                return teacher.getDepartment().getId();
            }
            // Try to get from Student
            Student student = studentRepository.findByEmail(user.getEmail()).orElse(null);
            if (student != null && student.getDepartment() != null) {
                return student.getDepartment().getId();
            }
        }
        return null;
    }

    /**
     * Get current user's institution
     */
    public Institution getCurrentUserInstitution() {
        User user = getCurrentUser();
        if (user != null) {
            if (user.getInstitution() != null) {
                return user.getInstitution();
            }
            Teacher teacher = teacherRepository.findByEmail(user.getEmail()).orElse(null);
            if (teacher != null) {
                return teacher.getInstitution();
            }
            Student student = studentRepository.findByEmail(user.getEmail()).orElse(null);
            if (student != null) {
                return student.getInstitution();
            }
        }
        return null;
    }

    /**
     * Get current user's department
     */
    public Department getCurrentUserDepartment() {
        User user = getCurrentUser();
        if (user != null) {
            Teacher teacher = teacherRepository.findByEmail(user.getEmail()).orElse(null);
            if (teacher != null && teacher.getDepartment() != null) {
                return teacher.getDepartment();
            }
            Student student = studentRepository.findByEmail(user.getEmail()).orElse(null);
            if (student != null && student.getDepartment() != null) {
                return student.getDepartment();
            }
        }
        return null;
    }

    /**
     * Check if current user is a department-level user
     */
    public boolean isDepartmentLevelUser() {
        return getCurrentUserDepartmentId() != null;
    }

    /**
     * Check if current user is a super admin
     */
    public boolean isSuperAdmin() {
        User user = getCurrentUser();
        return user != null && user.getRoles().contains(User.Role.SUPER_ADMIN);
    }

    /**
     * Check if current user is an institution admin
     */
    public boolean isInstitutionAdmin() {
        User user = getCurrentUser();
        return user != null && (user.getRoles().contains(User.Role.INSTITUTION_ADMIN) ||
                                user.getRoles().contains(User.Role.SUPER_ADMIN));
    }
}

