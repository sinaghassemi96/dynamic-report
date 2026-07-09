package com.sinasys.core.exceptions;


public record ErrorDto(
        String message,
        int code,
        int httpStatusCode,
        String path,
        String trace
) {}