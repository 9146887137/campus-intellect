package com.smartcampus.campusIntellect.campus.integration;

import com.smartcampus.campusIntellect.campus.model.StaffCategory;

import java.time.LocalDate;

/**
 * Puts the people this service appoints into campus-core, which owns people.
 *
 * <p>An appointment made here is an employment record; the person behind it has to exist once
 * for the whole platform, with one identity, one set of roles and eventually one login. Core
 * holds that, so this service mirrors rather than copies: it sends what it knows and keeps only
 * the id that comes back.
 *
 * <p>Every call is keyed on the staff record's own public id, and core upserts on that key, so
 * sending the same appointment twice links the same person rather than making a second one.
 * That is what makes a retry safe after a failure, and a retry is the only recovery this needs.
 */
public interface CoreIdentityService {

    /**
     * Creates or refreshes the person behind an appointment, with their role at the institution.
     *
     * @param identity who they are and what they have been appointed as
     * @return the campus-core user id now behind the appointment
     * @throws com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException
     *         if core could not be reached or refused the call
     */
    Long mirrorStaff(StaffIdentity identity);

    /**
     * Creates or refreshes the person behind an enrolment, as a student of the institution.
     *
     * <p>Called at enrolment and not before. An applicant is not a member of the institution,
     * and a core person for everybody who enquired would be an account for everybody who
     * enquired - which is a security problem rather than a convenience.
     *
     * @param identity who they are and what they have been admitted to
     * @return the campus-core user id now behind the student
     * @throws com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException
     *         if core could not be reached or refused the call
     */
    Long mirrorStudent(StudentIdentity identity);

    /**
     * Asks campus-core to give somebody a sign-in account and invite them to set a password.
     *
     * <p>Core owns the identity provider and the admin credentials for it; this service only
     * asks. No password, link or token comes back - the invitation goes to the person, and what
     * returns is whether it was sent.
     *
     * @param coreUserId the campus-core user id behind the appointment
     * @return what core did, for the caller to show
     * @throws com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException
     *         if core could not be reached
     */
    Invitation inviteToSignIn(Long coreUserId);

    /**
     * What core said about an invitation.
     *
     * @param hasAccount whether the person now has a sign-in account
     * @param sent       whether the invitation itself went out
     * @param message    a sentence for an administrator, never a credential
     */
    record Invitation(boolean hasAccount, boolean sent, String message) {
    }

    /**
     * What core is told about a member of staff.
     *
     * <p>A record of its own rather than the request DTO: the API's shape is the API's, and the
     * fields core wants are not the fields a form sends. Keeping them apart means a change to
     * either does not quietly reshape the other.
     *
     * @param staffPublicId    this service's own id for the appointment - the upsert key
     * @param firstName        given name
     * @param middleName       middle name, or null
     * @param lastName         family name
     * @param dateOfBirth      as recorded, or null
     * @param gender           MALE, FEMALE or OTHER, or null
     * @param personalEmail    their own address, or null
     * @param personalPhone    their own number, or null
     * @param category         the kind of post, which decides the role core grants
     * @param employeeCode     carried as the role's code, so core can show it beside the role
     * @param designation      the post held
     * @param departmentName   the department they belong to, or null
     * @param qualification    highest qualification, or null
     * @param specialization   field of specialisation, or null
     * @param joiningDate      the appointment date
     * @param institutionCode  the institution's code, which core attaches the role to
     * @param institutionName  the institution's name, used when core has to provision a stub
     * @param photoUrl         where their photograph is, or null
     */
    /**
     * A student, as campus-core needs them.
     *
     * <p>Taken from the application that produced them, which is the only record of who they
     * are at the moment they become a student.
     *
     * @param studentPublicId  this product's own identifier, which core stores to match on
     * @param admissionNumber  what the institution calls them
     * @param programName      what they are admitted to, for a reader of core
     */
    record StudentIdentity(
            String studentPublicId,
            String firstName,
            String lastName,
            LocalDate dateOfBirth,
            String gender,
            String personalEmail,
            String personalPhone,
            String admissionNumber,
            String programName,
            LocalDate admissionDate,
            String institutionCode,
            String institutionName) {
    }

    record StaffIdentity(
            String staffPublicId,
            String firstName,
            String middleName,
            String lastName,
            LocalDate dateOfBirth,
            String gender,
            String personalEmail,
            String personalPhone,
            StaffCategory category,
            String employeeCode,
            String designation,
            String departmentName,
            String qualification,
            String specialization,
            LocalDate joiningDate,
            String institutionCode,
            String institutionName,
            String photoUrl) {
    }
}
