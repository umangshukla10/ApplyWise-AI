package com.jobtracker.backend.service;

import com.jobtracker.backend.dto.ApplicationResponse;
import com.jobtracker.backend.dto.DashboardStatsResponse;
import com.jobtracker.backend.dto.InterviewResponse;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.*;
import com.jobtracker.backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service aggregating holistic candidate career analytics across applications,
 * active resumes, interview pipeline, and AI study preparation metrics.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final JobApplicationRepository jobApplicationRepository;
    private final ResumeRepository resumeRepository;
    private final InterviewRepository interviewRepository;
    private final SavedQuestionRepository savedQuestionRepository;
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

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        User user = getCurrentUser();
        Long userId = user.getId();
        LocalDateTime now = LocalDateTime.now();

        // 1. Applications Breakdown
        long totalApplications = jobApplicationRepository.countByUserId(userId);

        Map<String, Long> statusBreakdown = new LinkedHashMap<>();
        long interviewApps = 0;
        long offeredApps = 0;

        for (ApplicationStatus status : ApplicationStatus.values()) {
            long count = jobApplicationRepository.countByUserIdAndStatus(userId, status);
            statusBreakdown.put(status.name(), count);
            if (status == ApplicationStatus.INTERVIEW) {
                interviewApps = count;
            } else if (status == ApplicationStatus.OFFERED) {
                offeredApps = count;
            }
        }

        int interviewRate = totalApplications > 0
                ? (int) Math.round(((double) (interviewApps + offeredApps) / totalApplications) * 100.0)
                : 0;

        int offerRate = totalApplications > 0
                ? (int) Math.round(((double) offeredApps / totalApplications) * 100.0)
                : 0;

        // 2. Resume Metrics
        long totalResumes = resumeRepository.countByUserId(userId);
        Optional<Resume> activeResume = resumeRepository.findByUserIdAndIsActiveTrue(userId);
        String activeResumeFileName = activeResume.map(Resume::getFileName).orElse(null);
        Integer activeResumeVersion = activeResume.map(Resume::getVersion).orElse(null);

        // 3. Upcoming Interviews
        long upcomingInterviewsCount = interviewRepository.countUpcomingInterviews(userId, now);
        List<Interview> upcomingInterviewsList = interviewRepository
                .findByUserIdAndInterviewDateAfterOrderByInterviewDateAsc(userId, now);

        List<InterviewResponse> upcomingInterviews = upcomingInterviewsList.stream()
                .limit(5)
                .map(InterviewResponse::fromEntity)
                .collect(Collectors.toList());

        // 4. AI Study & Prep Metrics
        long totalQuestions = savedQuestionRepository.countByUserId(userId);
        long masteredQuestions = savedQuestionRepository.countByUserIdAndIsMasteredTrue(userId);
        int masteryPercentage = totalQuestions > 0
                ? (int) Math.round(((double) masteredQuestions / totalQuestions) * 100.0)
                : 0;

        // 5. Recent Applications Activity (Last 5)
        var recentPage = jobApplicationRepository.findByUserId(userId, PageRequest.of(0, 5));
        List<ApplicationResponse> recentApplications = recentPage.getContent().stream()
                .map(ApplicationResponse::fromEntity)
                .collect(Collectors.toList());

        log.debug("Compiled dashboard analytics for user id {}: {} applications, {} interviews",
                userId, totalApplications, upcomingInterviewsCount);

        return DashboardStatsResponse.builder()
                .totalApplications(totalApplications)
                .applicationsByStatus(statusBreakdown)
                .interviewRate(interviewRate)
                .offerRate(offerRate)
                .totalResumes(totalResumes)
                .activeResumeFileName(activeResumeFileName)
                .activeResumeVersion(activeResumeVersion)
                .upcomingInterviewsCount(upcomingInterviewsCount)
                .upcomingInterviews(upcomingInterviews)
                .totalSavedQuestions(totalQuestions)
                .masteredQuestionsCount(masteredQuestions)
                .questionMasteryPercentage(masteryPercentage)
                .recentApplications(recentApplications)
                .build();
    }
}
