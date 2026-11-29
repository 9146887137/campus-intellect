package com.smartcampus.campusIntellect.campus.model;

/**
 * Whether a file has been checked for malware.
 *
 * <p>{@code SKIPPED} is the honest state where no scanner is configured: it says nobody
 * looked, which is different from saying the file is clean.
 */
public enum FileScanStatus {
    PENDING,
    CLEAN,
    INFECTED,
    SKIPPED
}
