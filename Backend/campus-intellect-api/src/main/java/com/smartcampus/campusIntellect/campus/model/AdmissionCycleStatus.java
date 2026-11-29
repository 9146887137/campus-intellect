package com.smartcampus.campusIntellect.campus.model;

/** Where an admission cycle is in its own life. */
public enum AdmissionCycleStatus {

    /** Being set up. Nobody may apply yet. */
    DRAFT,

    /** Taking applications. */
    OPEN,

    /** Closed to new applications; the ones already in it carry on. */
    CLOSED,

    /** Called off. Nothing in it proceeds. */
    CANCELLED
}
