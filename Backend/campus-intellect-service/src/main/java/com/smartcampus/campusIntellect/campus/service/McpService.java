package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.McpRequest;
import com.smartcampus.campusIntellect.campus.dto.McpResponse;

/**
 * This institute, as a Model Context Protocol server.
 *
 * <p>The protocol is JSON-RPC 2.0: a client asks what tools exist and then calls one. What
 * makes it worth having over the plain REST API is that a tool describes itself - its
 * arguments, in JSON Schema - so a caller that has never seen this product can use it, and
 * that a tool answers with something to render as well as something to read.
 *
 * <p>Every tool answers for the caller's own institute, taken from the access token, exactly
 * as the REST endpoints do. A tool is a different doorway onto the same data, not a way
 * around the rules on the door.
 */
public interface McpService {

    /**
     * Answers one JSON-RPC call.
     *
     * @param request the call, as the client sent it
     * @return the answer, carrying either a result or an error - never both, or null for a
     *         notification, which the protocol says gets no answer at all
     */
    McpResponse handle(McpRequest request);
}
