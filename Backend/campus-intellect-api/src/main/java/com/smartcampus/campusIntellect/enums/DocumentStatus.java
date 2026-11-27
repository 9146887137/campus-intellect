package com.smartcampus.campusIntellect.enums;

public enum DocumentStatus {
    PENDING,           // Request Submitted - Initial state
    HOD_APPROVED,      // HOD Approval - Approved by HOD
    HOD_REJECTED,      // HOD Rejection - Rejected by HOD
    GENERATED,         // Document Generated - Document has been created
    ISSUED             // Document Issued - Final state, document delivered
}