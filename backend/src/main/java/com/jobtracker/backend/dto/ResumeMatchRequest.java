package com.jobtracker.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeMatchRequest {

    /**
     * Optional ID of an existing JobApplication to match against.
     * If provided, the application's jobDescription, companyName, and jobRole will be used.
     */
    private Long applicationId;

    /**
     * Optional ID of a specific Resume. If omitted, the user's active resume is used.
     */
    private Long resumeId;

    /**
     * Optional raw job description text. Required if applicationId is not specified.
     */
    private String jobDescription;

    /**
     * Optional raw resume text overriding stored resume.
     */
    private String resumeText;
}
