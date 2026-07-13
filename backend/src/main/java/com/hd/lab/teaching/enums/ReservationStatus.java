package com.hd.lab.teaching.enums;

public enum ReservationStatus {
    PENDING("pending"), APPROVED("approved"), IN_USE("in_use"), COMPLETED("completed"),
    REJECTED("rejected"), CANCELLED("cancelled");
    private final String code;
    ReservationStatus(String code){this.code=code;}
    public String getCode(){return code;}
}
