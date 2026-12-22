package com.applyDB.module.file.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidFileException extends ApiException {

    public InvalidFileException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}