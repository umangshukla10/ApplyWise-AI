package com.jobtracker.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudyStatsDto {

    private long totalSaved;
    private long masteredCount;
    private long needsPracticeCount;
    private int masteryPercentage;
}
