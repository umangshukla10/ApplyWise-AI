package com.jobtracker.backend.dto;

import com.jobtracker.backend.model.QuestionCategory;
import com.jobtracker.backend.model.QuestionDifficulty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionGenerateRequest {

    /**
     * Optional ID of an existing JobApplication to tailor questions to.
     */
    private Long applicationId;

    /**
     * Optional raw job description.
     */
    private String jobDescription;

    /**
     * Target interview category (JAVA, SPRING_BOOT, SQL, SYSTEM_DESIGN, BEHAVIORAL, JOB_SPECIFIC).
     */
    @Builder.Default
    private QuestionCategory category = QuestionCategory.JOB_SPECIFIC;

    /**
     * Difficulty level (JUNIOR, MID, SENIOR).
     */
    @Builder.Default
    private QuestionDifficulty difficulty = QuestionDifficulty.MID;

    /**
     * Number of questions to generate (1 to 10).
     */
    @Min(1)
    @Max(10)
    @Builder.Default
    private int count = 5;
}
