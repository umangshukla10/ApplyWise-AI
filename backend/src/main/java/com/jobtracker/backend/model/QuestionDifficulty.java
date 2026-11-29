package com.jobtracker.backend.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum QuestionDifficulty {
    JUNIOR("Junior / Entry Level"),
    MID("Mid-Level / Experienced"),
    SENIOR("Senior / Lead Engineer");

    private final String displayName;

    QuestionDifficulty(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @JsonValue
    public String toJson() {
        return name();
    }

    @JsonCreator
    public static QuestionDifficulty fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return MID;
        }
        String normalized = value.trim().toUpperCase().replace("-", "_").replace(" ", "_");
        for (QuestionDifficulty diff : values()) {
            if (diff.name().equalsIgnoreCase(normalized)) {
                return diff;
            }
        }
        if (normalized.contains("ENTRY") || normalized.contains("BEGINNER") || normalized.contains("JUNIOR")) {
            return JUNIOR;
        }
        if (normalized.contains("LEAD") || normalized.contains("STAFF") || normalized.contains("SENIOR")) {
            return SENIOR;
        }
        return MID;
    }
}
