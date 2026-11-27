package com.smartcampus.campusIntellect.controller.impl;

import com.smartcampus.campusIntellect.controller.ContentGenerationController;
import com.smartcampus.campusIntellect.dto.ContentGenerationRequestDto;
import com.smartcampus.campusIntellect.dto.ContentGenerationResponseDto;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.service.ContentGenerationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController("contentGenerationController")
@RequestMapping("/content-generation")
public class ContentGenerationControllerImpl implements ContentGenerationController {

    private static final Logger log = LoggerFactory.getLogger(ContentGenerationControllerImpl.class);

    private final ContentGenerationService contentGenerationService;

    public ContentGenerationControllerImpl(ContentGenerationService contentGenerationService) {
        this.contentGenerationService = contentGenerationService;
    }

    @Override
    public ResponseEntity<ResponseDto<ContentGenerationResponseDto>> generate(
            @Valid @RequestBody ContentGenerationRequestDto request) {
        log.debug("Content generation request: promptKey={}, entityTitle={}",
                request.getPromptKey(), request.getEntityTitle());
        try {
            ContentGenerationResponseDto response = contentGenerationService.generate(
                    request.getPromptKey(), request.getEntityTitle());
            return ResponseEntity.ok(
                    new ResponseDto<>(response, HttpStatus.OK.value(), "Content generated successfully"));
        } catch (Exception e) {
            log.error("Content generation failed", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    new ResponseDto<>(null, HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Content generation failed: " + e.getMessage()));
        }
    }
}
