package com.smartcampus.campusIntellect.campus.dto;

import java.time.LocalDate;

/**
 * A person, as campus-core knows them.
 *
 * <p>The little this service needs to show beside an appointment: who they are and how to reach
 * them. Core holds a great deal more - roles, addresses, documents - and none of it is copied
 * here, because a copy is a second version to go wrong.
 *
 * <p>A record rather than a bean: it is read, never edited, and every field is final.
 *
 * @param userId        campus-core BASE_USER.USER_ID
 * @param firstName     given name
 * @param lastName      family name
 * @param fullName      the two together, as core assembles them
 * @param email         their own address, not the institution's
 * @param phone         their own number, not the institution's
 * @param dateOfBirth   as recorded, or null when core holds none
 * @param gender        MALE, FEMALE or OTHER, or null when core holds none
 * @param canSignIn     whether core has given them an account at the identity provider; the id
 *                      itself is deliberately not carried, since nothing here needs it
 * @param photoUrl      where their photograph is, or null when none has been recorded
 */
public record CorePerson(
        Long userId,
        String firstName,
        String lastName,
        String fullName,
        String email,
        String phone,
        LocalDate dateOfBirth,
        String gender,
        boolean canSignIn,
        String photoUrl) {
}
