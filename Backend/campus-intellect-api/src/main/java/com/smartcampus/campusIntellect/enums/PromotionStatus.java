package com.smartcampus.campusIntellect.enums;

public enum PromotionStatus {
    PENDING,        // Promotion decision pending
    PROMOTED,       // Student promoted to next year
    HOLD,           // Promotion on hold (academic issues)
    REPEAT,         // Student needs to repeat the year
    NOT_APPLICABLE  // Not applicable (e.g., final year completed)
}
