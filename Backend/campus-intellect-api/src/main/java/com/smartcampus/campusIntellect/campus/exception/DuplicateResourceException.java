package com.smartcampus.campusIntellect.campus.exception;

/** Something unique would collide - a department code already in use. Answered as 409. */
public class DuplicateResourceException extends CampusException {

    private static final long serialVersionUID = 1L;

    public DuplicateResourceException(String message) {
        super(message);
    }
}
