package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

/**
 * One call in the Model Context Protocol, which is JSON-RPC 2.0 over HTTP.
 *
 * <p>Deliberately loose about {@code params}: the protocol defines a different shape per
 * method, and a DTO per method would be four classes that exist only to be unwrapped. The
 * service reads what each method needs and refuses what it does not recognise.
 */
@Getter
@Setter
public class McpRequest {

    /** Always "2.0". Anything else is not JSON-RPC and is refused. */
    private String jsonrpc;

    /**
     * What the caller will match the answer against.
     *
     * <p>A string or a number in the protocol, so it is carried as given rather than parsed.
     * Absent on a notification, which expects no answer.
     */
    private Object id;

    /** initialize, tools/list, tools/call, ping. */
    private String method;

    private Map<String, Object> params;
}
