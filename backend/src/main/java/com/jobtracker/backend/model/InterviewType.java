package com.jobtracker.backend.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum InterviewType {
    HR_SCREENING("HR Screening"),
    TECHNICAL("Technical"),
    SYSTEM_DESIGN("System Design"),
    BEHAVIORAL("Behavioral"),
    ONLINE_ASSESSMENT("Online Assessment"),
    FINAL_ROUND("Final Round");

    private final String displayName;

    InterviewType(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static InterviewType fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return TECHNICAL;
        }
        for (InterviewType type : InterviewType.values()) {
            if (type.name().equalsIgnoreCase(value.trim()) ||
                type.displayName.equalsIgnoreCase(value.trim()) ||
                type.name().replace("_", "").equalsIgnoreCase(value.trim().replace(" ", "").replace("_", ""))) {
                return type;
            }
        }
        return TECHNICAL;
    }
}
