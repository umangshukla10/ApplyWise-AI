package com.jobtracker.backend.dto;

import com.jobtracker.backend.model.ApplicationStatus;
import com.jobtracker.backend.model.JobApplication;
import com.jobtracker.backend.model.JobType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationResponse {
    private Long id;
    private String companyName;
    private String jobRole;
    private String jobDescription;
    private String location;
    private JobType jobType;
    private String salaryRange;
    private LocalDate applicationDate;
    private LocalDate applicationDeadline;
    private ApplicationStatus status;
    private String jobUrl;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Backward-compatibility legacy accessors
    public String getCompany() {
        return companyName;
    }

    public String getRole() {
        return jobRole;
    }

    public String getDate() {
        return applicationDate != null ? applicationDate.toString() : null;
    }

    // Legacy constructor supporting previous 6-argument calls
    public ApplicationResponse(Long id, String company, String role, String status, String date, String notes) {
        this.id = id;
        this.companyName = company;
        this.jobRole = role;
        this.status = ApplicationStatus.fromString(status);
        if (date != null && !date.trim().isEmpty()) {
            try {
                this.applicationDate = LocalDate.parse(date.trim());
            } catch (Exception ignored) {
            }
        }
        this.notes = notes;
    }

    public static ApplicationResponse fromEntity(JobApplication app) {
        return ApplicationResponse.builder()
                .id(app.getId())
                .companyName(app.getCompanyName())
                .jobRole(app.getJobRole())
                .jobDescription(app.getJobDescription())
                .location(app.getLocation())
                .jobType(app.getJobType())
                .salaryRange(app.getSalaryRange())
                .applicationDate(app.getApplicationDate())
                .applicationDeadline(app.getApplicationDeadline())
                .status(app.getStatus())
                .jobUrl(app.getJobUrl())
                .notes(app.getNotes())
                .createdAt(app.getCreatedAt())
                .updatedAt(app.getUpdatedAt())
                .build();
    }
}
