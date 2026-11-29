package com.smartcampus.campusIntellect.campus.exception;

/**
 * The caller's filter could not be used.
 *
 * <p>Either it is not valid FIQL, or it names a field this list does not offer. Both are the
 * caller's to fix, so this answers 400 against the {@code filter} parameter rather than 500.
 *
 * <p>A field that is not on the allow-list is reported as unknown rather than refused as
 * forbidden: which columns exist is not something an API should confirm to someone guessing.
 */
public class InvalidFilterException extends CampusException {

    private static final long serialVersionUID = 1L;

    public InvalidFilterException(String message) {
        super(message);
    }
}
