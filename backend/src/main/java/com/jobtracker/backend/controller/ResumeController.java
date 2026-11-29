package com.jobtracker.backend.controller;

import com.jobtracker.backend.dto.ApiResponse;
import com.jobtracker.backend.dto.ResumeResponse;
import com.jobtracker.backend.service.ResumeService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller for Resume Management in ApplyWise AI.
 * Handles uploading, retrieving, activating, downloading, and deleting PDF resumes.
 */
@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ResumeResponse>> uploadResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "setActive", defaultValue = "true") boolean setActive
    ) {
        ResumeResponse response = resumeService.uploadResume(file, setActive);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Resume uploaded and processed successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ResumeResponse>>> getAllResumes() {
        List<ResumeResponse> list = resumeService.getAllResumes();
        return ResponseEntity.ok(ApiResponse.success(list, "Resumes retrieved successfully"));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<ResumeResponse>> getActiveResume() {
        ResumeResponse response = resumeService.getActiveResume();
        return ResponseEntity.ok(ApiResponse.success(response, "Active resume retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ResumeResponse>> getResumeById(@PathVariable Long id) {
        ResumeResponse response = resumeService.getResumeById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Resume details retrieved successfully"));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<ResumeResponse>> activateResume(@PathVariable Long id) {
        ResumeResponse response = resumeService.activateResume(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Resume version activated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteResume(@PathVariable Long id) {
        resumeService.deleteResume(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Resume deleted successfully"));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long id) {
        ResumeService.ResourceAndMetadata data = resumeService.downloadResume(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + data.fileName() + "\"")
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(data.fileSize()))
                .body(data.resource());
    }
}
