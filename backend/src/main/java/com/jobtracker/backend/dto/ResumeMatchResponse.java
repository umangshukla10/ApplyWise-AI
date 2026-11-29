package com.jobtracker.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeMatchResponse {

    /**
     * Overall composite match percentage (0 - 100).
     */
    private int matchPercentage;

    /**
     * Algorithmic keyword match score calculated by Java SkillMatchingService (0 - 100).
     */
    private int algorithmicScore;

    /**
     * Semantic depth & context score calculated by Gemini AI (0 - 100).
     */
    private int semanticScore;

    /**
     * Skills found in both the job description and candidate resume.
     */
    private List<String> matchedSkills;

    /**
     * Required or desired skills from the job description missing in the resume.
     */
    private List<String> missingSkills;

    /**
     * Semantic evaluation of how well candidate experience aligns with role expectations.
     */
    private String relevantExperience;

    /**
     * Concrete, actionable bullet points to optimize the resume for this position.
     */
    private List<String> improvementSuggestions;

    /**
     * Display title or file name of the analyzed resume.
     */
    private String resumeTitle;

    /**
     * Target job role.
     */
    private String jobRole;

    /**
     * Target company name.
     */
    private String companyName;

    /**
     * Ethical disclaimer explaining that match percentages are preparation estimates.
     */
    @Builder.Default
    private String disclaimer = "Match percentages are algorithmic estimates to assist your preparation, not automated hiring decisions or recruiter guarantees.";

    /**
     * True if Gemini AI semantic analysis was included; false if deterministic Java fallback was used.
     */
    private boolean aiAssisted;
}
