package com.smartcampus.campusIntellect.campus.exception;

/**
 * A request pointed at something the caller's institute does not have.
 *
 * <p>Separate from {@link ResourceNotFoundException}, which is about the thing being read: this
 * is about a field inside a request that is otherwise well formed, so it answers 400 with the
 * field named rather than 404 for the whole call. The field name is carried so a form can mark
 * the control instead of showing a banner the user has to match up themselves.
 */
public class InvalidReferenceException extends CampusException {

    private static final long serialVersionUID = 1L;

    private final String field;

    /**
     * @param field   the request field that is wrong, as the caller spelled it
     * @param message what is wrong with it, in a sentence a user can read
     */
    public InvalidReferenceException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** The request field this is about. */
    public String getField() {
        return field;
    }
}
