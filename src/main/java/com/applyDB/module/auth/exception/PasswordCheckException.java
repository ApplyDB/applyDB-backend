package com.applyDB.module.auth.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class PasswordCheckException extends ApiException {

    public PasswordCheckException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}