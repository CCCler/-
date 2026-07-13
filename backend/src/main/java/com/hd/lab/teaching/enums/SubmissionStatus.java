package com.hd.lab.teaching.enums;

public enum SubmissionStatus {
    NOT_SUBMITTED("not_submitted"),
    DRAFT("draft"),
    SUBMITTED("submitted"),
    RETURNED("returned"),
    RESUBMITTED("resubmitted"),
    REVIEWING("reviewing"),
    REVIEWED("reviewed"),
    LATE_SUBMITTED("late_submitted"),
    WITHDRAWN("withdrawn");

    private final String code;

    SubmissionStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
