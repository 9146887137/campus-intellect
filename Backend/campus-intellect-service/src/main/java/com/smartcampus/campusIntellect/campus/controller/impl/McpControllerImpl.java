package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.McpController;
import com.smartcampus.campusIntellect.campus.dto.McpRequest;
import com.smartcampus.campusIntellect.campus.dto.McpResponse;
import com.smartcampus.campusIntellect.campus.service.McpService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation of {@link McpController}.
 *
 * <p>A pass-through, as a controller should be: JSON-RPC carries its own errors in the body,
 * so this one neither inspects the call nor turns a failure into a status code. A client that
 * asked for a tool that does not exist gets a 200 with an error object, which is what the
 * protocol says it should get.
 */
@RestController("campusMcpController")
public class McpControllerImpl implements McpController {

    private static final Logger LOG = LogManager.getLogger(McpControllerImpl.class);

    private final McpService mcpService;

    public McpControllerImpl(McpService mcpService) {
        this.mcpService = mcpService;
    }

    @Override
    public ResponseEntity<McpResponse> rpc(McpRequest request) {
        LOG.info("Inside McpControllerImpl method rpc for {}",
            request == null ? null : request.getMethod());

        McpResponse answer = mcpService.handle(request);

        /* A notification is answered with 202 and no body, which is what the Streamable
           HTTP transport expects; a body here would answer something that asked for none. */
        return answer == null
            ? ResponseEntity.accepted().build()
            : ResponseEntity.ok(answer);
    }
}
