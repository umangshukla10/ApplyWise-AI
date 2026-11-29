package com.jobtracker.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.jobtracker.backend.model.ApplicationStatus;
import com.jobtracker.backend.model.JobType;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationRequest {

    @JsonAlias({"company"})
    @Size(max = 150, message = "Company name must not exceed 150 characters")
    private String companyName;

    @JsonAlias({"role"})
    @Size(max = 150, message = "Job role must not exceed 150 characters")
    private String jobRole;

    @Size(max = 10000, message = "Job description must not exceed 10000 characters")
    private String jobDescription;

    @Size(max = 150, message = "Location must not exceed 150 characters")
    private String location;

    private JobType jobType;

    @Size(max = 100, message = "Salary range must not exceed 100 characters")
    private String salaryRange;

    @JsonAlias({"date"})
    private LocalDate applicationDate;

    private LocalDate applicationDeadline;

    private ApplicationStatus status;

    @Size(max = 1000, message = "Job URL must not exceed 1000 characters")
    private String jobUrl;

    @Size(max = 5000, message = "Notes must not exceed 5000 characters")
    private String notes;

    // Backward-compatibility legacy fields
    private String company;
    private String role;
    private String date;

    // Legacy constructor supporting previous 5-argument calls
    public ApplicationRequest(String company, String role, String status, String date, String notes) {
        this.company = company;
        this.companyName = company;
        this.role = role;
        this.jobRole = role;
        this.status = ApplicationStatus.fromString(status);
        this.date = date;
        if (date != null && !date.trim().isEmpty()) {
            try {
                this.applicationDate = LocalDate.parse(date.trim());
            } catch (Exception ignored) {
            }
        }
        this.notes = notes;
    }

    public String getEffectiveCompanyName() {
        if (companyName != null && !companyName.trim().isEmpty()) {
            return companyName.trim();
        }
        if (company != null && !company.trim().isEmpty()) {
            return company.trim();
        }
        return null;
    }

    public String getEffectiveJobRole() {
        if (jobRole != null && !jobRole.trim().isEmpty()) {
            return jobRole.trim();
        }
        if (role != null && !role.trim().isEmpty()) {
            return role.trim();
        }
        return null;
    }

    public LocalDate getEffectiveApplicationDate() {
        if (applicationDate != null) {
            return applicationDate;
        }
        if (date != null && !date.trim().isEmpty()) {
            try {
                return LocalDate.parse(date.trim());
            } catch (Exception ignored) {
            }
        }
        return LocalDate.now();
    }

    public ApplicationStatus getEffectiveStatus() {
        return status != null ? status : ApplicationStatus.APPLIED;
    }
}
