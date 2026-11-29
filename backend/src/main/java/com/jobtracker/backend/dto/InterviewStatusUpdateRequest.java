package com.jobtracker.backend.dto;

import com.jobtracker.backend.model.InterviewStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewStatusUpdateRequest {

    @NotNull(message = "Interview status is required")
    private InterviewStatus status;

    private String feedback;

    private Integer rating;
}
