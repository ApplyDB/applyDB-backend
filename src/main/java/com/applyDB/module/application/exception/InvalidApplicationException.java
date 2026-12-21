package com.applyDB.module.application.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidApplicationException extends ApiException {

    public InvalidApplicationException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}