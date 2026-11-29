package com.jobtracker.backend.controller;

import com.jobtracker.backend.dto.ApiResponse;
import com.jobtracker.backend.dto.ApplicationRequest;
import com.jobtracker.backend.dto.ApplicationResponse;
import com.jobtracker.backend.dto.PagedResponse;
import com.jobtracker.backend.dto.StatusUpdateRequest;
import com.jobtracker.backend.model.ApplicationStatus;
import com.jobtracker.backend.model.JobType;
import com.jobtracker.backend.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @GetMapping
    public ResponseEntity<ApiResponse<?>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) JobType jobType,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "applicationDate") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        if (page != null || search != null || status != null || jobType != null) {
            int pageNumber = page != null ? page : 0;
            int pageSize = size != null ? size : 10;
            PagedResponse<ApplicationResponse> paged = applicationService.searchApplications(
                    search, status, jobType, pageNumber, pageSize, sortBy, sortDir
            );
            return ResponseEntity.ok(ApiResponse.success(paged, "Applications retrieved successfully"));
        }

        List<ApplicationResponse> list = applicationService.getAllApplications();
        return ResponseEntity.ok(ApiResponse.success(list, "All applications retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ApplicationResponse>> getById(@PathVariable Long id) {
        ApplicationResponse response = applicationService.getApplicationById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Application details retrieved"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ApplicationResponse>> create(@Valid @RequestBody ApplicationRequest request) {
        ApplicationResponse response = applicationService.createApplication(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Application created successfully"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ApplicationResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationRequest request
    ) {
        ApplicationResponse response = applicationService.updateApplication(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Application updated successfully"));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request
    ) {
        ApplicationResponse response = applicationService.updateStatus(id, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success(response, "Application status updated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        applicationService.deleteApplication(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Application deleted successfully"));
    }
}
