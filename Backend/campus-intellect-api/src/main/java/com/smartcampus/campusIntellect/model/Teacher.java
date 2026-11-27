package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

import com.smartcampus.campusIntellect.enums.TeacherStatus;
import com.smartcampus.campusIntellect.enums.TeacherType;

/**
 * The Teacher entity.
 * <p>
 * WARNING:
 * To prevent StackOverflowError and recursive toString() calls on Hibernate proxies,
 * do NOT include institution or department fields in the toString() output.
 */
@Entity
@Table(name = "TEACHER")
@Data
@EqualsAndHashCode(callSuper = false, exclude = { "institution", "department" })
@JsonIgnoreProperties(value = {
    "hibernateLazyInitializer", 
    "handler", 
    "hibernateLazyInitializer$interceptor", 
    "interceptor",
    "$$_hibernateProxy",
    "$$_hibernateProxy$interceptor"
}, ignoreUnknown = true)
public class Teacher extends Base{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DEPARTMENT_FK")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_FK")
    private User user;

    @Column(name = "TEACHER_ID", unique = true, nullable = false)
    private String teacherId;

    @NotBlank(message = "First name is required")
    @Column(name = "FIRST_NAME", nullable = false)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Column(name = "LAST_NAME", nullable = false)
    private String lastName;

    @Column(name = "MIDDLE_NAME")
    private String middleName;

    @Email(message = "Invalid email format")
    @NotBlank(message = "Email is required")
    @Column(name = "EMAIL", unique = true, nullable = false)
    private String email;

    @NotNull(message = "Phone number is required")
    @Min(value = 1000000000L, message = "Phone number must be 10 digits")
    @Max(value = 9999999999L, message = "Phone number must be 10 digits")
    @Column(name = "PHONE_NUMBER", unique = true, nullable = false)
    private Long phoneNumber;

    @NotNull(message = "Date of birth is required")
    @Column(name = "DATE_OF_BIRTH")
    private LocalDate dateOfBirth;

    @NotNull(message = "Gender is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "GENDER")
    private com.smartcampus.campusIntellect.enums.Gender Gender;

    @NotBlank(message = "Address is required")
    @Column(name = "ADDRESS")
    private String address;

    @Column(name = "CITY")
    private String city;

    @Column(name = "STATE")
    private String state;

    @Column(name = "PINCODE")
    private String pincode;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Teacher status is required")
    @Column(name = "STATUS")
    private TeacherStatus status;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Teacher Type is required")
    @Column(name = "TYPE")
    private TeacherType type;

    @Column(name = "QUALIFICATION")
    private String qualification;

    @Column(name = "SPECIALIZATION")
    private String specialization;

    @Column(name = "EXPERIENCE")
    private String experience;

    @Column(name = "PROFILE_COMPLETE")
    private Boolean profileComplete = false;

    /**
     * Custom toString implementation to avoid StackOverflowError.
     * Only prints scalar fields, omitting institution and department.
     */
    @Override
    public String toString() {
        return "Teacher{" +
                "id=" + id +
                ", uniqueId='" + uniqueId + '\'' +
                ", teacherId='" + teacherId + '\'' +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", middleName='" + middleName + '\'' +
                ", email='" + email + '\'' +
                ", phoneNumber=" + phoneNumber +
                ", dateOfBirth=" + dateOfBirth +
                ", Gender=" + Gender +
                ", address='" + address + '\'' +
                ", city='" + city + '\'' +
                ", state='" + state + '\'' +
                ", pincode='" + pincode + '\'' +
                ", status=" + status +
                ", type=" + type +
                ", qualification='" + qualification + '\'' +
                ", specialization='" + specialization + '\'' +
                ", experience='" + experience + '\'' +
                '}';
    }
}