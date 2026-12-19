package com.applyDB.module.template.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidTemplateException extends ApiException {

    public InvalidTemplateException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}