package com.smartcampus.campusIntellect.campus.controller;

import com.smartcampus.campusIntellect.campus.dto.McpRequest;
import com.smartcampus.campusIntellect.campus.dto.McpResponse;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import static com.smartcampus.campusIntellect.campus.util.APIConstants.PermissionConstants.CAMPUSINTELLECT_STUDENT_READ_SEARCH;

/**
 * This institute, as a Model Context Protocol server.
 *
 * <p>One endpoint, because the protocol is JSON-RPC: the method is in the body, not the path.
 * A client calls {@code initialize}, then {@code tools/list} to find out what is here, then
 * {@code tools/call} to run one.
 *
 * <p>Behind the same access token as every other endpoint. A tool is a second doorway onto
 * this institute's data, not a way around the lock on the first.
 */
@RequestMapping(APIConstants.PATH_MCP)
public interface McpController {

    /**
     * Answers one JSON-RPC call.
     *
     * @param request the call
     * @return the answer, carrying a result or an error
     */
    @Operation(summary = "Model Context Protocol endpoint",
        description = "JSON-RPC 2.0. Supports initialize, ping, tools/list and tools/call. "
            + "Every tool result carries a text answer, an HTML resource to render, and the "
            + "figures as structured content.",
        security = {@SecurityRequirement(name = APIConstants.DEFAULT_SCHEME,
            scopes = {CAMPUSINTELLECT_STUDENT_READ_SEARCH})},
        tags = {"MCP"})
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = APIConstants.RESP_OK,
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = McpResponse.class))),
        @ApiResponse(responseCode = "401", description = APIConstants.RESP_UNAUTHORIZED),
        @ApiResponse(responseCode = "500", description = APIConstants.RESP_SERVER_ERROR)})
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<McpResponse> rpc(@RequestBody McpRequest request);
}
