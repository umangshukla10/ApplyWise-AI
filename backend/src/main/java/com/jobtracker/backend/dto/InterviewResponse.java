package com.jobtracker.backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jobtracker.backend.model.Interview;
import com.jobtracker.backend.model.InterviewStatus;
import com.jobtracker.backend.model.InterviewType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewResponse {

    private Long id;
    private Long applicationId;
    private String companyName;
    private String jobRole;
    private InterviewType interviewType;
    private InterviewStatus status;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime interviewDate;

    private String location;
    private String interviewerNames;
    private String notes;
    private String feedback;
    private Integer rating;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    public static InterviewResponse fromEntity(Interview interview) {
        if (interview == null) return null;
        return InterviewResponse.builder()
                .id(interview.getId())
                .applicationId(interview.getJobApplication() != null ? interview.getJobApplication().getId() : null)
                .companyName(interview.getCompanyName())
                .jobRole(interview.getJobRole())
                .interviewType(interview.getInterviewType())
                .status(interview.getStatus())
                .interviewDate(interview.getInterviewDate())
                .location(interview.getLocation())
                .interviewerNames(interview.getInterviewerNames())
                .notes(interview.getNotes())
                .feedback(interview.getFeedback())
                .rating(interview.getRating())
                .createdAt(interview.getCreatedAt())
                .updatedAt(interview.getUpdatedAt())
                .build();
    }
}
