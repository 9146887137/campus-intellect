package com.smartcampus.campusIntellect.campus.exception;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns the failures this module raises into responses.
 *
 * <p>Scoped to the new campus packages so it cannot change how the older controllers answer.
 *
 * <p>The body is the same shape every time - status, code, message, timestamp - because a client
 * that has to guess the shape of an error ends up showing the user a stack trace. Nothing
 * internal goes in it: the message is written for whoever reads it on screen, and the detail
 * goes to the log.
 */
// Ahead of the application's own advice, which has no package restriction and would
// otherwise answer first - turning a duplicate code into a 500 instead of a 409.
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.smartcampus.campusIntellect.campus")
public class CampusExceptionHandler {

    private static final Logger logger = LogManager.getLogger(CampusExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException exception) {
        logger.warn("Not found: {}", exception.getMessage());
        return build(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", exception.getMessage());
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicate(DuplicateResourceException exception) {
        logger.warn("Duplicate: {}", exception.getMessage());
        return build(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", exception.getMessage());
    }

    @ExceptionHandler(CampusAuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuthentication(CampusAuthenticationException exception) {
        logger.warn("Caller could not be identified: {}", exception.getMessage());
        return build(HttpStatus.UNAUTHORIZED, "NOT_AUTHENTICATED", exception.getMessage());
    }

    /**
     * Campus-core is down.
     *
     * <p>503 rather than 500: the request was fine and will work once core is back, and a client
     * may reasonably retry it. A 500 tells it to give up.
     */
    @ExceptionHandler(CoreUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleCoreDown(CoreUnavailableException exception) {
        logger.error("campus-core unreachable", exception);
        return build(HttpStatus.SERVICE_UNAVAILABLE, "CORE_UNAVAILABLE",
                "The user service is unavailable. Try again shortly.");
    }

    /**
     * Someone else saved the same row first.
     *
     * <p>409, because the caller's edit was built on a version that no longer exists. Re-reading
     * and reapplying is the fix, and silently overwriting would lose the other edit.
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> handleStaleUpdate(ObjectOptimisticLockingFailureException exception) {
        logger.warn("Concurrent update rejected: {}", exception.getMessage());
        return build(HttpStatus.CONFLICT, "STALE_UPDATE",
                "Somebody else changed this while you were editing. Reload and try again.");
    }

    /**
     * A request that failed validation.
     *
     * <p>The offending fields are named, because "invalid request" leaves the caller to guess
     * which of twelve fields was wrong.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleInvalid(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            fields.put(error.getField(), error.getDefaultMessage());
        }

        logger.warn("Validation failed: {}", fields);
        Map<String, Object> body = body(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Some fields are not valid.");
        body.put("fields", fields);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /**
     * A list payload whose rows failed validation.
     *
     * <p>Spring reports a {@code @Valid} body that is a list through a different exception
     * from one that is an object, and its own answer names no field at all - a caller sending
     * ten qualifications would be told only that one of them was wrong. Answered in the same
     * shape as the single-object case, with the row and the field in the key, so a form can
     * put the message against the box that is wrong.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidList(
            HandlerMethodValidationException exception) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (MessageSourceResolvable error : exception.getAllErrors()) {
            if (error instanceof FieldError field) {
                fields.put(field.getField(), field.getDefaultMessage());
            } else {
                fields.put(pathOf(error), error.getDefaultMessage());
            }
        }

        logger.warn("Validation failed: {}", fields);
        Map<String, Object> body = body(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Some fields are not valid.");
        body.put("fields", fields);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /**
     * Which field a constraint violation was about.
     *
     * <p>The codes a violation carries end with the property path - {@code cgpa},
     * {@code rows[1].cgpa} - and the last one is the most specific. Where there is none, the
     * message is filed under the body itself rather than dropped.
     */
    private String pathOf(MessageSourceResolvable error) {
        String[] codes = error.getCodes();
        if (codes == null || codes.length == 0) {
            return "request";
        }

        String code = codes[codes.length - 1];
        int dot = code.lastIndexOf('.');
        return dot < 0 ? code : code.substring(dot + 1);
    }

    /**
     * A request that named something this institute does not have.
     *
     * <p>Answered in the same shape as a bean-validation failure, down to the error code, so a
     * form has one way of showing a field-level message rather than two.
     */
    @ExceptionHandler(InvalidReferenceException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidReference(InvalidReferenceException exception) {
        logger.warn("Invalid reference in field {}: {}", exception.getField(), exception.getMessage());

        Map<String, Object> body = body(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Some fields are not valid.");
        body.put("fields", Map.of(exception.getField(), exception.getMessage()));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /**
     * The assistant could not be reached.
     *
     * <p>503, and deliberately not 500: nothing is broken. A suggestion is an extra, the record
     * saves the same way without one, and a screen that gets this should say so quietly and
     * carry on.
     */
    @ExceptionHandler(AiUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleAiDown(AiUnavailableException exception) {
        logger.warn("The assistant is unavailable: {}", exception.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE", exception.getMessage());
    }

    /**
     * A filter that could not be used.
     *
     * <p>Reported against the {@code filter} parameter in the same shape as a field-level
     * validation failure, so a caller handles one kind of 400 rather than two.
     */
    @ExceptionHandler(InvalidFilterException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidFilter(InvalidFilterException exception) {
        logger.warn("Invalid filter: {}", exception.getMessage());

        Map<String, Object> body = body(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Some fields are not valid.");
        body.put("fields", Map.of("filter", exception.getMessage()));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /**
     * A failure the service did not plan for.
     *
     * <p>Logged with its cause, because this is the only kind nobody has looked at yet. The
     * response says the operation failed and no more - the cause is for the log, not for a
     * caller who can do nothing with a constraint name.
     */
    @ExceptionHandler(CampusDataAccessException.class)
    public ResponseEntity<Map<String, Object>> handleDataAccess(CampusDataAccessException exception) {
        logger.error("Unexpected failure: {}", exception.getMessage(), exception);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", exception.getMessage());
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(body(status, code, message));
    }

    private Map<String, Object> body(HttpStatus status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status.value());
        body.put("errorCode", code);
        body.put("message", message);
        body.put("timestamp", LocalDateTime.now().toString());
        return body;
    }
}
