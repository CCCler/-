package com.hd.lab.teaching.enums;

public enum TaskStatus {
    DRAFT("draft"),
    PUBLISHED("published"),
    IN_PROGRESS("in_progress"),
    CLOSED("closed"),
    ARCHIVED("archived"),
    CANCELLED("cancelled");

    private final String code;

    TaskStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}

