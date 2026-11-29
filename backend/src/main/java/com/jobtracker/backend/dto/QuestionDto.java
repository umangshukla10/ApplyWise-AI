package com.jobtracker.backend.dto;

import com.jobtracker.backend.model.QuestionCategory;
import com.jobtracker.backend.model.QuestionDifficulty;
import com.jobtracker.backend.model.SavedQuestion;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionDto {

    private Long id;
    private String question;
    private QuestionCategory category;
    private QuestionDifficulty difficulty;
    private List<String> expectedKeyPoints;
    private String sampleAnswer;
    private String explanation;
    private String userNotes;
    private boolean isBookmarked;
    private boolean isMastered;
    private Long applicationId;
    private String companyName;
    private String jobRole;
    private LocalDateTime createdAt;

    public static QuestionDto fromEntity(SavedQuestion entity) {
        if (entity == null) {
            return null;
        }

        List<String> keyPoints = Collections.emptyList();
        if (entity.getExpectedKeyPoints() != null && !entity.getExpectedKeyPoints().isBlank()) {
            keyPoints = Arrays.stream(entity.getExpectedKeyPoints().split("\\r?\\n|;"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        }

        return QuestionDto.builder()
                .id(entity.getId())
                .question(entity.getQuestion())
                .category(entity.getCategory())
                .difficulty(entity.getDifficulty())
                .expectedKeyPoints(keyPoints)
                .sampleAnswer(entity.getSampleAnswer())
                .explanation(entity.getExplanation())
                .userNotes(entity.getUserNotes())
                .isBookmarked(entity.isBookmarked())
                .isMastered(entity.isMastered())
                .applicationId(entity.getJobApplication() != null ? entity.getJobApplication().getId() : null)
                .companyName(entity.getJobApplication() != null ? entity.getJobApplication().getCompanyName() : null)
                .jobRole(entity.getJobApplication() != null ? entity.getJobApplication().getJobRole() : null)
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
