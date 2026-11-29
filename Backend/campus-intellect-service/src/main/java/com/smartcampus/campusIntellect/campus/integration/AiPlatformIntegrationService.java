package com.smartcampus.campusIntellect.campus.integration;

import java.util.Map;

/**
 * The one way this service talks to the AI platform.
 *
 * <p>Behind an interface because what is on the other side is a separate product with its own
 * release cycle: when its API moves, one implementation changes and nothing else does.
 *
 * <p>The prompts themselves are not here. They live in the platform, where somebody can read
 * and reword them without a release of this service - which is the point of a prompt being
 * data. This only names the one it wants.
 */
public interface AiPlatformIntegrationService {

    /**
     * Runs a stored prompt and returns what the model wrote.
     *
     * @param promptName the prompt's name in the platform, such as
     *                   {@code campus.department.description}
     * @param promptData the values its template expects
     * @return the generated text
     * @throws com.smartcampus.campusIntellect.campus.exception.AiUnavailableException
     *         if the platform is switched off, unreachable, has no such prompt, or answered
     *         with something that is not a completion
     */
    String complete(String promptName, Map<String, Object> promptData);

    /**
     * Whether the platform is configured and switched on.
     *
     * <p>So a screen can leave the button out rather than offer one that always fails.
     *
     * @return true when a suggestion is worth asking for
     */
    boolean isAvailable();
}
