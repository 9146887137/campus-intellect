package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;
import lombok.ToString;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.smartcampus.campusIntellect.enums.InstitutionStatus;
import com.smartcampus.campusIntellect.enums.InstitutionType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


@Entity
@Table(name = "INSTITUTION")
@Data
@EqualsAndHashCode(callSuper = false)
// @NamedQuery(
//     name = "findByUniqueId",
//     query = "SELECT i FROM Institution i WHERE i.uniqueId = :uniqueId")
@NamedQuery(
    name = "findByInstitutionCode",
    query = "SELECT i FROM Institution i WHERE i.institutionCode = :institutionCode")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Institution extends Base{
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "UNIQUE_ID", unique = true, nullable = true)
    private String uniqueId;
    
    @NotBlank(message = "Institution name is required")
    @Column(name = "NAME", nullable = false)
    private String name;
    

    @Column(name = "INSTITUTION_CODE", unique = true, nullable = true)
    private String institutionCode;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "Institution type is required")
    @Column(name = "TYPE")
    private InstitutionType type; // SCHOOL, COLLEGE, UNIVERSITY
    
    @NotBlank(message = "Address is required")
    @Column(name = "ADDRESS")
    private String address;
    
    @Column(name = "CITY")
    private String city;

    @Column(name = "DIVISION")
    private String division;

    @Column(name = "REGION")
    private String region;

    @Column(name = "POST_OFFICE")
    private String postOffice;

    @Column(name = "STATE")
    private String state;

    @Column(name = "COUNTRY")
    private String country;

    @Column(name = "PINCODE")
    private String pincode;

    @Column(name = "LATITUDE")
    private Double latitude;

    @Column(name = "LONGITUDE")
    private Double longitude;
    
    @Email(message = "Invalid email format")
    @Column(name = "EMAIL")
    private String email;
    
    @Pattern(regexp = "^\\d{10,15}$", message = "Phone number must be 10-15 digits")
    @Column(name = "PHONE_NUMBER")
    private String phoneNumber;
    
    @Column(name = "WEBSITE")
    private String website;
    @Column(name = "PRINCIPAL_NAME")
    private String principalName;
    @Column(name = "PRINCIPAL_EMAIL")
    private String principalEmail;
    @Column(name = "PRINCIPAL_PHONE")
    private String principalPhone;
    
    @Enumerated(EnumType.STRING)
    @NotNull(message = "Institution status is required")
    @Column(name = "STATUS")
    private InstitutionStatus status;
    
    @Column(name = "DESCRIPTION")
    private String description;
    
    @Column(name = "LOGO_PATH")
    private String logoPath;

    // ── Payment / UPI Configuration ─────────────────────────────────────────
    @Column(name = "RAZORPAY_KEY_ID")
    private String razorpayKeyId;

    @Column(name = "RAZORPAY_KEY_SECRET")
    private String razorpayKeySecret;

    @Column(name = "DEFAULT_UPI_ID")
    private String defaultUpiId;
    
    @JsonIgnore
    @OneToMany(mappedBy = "institution", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @ToString.Exclude 
    private List<Department> departments;
    
    @OneToMany(mappedBy = "institution", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ClassInfo> classes;
    
    @OneToMany(mappedBy = "institution", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Teacher> teachers;
} 