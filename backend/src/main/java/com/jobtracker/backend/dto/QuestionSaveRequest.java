package com.jobtracker.backend.dto;

import com.jobtracker.backend.model.QuestionCategory;
import com.jobtracker.backend.model.QuestionDifficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionSaveRequest {

    private Long applicationId;

    @NotBlank(message = "Question text is required")
    private String question;

    @NotNull(message = "Category is required")
    private QuestionCategory category;

    @NotNull(message = "Difficulty is required")
    private QuestionDifficulty difficulty;

    private List<String> expectedKeyPoints;

    private String sampleAnswer;

    private String explanation;

    private String userNotes;
}
