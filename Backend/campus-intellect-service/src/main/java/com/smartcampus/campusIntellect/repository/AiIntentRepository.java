package com.smartcampus.campusIntellect.repository;

import com.smartcampus.campusIntellect.model.AiIntent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AiIntentRepository extends JpaRepository<AiIntent, Long> {

    List<AiIntent> findByIsActiveTrueOrderByPriorityDesc();

    Optional<AiIntent> findByEntityAndIntent(String entity, String intent);

    List<AiIntent> findAllByIsActiveTrueOrderByPriorityDesc();

    /** When keyword match missed but LLM returned a template route, resolve metadata by route. */
    Optional<AiIntent> findFirstByTemplateRouteAndIsActiveTrueOrderByPriorityDesc(String templateRoute);
}
