package com.jobtracker.backend.controller;

import com.jobtracker.backend.dto.ApiResponse;
import com.jobtracker.backend.dto.InterviewRequest;
import com.jobtracker.backend.dto.InterviewResponse;
import com.jobtracker.backend.dto.InterviewStatusUpdateRequest;
import com.jobtracker.backend.model.InterviewStatus;
import com.jobtracker.backend.service.InterviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping
    public ResponseEntity<ApiResponse<InterviewResponse>> createInterview(@Valid @RequestBody InterviewRequest request) {
        InterviewResponse response = interviewService.createInterview(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Interview scheduled successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<InterviewResponse>>> getInterviews(
            @RequestParam(required = false) InterviewStatus status,
            @RequestParam(required = false) Boolean upcoming) {
        List<InterviewResponse> responses = interviewService.getInterviews(status, upcoming);
        return ResponseEntity.ok(ApiResponse.success(responses, "Interviews retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InterviewResponse>> getInterviewById(@PathVariable Long id) {
        InterviewResponse response = interviewService.getInterviewById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Interview retrieved successfully"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<InterviewResponse>> updateInterview(
            @PathVariable Long id,
            @Valid @RequestBody InterviewRequest request) {
        InterviewResponse response = interviewService.updateInterview(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Interview updated successfully"));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<InterviewResponse>> updateInterviewStatus(
            @PathVariable Long id,
            @Valid @RequestBody InterviewStatusUpdateRequest request) {
        InterviewResponse response = interviewService.updateInterviewStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Interview status updated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteInterview(@PathVariable Long id) {
        interviewService.deleteInterview(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Interview deleted successfully"));
    }
}
