package com.jobtracker.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsResponse {

    // Application Metrics
    private long totalApplications;
    private Map<String, Long> applicationsByStatus;
    private int interviewRate; // (Interview + Offered) / Total * 100
    private int offerRate;     // Offered / Total * 100

    // Resume Metrics
    private long totalResumes;
    private String activeResumeFileName;
    private Integer activeResumeVersion;

    // Interview Tracking
    private long upcomingInterviewsCount;
    private List<InterviewResponse> upcomingInterviews;

    // AI Study & Prep Metrics
    private long totalSavedQuestions;
    private long masteredQuestionsCount;
    private int questionMasteryPercentage;

    // Recent Pipeline Activity
    private List<ApplicationResponse> recentApplications;
}
