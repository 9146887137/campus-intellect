package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.AdmissionFunnelResponse;
import com.smartcampus.campusIntellect.campus.dto.McpRequest;
import com.smartcampus.campusIntellect.campus.dto.McpResponse;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.ApplicationDocumentService;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link McpServiceImpl}.
 *
 * <p>What matters here is the contract a client depends on: the envelope is JSON-RPC, the
 * catalogue describes its arguments, and a tool answers in all three registers at once -
 * words, a page to frame, and a program to draw. A client that renders would be left with
 * nothing if the third were ever dropped, and would not notice until a card went blank.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class McpServiceImplTest {

    @Mock
    private AdmissionApplicationService applications;

    @Mock
    private StudentService students;

    @Mock
    private ApplicationDocumentService documents;

    private McpServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new McpServiceImpl(applications, students, documents,
                new LetterTemplateServiceImpl());

        AdmissionFunnelResponse funnel = new AdmissionFunnelResponse();
        funnel.setCycleName("Admissions 2026");
        funnel.setTotal(4);
        funnel.setEnrolled(3);
        funnel.setClosed(1);

        AdmissionFunnelResponse.StageCount enrolled = new AdmissionFunnelResponse.StageCount();
        enrolled.setStage("ENROLLED");
        enrolled.setApplications(3);
        funnel.setStages(List.of(enrolled));

        when(applications.funnel(any())).thenReturn(funnel);
    }

    @Test
    @DisplayName("a call that is not JSON-RPC is refused, not guessed at")
    void itRefusesWhatIsNotJsonRpc() {
        McpRequest request = new McpRequest();
        request.setMethod("tools/list");

        McpResponse response = service.handle(request);

        assertThat(response.getError()).isNotNull();
        assertThat(response.getError().getCode()).isEqualTo(-32600);
    }

    @Test
    @DisplayName("initialize says which protocol it speaks and what it is")
    void itIntroducesItself() {
        McpResponse response = service.handle(call("initialize", null));

        Map<?, ?> result = (Map<?, ?>) response.getResult();
        assertThat(result.get("protocolVersion")).isEqualTo("2024-11-05");
        assertThat(((Map<?, ?>) result.get("serverInfo")).get("name")).isEqualTo("campus-intellect");
    }

    @Test
    @DisplayName("every tool describes its arguments, so a stranger can call it")
    void theCatalogueDescribesItself() {
        McpResponse response = service.handle(call("tools/list", null));

        Map<?, ?> result = (Map<?, ?>) response.getResult();
        List<?> tools = (List<?>) result.get("tools");

        assertThat(tools).hasSize(3);
        for (Object entry : tools) {
            Map<?, ?> tool = (Map<?, ?>) entry;
            assertThat(tool.get("name")).isNotNull();
            assertThat(tool.get("description")).isNotNull();
            Map<?, ?> schema = (Map<?, ?>) tool.get("inputSchema");
            assertThat(schema.get("properties")).isNotNull();
        }
    }

    @Test
    @DisplayName("a tool answers in words, as a page, and as a program to draw")
    void aToolAnswersThreeWays() {
        McpResponse response = service.handle(call("tools/call",
                Map.of("name", "admissions_funnel", "arguments", Map.of())));

        Map<?, ?> result = (Map<?, ?>) response.getResult();
        List<?> content = (List<?>) result.get("content");

        assertThat(content).hasSize(3);

        Map<?, ?> spoken = (Map<?, ?>) content.get(0);
        assertThat(spoken.get("type")).isEqualTo("text");
        assertThat((String) spoken.get("text")).contains("Admissions 2026").contains("4 applications");

        Map<?, ?> page = (Map<?, ?>) ((Map<?, ?>) content.get(1)).get("resource");
        assertThat(page.get("mimeType")).isEqualTo("text/html");
        assertThat((String) page.get("text")).contains("Enrolled").contains("<style>");

        Map<?, ?> program = (Map<?, ?>) ((Map<?, ?>) content.get(2)).get("resource");
        assertThat(program.get("mimeType")).isEqualTo("application/vnd.openui");
        /* The renderer's entry point, or nothing is drawn at all. */
        assertThat((String) program.get("text")).startsWith("root = Stack(");
        assertThat((String) program.get("text")).contains("KpiCards").contains("\"Enrolled\", \"3\"");
    }

    @Test
    @DisplayName("the figures come back as data as well, for a caller that computes")
    void itAnswersWithStructuredContent() {
        McpResponse response = service.handle(call("tools/call",
                Map.of("name", "admissions_funnel", "arguments", Map.of())));

        Map<?, ?> result = (Map<?, ?>) response.getResult();
        Map<?, ?> structured = (Map<?, ?>) result.get("structuredContent");

        assertThat(structured.get("total")).isEqualTo(4L);
        assertThat(structured.get("enrolled")).isEqualTo(3L);
    }

    @Test
    @DisplayName("a tool nobody has is an error the caller can act on")
    void anUnknownToolIsRefused() {
        McpResponse response = service.handle(call("tools/call", Map.of("name", "nonsense")));

        assertThat(response.getError()).isNotNull();
        assertThat(response.getError().getCode()).isEqualTo(-32602);
        assertThat(response.getError().getMessage()).contains("nonsense");
    }

    @Test
    @DisplayName("a method this server does not implement says so")
    void anUnknownMethodIsRefused() {
        McpResponse response = service.handle(call("resources/list", null));

        assertThat(response.getError().getCode()).isEqualTo(-32601);
    }

    @Test
    @DisplayName("a notification is noted, not answered")
    void aNotificationGetsNoAnswer() {
        McpRequest request = new McpRequest();
        request.setJsonrpc("2.0");
        request.setMethod("notifications/initialized");

        /* No id, so the protocol says no response - and the official SDK sends this one
           the moment a handshake completes. */
        assertThat(service.handle(request)).isNull();
    }

    private McpRequest call(String method, Map<String, Object> params) {
        McpRequest request = new McpRequest();
        request.setJsonrpc("2.0");
        request.setId(1);
        request.setMethod(method);
        request.setParams(params);
        return request;
    }
}
