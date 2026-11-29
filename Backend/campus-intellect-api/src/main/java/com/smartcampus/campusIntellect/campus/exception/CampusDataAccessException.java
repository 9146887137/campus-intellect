package com.smartcampus.campusIntellect.campus.exception;

/**
 * Something failed that the service did not plan for - the database refused a statement, a
 * mapping was wrong, a connection dropped.
 *
 * <p>Thrown only from the last catch of a service method, with the original kept as the cause so
 * the stack trace survives in the log. The caller is told that the operation failed and nothing
 * more: a constraint name or a SQL fragment in an API response tells an outsider about the
 * schema and tells the user nothing they can act on.
 */
public class CampusDataAccessException extends CampusException {

    private static final long serialVersionUID = 1L;

    public CampusDataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
