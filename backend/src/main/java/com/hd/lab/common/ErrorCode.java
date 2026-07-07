package com.hd.lab.common;

public final class ErrorCode {

    public static final int BAD_REQUEST = 40000;
    public static final int UNAUTHORIZED = 40100;
    public static final int FORBIDDEN = 40300;
    public static final int LOGIN_FAILED = 40101;
    public static final int ACCOUNT_DISABLED = 40102;
    public static final int SERVER_ERROR = 50000;

    private ErrorCode() {
    }
}
