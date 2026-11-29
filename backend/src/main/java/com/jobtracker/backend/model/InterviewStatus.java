package com.jobtracker.backend.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum InterviewStatus {
    SCHEDULED("Scheduled"),
    COMPLETED("Completed"),
    RESCHEDULED("Rescheduled"),
    CANCELLED("Cancelled");

    private final String displayName;

    InterviewStatus(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static InterviewStatus fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return SCHEDULED;
        }
        for (InterviewStatus status : InterviewStatus.values()) {
            if (status.name().equalsIgnoreCase(value.trim()) ||
                status.displayName.equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        return SCHEDULED;
    }
}
