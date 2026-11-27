package com.smartcampus.campusIntellect.repository.impl;

import com.smartcampus.campusIntellect.repository.ContentPromptKeyRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation that provides allowed content-generation prompt keys.
 * Add new keys here when introducing new prompt templates (e.g. department_description, event_agenda).
 */
@Repository
public class ContentPromptKeyRepositoryImpl implements ContentPromptKeyRepository {

    private static final Set<String> ALLOWED_KEYS = Set.of(
            "department_description",
            "event_agenda"
    );

    @Override
    public List<String> findAllAllowedPromptKeys() {
        return ALLOWED_KEYS.stream().sorted().collect(Collectors.toList());
    }

    @Override
    public boolean isAllowed(String promptKey) {
        return promptKey != null && ALLOWED_KEYS.contains(promptKey.trim());
    }
}
