package com.jobtracker.backend.controller;

import com.jobtracker.backend.dto.*;
import com.jobtracker.backend.model.QuestionCategory;
import com.jobtracker.backend.service.InterviewPrepService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for AI Interview Preparation.
 * Provides question generation, sample answers, bookmarking, and candidate mastery tracking.
 */
@RestController
@RequestMapping("/api/interview-prep")
@RequiredArgsConstructor
public class InterviewPrepController {

    private final InterviewPrepService interviewPrepService;

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<List<QuestionDto>>> generateQuestions(
            @Valid @RequestBody(required = false) QuestionGenerateRequest request
    ) {
        if (request == null) {
            request = new QuestionGenerateRequest();
        }
        List<QuestionDto> questions = interviewPrepService.generateQuestions(request);
        return ResponseEntity.ok(ApiResponse.success(questions, "Interview questions generated successfully"));
    }

    @PostMapping("/questions")
    public ResponseEntity<ApiResponse<QuestionDto>> saveQuestion(
            @Valid @RequestBody QuestionSaveRequest request
    ) {
        QuestionDto saved = interviewPrepService.saveQuestion(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(saved, "Question bookmarked successfully"));
    }

    @GetMapping("/questions")
    public ResponseEntity<ApiResponse<List<QuestionDto>>> getSavedQuestions(
            @RequestParam(required = false) QuestionCategory category,
            @RequestParam(required = false) Boolean bookmarked,
            @RequestParam(required = false) Boolean mastered
    ) {
        List<QuestionDto> list = interviewPrepService.getSavedQuestions(category, bookmarked, mastered);
        return ResponseEntity.ok(ApiResponse.success(list, "Saved questions retrieved successfully"));
    }

    @PatchMapping("/questions/{id}")
    public ResponseEntity<ApiResponse<QuestionDto>> updateSavedQuestion(
            @PathVariable Long id,
            @RequestBody QuestionUpdateRequest request
    ) {
        QuestionDto updated = interviewPrepService.updateSavedQuestion(id, request);
        return ResponseEntity.ok(ApiResponse.success(updated, "Question updated successfully"));
    }

    @DeleteMapping("/questions/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSavedQuestion(@PathVariable Long id) {
        interviewPrepService.deleteSavedQuestion(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Question removed from bookmarks successfully"));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<StudyStatsDto>> getStudyStats() {
        StudyStatsDto stats = interviewPrepService.getStudyStats();
        return ResponseEntity.ok(ApiResponse.success(stats, "Study statistics retrieved successfully"));
    }
}
