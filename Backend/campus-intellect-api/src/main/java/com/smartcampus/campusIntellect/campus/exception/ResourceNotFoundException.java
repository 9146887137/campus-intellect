package com.smartcampus.campusIntellect.campus.exception;

/** Nothing of that kind with that identifier, in this institute. Answered as 404. */
public class ResourceNotFoundException extends CampusException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
