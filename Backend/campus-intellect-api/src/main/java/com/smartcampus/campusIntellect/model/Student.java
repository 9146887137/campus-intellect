package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.smartcampus.campusIntellect.enums.BloodGroup;
import com.smartcampus.campusIntellect.enums.Gender;
import com.smartcampus.campusIntellect.enums.StudentStatus;
import com.smartcampus.campusIntellect.enums.RegistrationStatus;

@Entity
@Table(name = "STUDENT")
@Data
@EqualsAndHashCode(callSuper = false)
public class Student extends Base {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @NotBlank(message = "Unique ID is required")
    @Column(name = "UNIQUE_ID", unique = true, nullable = false)
    private String uniqueId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTITUTION_FK", nullable = false)
    @NotNull(message = "Institution is required")
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DEPARTMENT_FK")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_FK")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CLASS_FK")
    private ClassInfo classInfo;

    @NotBlank(message = "Student ID is required")
    @Column(name = "STUDENT_FK", unique = true, nullable = false)
    private String studentId;

    @NotBlank(message = "First name is required")
    @Column(name = "FIRST_NAME", nullable = false)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Column(name = "LAST_NAME", nullable = false)
    private String lastName;

    @Column(name = "MIDDLE_NAME")
    private String middleName;

    @Email(message = "Invalid email format")
    @Column(name = "EMAIL")
    private String email;
    
    @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits")
    @Column(name = "PHONE_NUMBER")
    private String phoneNumber;

    @NotNull(message = "Date of birth is required")
    @Column(name = "DATE_OF_BIRTH")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Gender is required")
    @Column(name = "GENDER")
    private Gender gender;

    @NotBlank(message = "Address is required")
    @Column(name = "ADDRESS")
    private String address;

    @Column(name = "CITY")
    private String city;
    @Column(name = "STATE")
    private String state;
    @Column(name = "PINCODE")
    private String pincode;

    @NotBlank(message = "Father's name is required")
    @Column(name = "FATHER_NAME")
    private String fatherName;

    @Column(name = "MOTHER_NAME")
    private String motherName;

    @Pattern(regexp = "^\\d{10}$", message = "Father's phone must be 10 digits")
    @Column(name = "FATHER_PHONE")
    private String fatherPhone;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Blood group is required")
    @Column(name = "BLOOD_GROUP")
    private BloodGroup bloodGroup;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Student status is required")
    @Column(name = "STATUS")
    private StudentStatus status;

    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<StudentMarks> marks = new ArrayList<>();

    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<Document> documents = new ArrayList<>();

    @Column(name = "PROFILE_COMPLETE")
    private Boolean profileComplete = false;

    // Aadhar Details
    @Column(name = "AADHAR_NUMBER", length = 12)
    @Pattern(regexp = "^$|^\\d{12}$", message = "Aadhar number must be 12 digits")
    private String aadharNumber;

    @Column(name = "AADHAR_NAME")
    private String aadharName;

    @Column(name = "AADHAR_DOB")
    private LocalDate aadharDateOfBirth;

    @Column(name = "AADHAR_ADDRESS", length = 1000)
    private String aadharAddress;

    // Registration Status
    @Column(name = "REGISTRATION_STATUS", nullable = false)
    @Enumerated(EnumType.STRING)
    private RegistrationStatus registrationStatus = RegistrationStatus.IN_PROGRESS; // IN_PROGRESS, COMPLETED, PENDING

    @Column(name = "REGISTRATION_DATE")
    private LocalDate registrationDate;

    @Column(name = "REGISTRATION_COMPLETION_DATE")
    private LocalDate registrationCompletionDate;

    @Column(name = "REGISTRATION_EXPIRY_DATE")
    private LocalDate registrationExpiryDate; // 10 days from registration

    // Progress Tracking
    @Column(name = "PERSONAL_DETAILS_COMPLETE")
    private Boolean personalDetailsComplete = false;

    @Column(name = "EDUCATION_DETAILS_COMPLETE")
    private Boolean educationDetailsComplete = false;

    @Column(name = "DOCUMENT_DETAILS_COMPLETE")
    private Boolean documentDetailsComplete = false;

    @Column(name = "FEES_DETAILS_COMPLETE")
    private Boolean feesDetailsComplete = false;

    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<StudentEducation> educations = new ArrayList<>();

    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<StudentDocument> studentDocuments = new ArrayList<>();

    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<StudentFees> fees = new ArrayList<>();
}