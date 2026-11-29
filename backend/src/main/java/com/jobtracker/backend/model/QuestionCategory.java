package com.jobtracker.backend.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum QuestionCategory {
    JAVA("Java & Core JVM"),
    SPRING_BOOT("Spring Boot & Microservices"),
    SQL("SQL & Database Design"),
    SYSTEM_DESIGN("System Design & Architecture"),
    BEHAVIORAL("Behavioral & Leadership"),
    JOB_SPECIFIC("Job-Specific Tech Stack");

    private final String displayName;

    QuestionCategory(String displayName) {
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
    public static QuestionCategory fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return JOB_SPECIFIC;
        }
        String normalized = value.trim().toUpperCase().replace("-", "_").replace(" ", "_");

        if (normalized.contains("SPRING")) {
            return SPRING_BOOT;
        } else if (normalized.contains("SYSTEM") || normalized.contains("DESIGN")) {
            return SYSTEM_DESIGN;
        } else if (normalized.contains("BEHAVIOR")) {
            return BEHAVIORAL;
        } else if (normalized.contains("SQL") || normalized.contains("DATABASE")) {
            return SQL;
        } else if (normalized.contains("JAVA") && !normalized.contains("JAVASCRIPT")) {
            return JAVA;
        }

        for (QuestionCategory cat : values()) {
            if (cat.name().equalsIgnoreCase(normalized)) {
                return cat;
            }
        }
        return JOB_SPECIFIC;
    }
}
