package com.smartcampus.campusIntellect.campus.model;

/**
 * Whether the institution has seen the paper behind a claim.
 *
 * <p>An unverified qualification and a verified one are different things, and a screen that
 * hides the difference is misleading in exactly the cases where it matters.
 */
public enum RecordVerification {
    PENDING, VERIFIED, REJECTED, NOT_REQUIRED
}
