package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

import com.smartcampus.campusIntellect.enums.BloodGroup;
import com.smartcampus.campusIntellect.enums.Gender;

@Data
public class RegisterRequest {
    
    @NotBlank(message = "Username is required")
    private String username;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;
    
    @NotBlank(message = "Password is required")
    private String password;
    
    private String firstName;
    
    private String lastName;
    
    private Set<User.Role> roles;
    
    private Long institutionId;

    private Long departmentId;

    private String userType; // TEACHER, STUDENT, ADMIN

    // Student-specific fields (required when userType=STUDENT)
    private LocalDate dateOfBirth;
    private Gender gender;
    private String address;
    private String fatherName;
    private BloodGroup bloodGroup;
}

