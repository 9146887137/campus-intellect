package com.smartcampus.campusIntellect.campus.exception;

/**
 * Campus-core could not be reached.
 *
 * <p>Separate from an authentication failure on purpose: one means the caller is not who they
 * say, the other means we cannot tell. They deserve different status codes and very different
 * advice to whoever is on call.
 */
public class CoreUnavailableException extends CampusException {

    private static final long serialVersionUID = 1L;

    public CoreUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
