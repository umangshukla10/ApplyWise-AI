package com.jobtracker.backend.service;

import com.jobtracker.backend.dto.ApplicationRequest;
import com.jobtracker.backend.dto.ApplicationResponse;
import com.jobtracker.backend.dto.PagedResponse;
import com.jobtracker.backend.exception.BadRequestException;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.ApplicationStatus;
import com.jobtracker.backend.model.JobApplication;
import com.jobtracker.backend.model.JobType;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "applicationDate", "companyName", "jobRole", "status", "createdAt", "updatedAt", "applicationDeadline"
    );

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getAllApplications() {
        User user = getCurrentUser();
        return jobApplicationRepository.findByUserId(user.getId())
                .stream()
                .map(ApplicationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> searchApplications(
            String search,
            ApplicationStatus status,
            JobType jobType,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        User user = getCurrentUser();

        // Sanitize pagination inputs
        int pageNumber = Math.max(page, 0);
        int pageSize = (size > 0 && size <= 100) ? size : 10;

        // Sanitize sorting field to prevent invalid JPQL property errors
        String sortProperty = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "applicationDate";
        Sort.Direction direction = "ASC".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, sortProperty);

        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        String trimmedSearch = (search != null) ? search.trim() : null;
        Page<JobApplication> applicationPage = jobApplicationRepository.searchAndFilter(
                user.getId(), status, jobType, trimmedSearch, pageable
        );

        Page<ApplicationResponse> responsePage = applicationPage.map(ApplicationResponse::fromEntity);
        return PagedResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getApplicationById(Long id) {
        User user = getCurrentUser();

        JobApplication app = jobApplicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        if (!app.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedException("You are not authorized to view this application");
        }

        return ApplicationResponse.fromEntity(app);
    }

    @Transactional
    public ApplicationResponse createApplication(ApplicationRequest request) {
        User user = getCurrentUser();

        String companyName = request.getEffectiveCompanyName();
        if (companyName == null || companyName.isEmpty()) {
            throw new BadRequestException("Company name is required");
        }

        String jobRole = request.getEffectiveJobRole();
        if (jobRole == null || jobRole.isEmpty()) {
            throw new BadRequestException("Job role is required");
        }

        JobApplication app = JobApplication.builder()
                .companyName(companyName)
                .jobRole(jobRole)
                .jobDescription(request.getJobDescription() != null ? request.getJobDescription().trim() : null)
                .location(request.getLocation() != null ? request.getLocation().trim() : null)
                .jobType(request.getJobType())
                .salaryRange(request.getSalaryRange() != null ? request.getSalaryRange().trim() : null)
                .applicationDate(request.getEffectiveApplicationDate())
                .applicationDeadline(request.getApplicationDeadline())
                .status(request.getEffectiveStatus())
                .jobUrl(request.getJobUrl() != null ? request.getJobUrl().trim() : null)
                .notes(request.getNotes() != null ? request.getNotes().trim() : null)
                .user(user)
                .build();

        JobApplication saved = jobApplicationRepository.save(app);
        log.info("User {} created job application id {}", user.getEmail(), saved.getId());
        return ApplicationResponse.fromEntity(saved);
    }

    @Transactional
    public ApplicationResponse updateApplication(Long id, ApplicationRequest request) {
        User user = getCurrentUser();

        JobApplication app = jobApplicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        if (!app.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedException("You are not authorized to modify this application");
        }

        String companyName = request.getEffectiveCompanyName();
        if (companyName != null && !companyName.isEmpty()) {
            app.setCompanyName(companyName);
        }

        String jobRole = request.getEffectiveJobRole();
        if (jobRole != null && !jobRole.isEmpty()) {
            app.setJobRole(jobRole);
        }

        if (request.getJobDescription() != null) {
            app.setJobDescription(request.getJobDescription().trim());
        }
        if (request.getLocation() != null) {
            app.setLocation(request.getLocation().trim());
        }
        if (request.getJobType() != null) {
            app.setJobType(request.getJobType());
        }
        if (request.getSalaryRange() != null) {
            app.setSalaryRange(request.getSalaryRange().trim());
        }
        if (request.getApplicationDate() != null) {
            app.setApplicationDate(request.getApplicationDate());
        } else if (request.getDate() != null && !request.getDate().trim().isEmpty()) {
            app.setDate(request.getDate());
        }
        if (request.getApplicationDeadline() != null) {
            app.setApplicationDeadline(request.getApplicationDeadline());
        }
        if (request.getStatus() != null) {
            app.setStatus(request.getStatus());
        }
        if (request.getJobUrl() != null) {
            app.setJobUrl(request.getJobUrl().trim());
        }
        if (request.getNotes() != null) {
            app.setNotes(request.getNotes().trim());
        }

        JobApplication updated = jobApplicationRepository.save(app);
        log.info("User {} updated job application id {}", user.getEmail(), updated.getId());
        return ApplicationResponse.fromEntity(updated);
    }

    @Transactional
    public ApplicationResponse updateStatus(Long id, ApplicationStatus newStatus) {
        User user = getCurrentUser();

        if (newStatus == null) {
            throw new BadRequestException("Status is required");
        }

        JobApplication app = jobApplicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        if (!app.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedException("You are not authorized to update the status of this application");
        }

        app.setStatus(newStatus);
        JobApplication updated = jobApplicationRepository.save(app);
        log.info("User {} updated status of application id {} to {}", user.getEmail(), id, newStatus);
        return ApplicationResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteApplication(Long id) {
        User user = getCurrentUser();

        JobApplication app = jobApplicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        if (!app.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedException("You are not authorized to delete this application");
        }

        jobApplicationRepository.delete(app);
        log.info("User {} deleted job application id {}", user.getEmail(), id);
    }
}
