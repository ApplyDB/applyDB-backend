package com.applyDB.infrastructure.storage;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class StorageException extends ApiException {

    public StorageException(String message) {
        super(HttpStatus.BAD_GATEWAY, message);
    }
}