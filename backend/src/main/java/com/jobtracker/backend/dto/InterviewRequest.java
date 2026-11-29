package com.jobtracker.backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jobtracker.backend.model.InterviewStatus;
import com.jobtracker.backend.model.InterviewType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewRequest {

    private Long applicationId;

    @NotBlank(message = "Company name is required")
    private String companyName;

    @NotBlank(message = "Job role is required")
    private String jobRole;

    private InterviewType interviewType;

    private InterviewStatus status;

    @NotNull(message = "Interview date is required")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm[:ss]")
    private LocalDateTime interviewDate;

    private String location;

    private String interviewerNames;

    private String notes;

    private String feedback;

    private Integer rating;
}
