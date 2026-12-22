package com.applyDB.module.user.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidImageException extends ApiException {

    public InvalidImageException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}