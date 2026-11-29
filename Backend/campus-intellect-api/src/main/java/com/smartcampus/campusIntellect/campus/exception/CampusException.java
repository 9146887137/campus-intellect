package com.smartcampus.campusIntellect.campus.exception;

/**
 * The parent of every failure this package raises on purpose.
 *
 * <p>It exists so a service can wrap its work in one try/catch without swallowing its own
 * decisions. A "not found" or a "code already used" is an answer, already carrying the status the
 * caller should see; only an unexpected failure needs logging and wrapping. One catch for the
 * first kind and one for the second says exactly that, and is why every deliberate failure below
 * extends this.
 */
public abstract class CampusException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected CampusException(String message) {
        super(message);
    }

    protected CampusException(String message, Throwable cause) {
        super(message, cause);
    }
}
