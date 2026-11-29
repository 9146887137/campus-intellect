package com.smartcampus.campusIntellect.campus.exception;

/**
 * The AI platform could not be reached, or would not answer.
 *
 * <p>Separate from every other failure because of what the caller should do about it: a
 * suggestion that did not arrive is not a broken screen. The record is saved the same way with
 * or without one, so this answers 503 and the interface carries on without the text.
 */
public class AiUnavailableException extends CampusException {

    private static final long serialVersionUID = 1L;

    public AiUnavailableException(String message) {
        super(message);
    }

    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
