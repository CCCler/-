package com.hd.lab.teaching.enums;

public enum ProcessStatus {
    NOT_STARTED("not_started"),
    RUNNING("running"),
    INTERRUPTED("interrupted"),
    PLANNED("planned"),
    READY("ready"),
    IN_PROGRESS("in_progress"),
    SUSPENDED("suspended"),
    COMPLETED("completed"),
    CANCELLED("cancelled"),
    TERMINATED("terminated");

    private final String code;

    ProcessStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
