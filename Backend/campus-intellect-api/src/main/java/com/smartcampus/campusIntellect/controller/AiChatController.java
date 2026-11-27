package com.smartcampus.campusIntellect.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ai")
public interface AiChatController {

    @PostMapping("/prompt")
    ResponseEntity<Map<String, Object>> processPrompt(@RequestBody Map<String, String> payload);

    @PostMapping("/lecture-assistant")
    ResponseEntity<Map<String, Object>> generateLectureAssistant(@RequestBody Map<String, Object> payload);
}
