package com.ems.controller;

import com.ems.service.AiAssistantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiAssistantService aiAssistantService;

    @PostMapping("/generate-description")
    public ResponseEntity<?> generateDescription(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(aiAssistantService.generateEventDescription(
                body.getOrDefault("title", "Live Event"),
                body.getOrDefault("category", "Tech"),
                body.getOrDefault("venueName", "")
        ));
    }

    @PostMapping("/recommend")
    public ResponseEntity<?> recommend(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(aiAssistantService.recommendEvents(
                body.getOrDefault("query", "upcoming events")
        ));
    }
}