package com.smartcampus.campusIntellect.campus.model;

/** Where the bytes of a file are kept. */
public enum FileStorageProvider {
    S3,
    GCS,
    AZURE_BLOB,
    LOCAL
}
