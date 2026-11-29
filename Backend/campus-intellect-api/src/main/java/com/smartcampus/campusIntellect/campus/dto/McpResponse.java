package com.smartcampus.campusIntellect.campus.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

/**
 * The answer to one JSON-RPC call.
 *
 * <p>Exactly one of {@code result} and {@code error} is set, which is what the protocol
 * requires; the two factory methods are the only way to build one, so it cannot carry both.
 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class McpResponse {

    private String jsonrpc = "2.0";

    private Object id;

    private Object result;

    private McpError error;

    public static McpResponse of(Object id, Object result) {
        McpResponse response = new McpResponse();
        response.setId(id);
        response.setResult(result);
        return response;
    }

    public static McpResponse failed(Object id, int code, String message) {
        McpError error = new McpError();
        error.setCode(code);
        error.setMessage(message);

        McpResponse response = new McpResponse();
        response.setId(id);
        response.setError(error);
        return response;
    }

    /** Why a call could not be answered, in the protocol's own shape. */
    @Getter
    @Setter
    public static class McpError {
        private int code;
        private String message;
    }
}
