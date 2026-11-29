package com.smartcampus.campusIntellect.campus.model;

/** What kind of place is being offered. */
public enum OfferType {

    /** Conditional on something still outstanding, usually a document or a result. */
    PROVISIONAL,

    /** Unconditional. */
    FIRM,

    /** A place if one frees up. */
    WAITLIST
}
