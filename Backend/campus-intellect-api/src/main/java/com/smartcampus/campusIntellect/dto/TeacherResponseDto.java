package com.smartcampus.campusIntellect.dto;

import java.time.LocalDate;
import java.util.Date;

import com.smartcampus.campusIntellect.enums.Gender;
import com.smartcampus.campusIntellect.enums.TeacherStatus;
import com.smartcampus.campusIntellect.enums.TeacherType;
import com.smartcampus.campusIntellect.model.User;

import lombok.Data;

@Data
public class TeacherResponseDto {
    
    private Long id;
    private String uniqueId;
    private String teacherId;
    private String firstName;
    private String lastName;
    private String middleName;
    private String email;
    private Long phoneNumber;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private TeacherStatus status;
    private TeacherType type;
    private String qualification;
    private String specialization;
    private String experience;

    private DepartmentResposneDto departmentDto;
    private InstitutionResponseDto institutionDto;
    private User creator;
    private User lastModifier;
    private Date createdTime;
    private Date modifiedTime;
}
