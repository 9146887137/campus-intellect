package com.smartcampus.campusIntellect.campus.integration.impl;

import com.smartcampus.campusIntellect.campus.exception.AiUnavailableException;
import com.smartcampus.campusIntellect.campus.integration.AiPlatformIntegrationService;
import org.springframework.core.ParameterizedTypeReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementation of {@link AiPlatformIntegrationService}, over the multi-agent platform's
 * {@code /rest/prompts} API.
 *
 * <p>Prompts are found by name, not by id. An id in configuration means every environment needs
 * its own line and a fresh database breaks the feature silently; a name is the same everywhere
 * and the lookup is cached after the first call. An id can still be pinned per prompt where an
 * environment needs one.
 *
 * <p>No institute data beyond what the caller is already looking at is sent, and the platform is
 * never given the caller's token: it is a sibling service, not an authority over this one.
 */
@Service("campusAiPlatformIntegrationService")
public class AiPlatformIntegrationServiceImpl implements AiPlatformIntegrationService {

    private static final Logger logger = LogManager.getLogger(AiPlatformIntegrationServiceImpl.class);

    private static final String PROMPTS_PATH = "/rest/prompts";
    private static final String COMPLETION_PATH = "/rest/prompts/chat-completion";

    private static final String DISABLED = "The assistant is switched off for this installation.";
    private static final String UNREACHABLE = "The assistant did not answer. Try again shortly.";
    private static final String NO_PROMPT = "The assistant has no prompt named %s.";
    private static final String EMPTY_ANSWER = "The assistant returned nothing to use.";

    /** Prompt ids found by name. They do not change while the platform is running. */
    private final Map<String, String> promptIdsByName = new ConcurrentHashMap<>();

    private final RestClient restClient;
    private final boolean enabled;

    public AiPlatformIntegrationServiceImpl(
            RestClient.Builder restClientBuilder,
            @Value("${campus.ai.base-url:http://localhost:8090/multiagent}") String baseUrl,
            @Value("${campus.ai.enabled:true}") boolean enabled,
            @Value("${campus.ai.timeout-seconds:30}") int timeoutSeconds) {

        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestFactory(timeoutsOf(timeoutSeconds))
                .build();
        this.enabled = enabled;

        logger.info("AI platform integration is {} against {} with a {}s timeout",
                enabled ? "enabled" : "disabled", baseUrl, timeoutSeconds);
    }

    /**
     * How long to wait before giving up.
     *
     * <p>A model takes seconds, not milliseconds, so the read timeout is generous - but it is
     * finite. Without one, a platform that accepts the connection and then stops talking would
     * hold a request thread here until somebody restarted something.
     */
    private static ClientHttpRequestFactory timeoutsOf(int seconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(seconds));
        return factory;
    }

    @Override
    public boolean isAvailable() {
        return enabled;
    }

    @Override
    public String complete(String promptName, Map<String, Object> promptData) {
        logger.info("Inside AiPlatformIntegrationServiceImpl method complete for prompt {}", promptName);

        if (!enabled) {
            throw new AiUnavailableException(DISABLED);
        }
        try {
            String promptId = promptIdFor(promptName);
            return firstUsableAnswer(promptId, promptName, promptData);

        } catch (AiUnavailableException expected) {
            throw expected;
        } catch (RestClientException unreachable) {
            logger.error("The AI platform did not answer for prompt {}", promptName, unreachable);
            throw new AiUnavailableException(UNREACHABLE, unreachable);
        }
    }

    /**
     * The id of a prompt, by name, looked up once.
     *
     * @throws AiUnavailableException if the platform has no prompt with that name
     */
    private String promptIdFor(String promptName) {
        String cached = promptIdsByName.get(promptName);
        if (cached != null) {
            return cached;
        }

        List<Map<String, Object>> prompts = restClient.get()
                .uri(PROMPTS_PATH)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });

        String id = prompts == null ? null : prompts.stream()
                .filter(prompt -> promptName.equals(prompt.get("name")))
                .map(prompt -> String.valueOf(prompt.get("id")))
                .findFirst()
                .orElse(null);

        if (id == null) {
            logger.warn("The AI platform has no prompt named {}", promptName);
            throw new AiUnavailableException(String.format(NO_PROMPT, promptName));
        }

        promptIdsByName.put(promptName, id);
        return id;
    }

    /**
     * Runs the prompt, and runs it again if the model said nothing.
     *
     * <p>A model occasionally returns an empty completion - the request succeeded, the
     * platform is healthy, and there is simply no text. Reported as a failure that is a
     * feature that works four times in five, which reads to a user as a broken button rather
     * than as the one unlucky call it was.
     *
     * <p>One retry, not a loop. If the second attempt is empty too, something is wrong with
     * the prompt or the model and saying so is more use than trying all afternoon.
     */
    private String firstUsableAnswer(String promptId, String promptName,
                                     Map<String, Object> promptData) {
        try {
            return contentOf(postCompletion(promptId, promptData), promptName);

        } catch (AiUnavailableException empty) {
            logger.info("The assistant said nothing for prompt {}; asking once more", promptName);
            return contentOf(postCompletion(promptId, promptData), promptName);
        }
    }

    /** Runs the prompt. */
    private Map<String, Object> postCompletion(String promptId, Map<String, Object> promptData) {
        return restClient.post()
                .uri(COMPLETION_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("promptId", promptId, "promptData", promptData))
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
    }

    /**
     * The text out of the platform's answer.
     *
     * <p>Checked rather than trusted: this comes from another service, and a changed shape
     * should be a clear failure here rather than the word "null" appearing in somebody's form.
     */
    @SuppressWarnings("unchecked")
    private String contentOf(Map<String, Object> answer, String promptName) {
        if (answer == null) {
            throw new AiUnavailableException(EMPTY_ANSWER);
        }

        Object error = answer.get("errorMessage");
        if (error != null) {
            logger.warn("The AI platform refused prompt {}: {}", promptName, error);
            throw new AiUnavailableException(UNREACHABLE);
        }

        Object payload = answer.get("response");
        if (!(payload instanceof Map)) {
            throw new AiUnavailableException(EMPTY_ANSWER);
        }

        Object content = ((Map<String, Object>) payload).get("content");
        if (!(content instanceof String text) || text.isBlank()) {
            throw new AiUnavailableException(EMPTY_ANSWER);
        }
        return text.trim();
    }
}
