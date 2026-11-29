package com.jobtracker.backend.controller;

import com.jobtracker.backend.dto.ApiResponse;
import com.jobtracker.backend.dto.ResumeMatchRequest;
import com.jobtracker.backend.dto.ResumeMatchResponse;
import com.jobtracker.backend.exception.BadRequestException;
import com.jobtracker.backend.service.AiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller for ApplyWise AI Career Advisor and Resume Matcher.
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    /**
     * Feature C: Dual-Engine AI Resume Matcher.
     * Evaluates candidate resume against job description and returns structured match metrics.
     */
    @PostMapping("/match")
    public ResponseEntity<ApiResponse<ResumeMatchResponse>> matchResume(
            @RequestBody(required = false) ResumeMatchRequest request
    ) {
        if (request == null) {
            request = new ResumeMatchRequest();
        }
        ResumeMatchResponse response = aiService.matchResume(request);
        return ResponseEntity.ok(ApiResponse.success(response, "Resume match analysis completed successfully"));
    }

    /**
     * Backward-compatible resume tailoring tips based on job description.
     */
    @PostMapping("/resume-tips")
    public ResponseEntity<Map<String, String>> getResumeTips(@RequestBody(required = false) Map<String, String> request) {
        if (request == null || !request.containsKey("jobDescription")) {
            throw new BadRequestException("Request body must contain 'jobDescription'");
        }
        String jobDescription = request.get("jobDescription");
        String tips = aiService.getResumeTips(jobDescription);
        return ResponseEntity.ok(Map.of("tips", tips));
    }
}
