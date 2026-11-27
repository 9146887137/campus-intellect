package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.time.LocalDate;

import com.smartcampus.campusIntellect.enums.BloodGroup;
import com.smartcampus.campusIntellect.enums.Gender;
import com.smartcampus.campusIntellect.enums.StudentStatus;

@Data
public class PersonalDetailsDto {
    
    @NotNull(message = "Institution ID is required")
    private Long institutionId;
    
    private Long departmentId;
    
    private Long classId;
    
    private String studentId; // Auto-generated if not provided
    
    @NotBlank(message = "First name is required")
    private String firstName;
    
    @NotBlank(message = "Last name is required")
    private String lastName;
    
    private String middleName;
    
    @Email(message = "Invalid email format")
    private String email;
    
    @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits")
    private String phoneNumber;
    
    @NotNull(message = "Date of birth is required")
    private LocalDate dateOfBirth;
    
    @NotNull(message = "Gender is required")
    private Gender gender;
    
    @NotBlank(message = "Address is required")
    private String address;
    
    private String city;
    private String state;
    private String pincode;
    
    @NotBlank(message = "Father's name is required")
    private String fatherName;
    
    private String motherName;
    
    @Pattern(regexp = "^$|^\\d{10}$", message = "Father's phone must be 10 digits or empty")
    private String fatherPhone;
    
    @NotNull(message = "Blood group is required")
    private BloodGroup bloodGroup;
    
    @NotNull(message = "Student status is required")
    private StudentStatus status;
    
    // Aadhar Details
    @Pattern(regexp = "^\\d{12}$", message = "Aadhar number must be 12 digits")
    private String aadharNumber;
    
    private String aadharName;
    
    private LocalDate aadharDateOfBirth;
    
    private String aadharAddress;
}
