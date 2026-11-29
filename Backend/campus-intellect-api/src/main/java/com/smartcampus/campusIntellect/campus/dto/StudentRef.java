package com.smartcampus.campusIntellect.campus.dto;

/**
 * Just enough of a student to point at them from somewhere else.
 *
 * <p>An enrolled application names the student it became, so a reader can follow the admission
 * through to the record it produced. That link needs an identifier and a number, not the whole
 * student - and certainly not the identity fields a student record carries.
 *
 * @param publicId        the identifier the API exposes
 * @param admissionNumber this product's own code for them, such as DIT-STU-0014
 */
public record StudentRef(String publicId, String admissionNumber) {
}
