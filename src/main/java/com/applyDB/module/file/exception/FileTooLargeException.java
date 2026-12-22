package com.applyDB.module.file.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class FileTooLargeException extends ApiException {

    public FileTooLargeException(String message) {
        super(HttpStatus.valueOf(413), message);
    }
}