package com.applyDB.module.application.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Stored as the constant name (APPLIED). The JSON uses the frontend label (Applied). */
public enum ApplicationStatus {
    APPLIED("Applied"),
    ASSESSMENT("Assessment"),
    INTERVIEW("Interview"),
    OFFER("Offer"),
    REJECTED("Rejected");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    @JsonValue
    public String label() {
        return label;
    }

    @JsonCreator
    public static ApplicationStatus fromLabel(String value) {
        if (value == null) {
            return null;
        }
        for (ApplicationStatus status : values()) {
            if (status.label.equalsIgnoreCase(value.strip())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown status");
    }
}