package com.sinasys.core.exceptions;

public class NotSupportedException extends BaseException {
    private static final int code = 4001;
    public NotSupportedException(String message) {
        super(code, message);
    }
}
