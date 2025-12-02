package com.coderprofile.codeprofile_backend.controllers;

import com.coderprofile.codeprofile_backend.ai.GeminiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class GeminiController {

    private final GeminiService geminiService;

    @PostMapping("/test")
    public String testGemini(@RequestBody(required = false) String prompt) {
        String p = (prompt == null || prompt.isBlank())
                ? "Write a short AI description in 1 sentence."
                : prompt;
        return geminiService.generateText(p);
    }
}
