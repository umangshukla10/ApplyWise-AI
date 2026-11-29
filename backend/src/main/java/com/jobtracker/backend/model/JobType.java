package com.jobtracker.backend.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum JobType {
    FULL_TIME("Full-time"),
    PART_TIME("Part-time"),
    CONTRACT("Contract"),
    INTERNSHIP("Internship"),
    REMOTE("Remote"),
    HYBRID("Hybrid"),
    ON_SITE("On-site");

    private final String displayName;

    JobType(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static JobType fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        for (JobType type : JobType.values()) {
            if (type.name().equalsIgnoreCase(value.trim()) ||
                type.displayName.equalsIgnoreCase(value.trim()) ||
                type.name().replace("_", "").equalsIgnoreCase(value.replace("-", "").replace(" ", "").trim())) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown job type: '" + value +
            "'. Allowed values: FULL_TIME, PART_TIME, CONTRACT, INTERNSHIP, REMOTE, HYBRID, ON_SITE");
    }
}
