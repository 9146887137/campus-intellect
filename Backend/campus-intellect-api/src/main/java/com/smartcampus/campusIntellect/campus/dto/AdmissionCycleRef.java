package com.smartcampus.campusIntellect.campus.dto;

/**
 * Just enough of an intake to name it on an application.
 *
 * <p>A list of applications shows which intake each is in, and numbers the next one from the
 * intake's code. Neither needs the whole cycle.
 *
 * @param publicId           the identifier the API exposes
 * @param code               what the institution calls it, which application numbers are built from
 * @param name               what to print
 * @param offerValidityDays  how long an offer from it stands
 */
public record AdmissionCycleRef(String publicId, String code, String name, int offerValidityDays) {
}
