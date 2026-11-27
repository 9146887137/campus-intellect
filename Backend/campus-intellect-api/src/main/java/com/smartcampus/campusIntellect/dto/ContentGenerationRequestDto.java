package com.smartcampus.campusIntellect.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for generic content generation (e.g. department description, event agenda).
 * Prompt template is selected by promptKey; entityTitle is substituted in the template.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContentGenerationRequestDto {

    /**
     * Prompt template key (e.g. department_description, event_agenda).
     */
    @NotBlank(message = "Prompt key is required")
    private String promptKey;

    /**
     * Entity title to replace in the prompt (e.g. department name, event title).
     */
    @NotBlank(message = "Entity title is required")
    private String entityTitle;
}
