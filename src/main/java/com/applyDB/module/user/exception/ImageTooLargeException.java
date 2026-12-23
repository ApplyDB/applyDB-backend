package com.applyDB.module.user.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class ImageTooLargeException extends ApiException {

    public ImageTooLargeException(String message) {
        super(HttpStatus.CONTENT_TOO_LARGE, message);
    }
}