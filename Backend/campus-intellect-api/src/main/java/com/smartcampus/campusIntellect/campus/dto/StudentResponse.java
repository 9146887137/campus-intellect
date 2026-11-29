package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.AdmissionType;
import com.smartcampus.campusIntellect.campus.model.StudentStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * One enrolled student.
 *
 * <p>Carries the programme they are on, because that is how a student relates to a department -
 * there is no department column on the enrolment.
 */
@Getter
@Setter
public class StudentResponse {

    private String publicId;
    private Long userId;
    /** This product's own code for the student, such as DIT-STU-0007. */
    private String studentCode;

    /** The institution's own registration number, where it brought one. */
    private String registrationNumber;

    private String rollNumber;
    private String programPublicId;
    private String programName;
    private Integer currentYearOfStudy;
    private LocalDate admissionDate;
    private StudentStatus status;

    /** Their name, from campus-core, which owns people. Null when core could not be asked. */
    private String fullName;

    /** The department behind their programme, which is how students are grouped. */
    private String departmentPublicId;
    private String departmentName;

    private String batchPublicId;
    private String batchName;
    private AdmissionType admissionType;
    private Integer yearOfStudy;

    /**
     * The last four digits of their Aadhaar, and nothing more.
     *
     * <p>Enough for an administrator to tell two records apart; not an identity document. The
     * full number is never returned by this API.
     */
    private String aadhaarLastFour;

    private String panNumber;
    private String personalEmail;
    private String personalPhone;

    private Boolean hosteller;
    private Boolean usesTransport;

    /** The application they came from, where they came through admissions. */
    private String applicationPublicId;

    /**
     * Where they live.
     *
     * <p>Filled on a single read, left out of a list: forty students' addresses to draw a
     * table of names is forty rows nobody asked for.
     */
    private java.util.List<AddressResponse> addresses;

    private Long rowVersion;
}
