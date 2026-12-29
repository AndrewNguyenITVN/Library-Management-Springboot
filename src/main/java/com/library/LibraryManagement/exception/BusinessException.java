package com.library.LibraryManagement.exception;

import org.springframework.http.HttpStatus;

/** A request that breaks a business rule. The message is shown to the client. */
public class BusinessException extends RuntimeException {
    private final HttpStatus status;

    private BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    public static BusinessException notFound(String message) {
        return new BusinessException(HttpStatus.NOT_FOUND, message);
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    public HttpStatus getStatus() {
        return status;
    }
}
