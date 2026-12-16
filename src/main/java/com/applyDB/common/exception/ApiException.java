package com.applyDB.common.exception;

import org.springframework.http.HttpStatus;

/** Base class for our own errors. The message is sent to the client, so keep it safe. */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}