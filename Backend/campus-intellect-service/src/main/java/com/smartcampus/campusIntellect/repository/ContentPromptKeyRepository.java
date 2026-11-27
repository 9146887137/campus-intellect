package com.smartcampus.campusIntellect.repository;

import java.util.List;

/**
 * Repository for allowed content-generation prompt keys.
 * Used to validate promptKey before generating content.
 */
public interface ContentPromptKeyRepository {

    /**
     * Returns all allowed prompt template keys (e.g. department_description, event_agenda).
     */
    List<String> findAllAllowedPromptKeys();

    /**
     * Returns true if the given key is allowed.
     */
    boolean isAllowed(String promptKey);
}
