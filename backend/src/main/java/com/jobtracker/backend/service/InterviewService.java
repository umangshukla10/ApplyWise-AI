package com.jobtracker.backend.service;

import com.jobtracker.backend.dto.InterviewRequest;
import com.jobtracker.backend.dto.InterviewResponse;
import com.jobtracker.backend.dto.InterviewStatusUpdateRequest;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.*;
import com.jobtracker.backend.repository.InterviewRepository;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service managing Candidate Interview Lifecycle: Scheduling, Multi-round tracking,
 * status transitions, feedback recording, and automatic application synchronization.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;

    private User getCurrentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            throw new UnauthorizedException("User is not authenticated");
        }
        String email = auth.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    /**
     * Schedule a new interview round.
     */
    @Transactional
    public InterviewResponse createInterview(InterviewRequest request) {
        User user = getCurrentUser();

        JobApplication app = null;
        if (request.getApplicationId() != null) {
            app = jobApplicationRepository.findById(request.getApplicationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Job application not found with id: " + request.getApplicationId()));
            if (!app.getUser().getId().equals(user.getId())) {
                throw new UnauthorizedException("You are not authorized to link this job application");
            }

            // Smart synchronization: if application was in APPLIED or SHORTLISTED state, advance to INTERVIEW
            if (app.getStatus() == ApplicationStatus.APPLIED || app.getStatus() == ApplicationStatus.SHORTLISTED) {
                app.setStatus(ApplicationStatus.INTERVIEW);
                jobApplicationRepository.save(app);
                log.info("Application {} status automatically updated to INTERVIEW upon scheduling interview", app.getId());
            }
        }

        Interview interview = Interview.builder()
                .user(user)
                .jobApplication(app)
                .companyName(request.getCompanyName().trim())
                .jobRole(request.getJobRole().trim())
                .interviewType(request.getInterviewType() != null ? request.getInterviewType() : InterviewType.TECHNICAL)
                .status(request.getStatus() != null ? request.getStatus() : InterviewStatus.SCHEDULED)
                .interviewDate(request.getInterviewDate())
                .location(request.getLocation() != null ? request.getLocation().trim() : null)
                .interviewerNames(request.getInterviewerNames() != null ? request.getInterviewerNames().trim() : null)
                .notes(request.getNotes() != null ? request.getNotes().trim() : null)
                .feedback(request.getFeedback() != null ? request.getFeedback().trim() : null)
                .rating(request.getRating())
                .build();

        Interview saved = interviewRepository.save(interview);
        log.info("User {} scheduled {} interview with {} on {}",
                user.getEmail(), saved.getInterviewType(), saved.getCompanyName(), saved.getInterviewDate());
        return InterviewResponse.fromEntity(saved);
    }

    /**
     * Retrieve all interviews with optional filters (status, upcoming vs past).
     */
    @Transactional(readOnly = true)
    public List<InterviewResponse> getInterviews(InterviewStatus status, Boolean upcoming) {
        User user = getCurrentUser();
        List<Interview> list;

        LocalDateTime now = LocalDateTime.now();

        if (Boolean.TRUE.equals(upcoming)) {
            list = interviewRepository.findByUserIdAndInterviewDateAfterOrderByInterviewDateAsc(user.getId(), now);
        } else if (Boolean.FALSE.equals(upcoming)) {
            list = interviewRepository.findByUserIdAndInterviewDateBeforeOrderByInterviewDateDesc(user.getId(), now);
        } else if (status != null) {
            list = interviewRepository.findByUserIdAndStatusOrderByInterviewDateAsc(user.getId(), status);
        } else {
            list = interviewRepository.findByUserIdOrderByInterviewDateAsc(user.getId());
        }

        return list.stream()
                .map(InterviewResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get single interview by ID with tenant isolation.
     */
    @Transactional(readOnly = true)
    public InterviewResponse getInterviewById(Long id) {
        User user = getCurrentUser();
        Interview interview = interviewRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + id));
        return InterviewResponse.fromEntity(interview);
    }

    /**
     * Update complete interview details.
     */
    @Transactional
    public InterviewResponse updateInterview(Long id, InterviewRequest request) {
        User user = getCurrentUser();
        Interview interview = interviewRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + id));

        if (request.getApplicationId() != null) {
            JobApplication app = jobApplicationRepository.findById(request.getApplicationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Job application not found with id: " + request.getApplicationId()));
            if (!app.getUser().getId().equals(user.getId())) {
                throw new UnauthorizedException("You are not authorized to link this job application");
            }
            interview.setJobApplication(app);
        } else {
            interview.setJobApplication(null);
        }

        interview.setCompanyName(request.getCompanyName().trim());
        interview.setJobRole(request.getJobRole().trim());
        if (request.getInterviewType() != null) {
            interview.setInterviewType(request.getInterviewType());
        }
        if (request.getStatus() != null) {
            interview.setStatus(request.getStatus());
        }
        interview.setInterviewDate(request.getInterviewDate());
        interview.setLocation(request.getLocation() != null ? request.getLocation().trim() : null);
        interview.setInterviewerNames(request.getInterviewerNames() != null ? request.getInterviewerNames().trim() : null);
        interview.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);
        interview.setFeedback(request.getFeedback() != null ? request.getFeedback().trim() : null);
        interview.setRating(request.getRating());

        Interview updated = interviewRepository.save(interview);
        log.info("User {} updated interview id {}", user.getEmail(), updated.getId());
        return InterviewResponse.fromEntity(updated);
    }

    /**
     * Fast status change and post-interview feedback/rating update.
     */
    @Transactional
    public InterviewResponse updateInterviewStatus(Long id, InterviewStatusUpdateRequest request) {
        User user = getCurrentUser();
        Interview interview = interviewRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + id));

        interview.setStatus(request.getStatus());
        if (request.getFeedback() != null) {
            interview.setFeedback(request.getFeedback().trim());
        }
        if (request.getRating() != null) {
            interview.setRating(request.getRating());
        }

        Interview updated = interviewRepository.save(interview);
        log.info("User {} updated interview id {} status to {}", user.getEmail(), updated.getId(), updated.getStatus());
        return InterviewResponse.fromEntity(updated);
    }

    /**
     * Delete interview record.
     */
    @Transactional
    public void deleteInterview(Long id) {
        User user = getCurrentUser();
        Interview interview = interviewRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + id));

        interviewRepository.delete(interview);
        log.info("User {} deleted interview id {}", user.getEmail(), id);
    }
}
