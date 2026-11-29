package com.smartcampus.campusIntellect.campus.exception;

/** The request carries no caller campus-core will vouch for. Answered as 401. */
public class CampusAuthenticationException extends CampusException {

    private static final long serialVersionUID = 1L;

    public CampusAuthenticationException(String message) {
        super(message);
    }

    public CampusAuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
