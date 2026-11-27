package com.smartcampus.campusIntellect.dto;

import lombok.Data;

import java.time.LocalDate;

import com.smartcampus.campusIntellect.enums.BloodGroup;
import com.smartcampus.campusIntellect.enums.Gender;
import com.smartcampus.campusIntellect.enums.StudentStatus;

@Data
public class StudentResponseDto {
    
    private Long id;
    private String uniqueId;
    private Long institutionId;
    private String institutionName;
    private Long departmentId;
    private String departmentName;
    private Long classId;
    private String className;
    private String studentId;
    private String firstName;
    private String lastName;
    private String middleName;
    private String email;
    private String phoneNumber;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private String fatherName;
    private String motherName;
    private String fatherPhone;
    private BloodGroup bloodGroup;
    private StudentStatus status;
}
