package com.sinasys.core.controller;

import com.sinasys.core.exceptions.ErrorCodes;
import com.sinasys.core.exceptions.ErrorDto;
import com.sinasys.core.exceptions.NotSupportedException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.UUID;

import static org.springframework.http.HttpStatus.BAD_REQUEST;


@RestControllerAdvice
@ControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler {

    /**
     * @param ex NotSupportedException
     * @param request HttpServletRequest object
     * @return customized exception message and code
     */
    @ExceptionHandler(NotSupportedException.class)
    @ResponseStatus(BAD_REQUEST)
    public ResponseEntity<ErrorDto> handleCustomNotSupportedException(
            NotSupportedException ex,
            HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        ErrorDto error = getErrorDto(ex, request, ex.getCode(), status);

        return ResponseEntity
                .status(status)
                .body(error);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(BAD_REQUEST)
    public ResponseEntity<ErrorDto> handleIllegalArgumentException(
            IllegalArgumentException ex,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        ErrorDto error = getErrorDto(ex, request, ErrorCodes.ERROR_GENERAL_ILLEGAL_ARGUMENT_EXCEPTION_CODE, status);

        return ResponseEntity
                .status(status)
                .body(error);
    }

    // ----------------------------- create error dto ----------------------------- //
    private static @NonNull ErrorDto getErrorDto(
            Exception ex,
            HttpServletRequest request,
            int code,
            HttpStatus httpStatus
    ) {
        String trace = UUID.randomUUID().toString();

        ErrorDto error = new ErrorDto(
                ex.getMessage(),
                code,
                httpStatus.value(),
                request.getRequestURI(),
                trace
        );

        log.error("Trace {}: {}", trace, ex.getMessage(), ex);
        return error;
    }


}
