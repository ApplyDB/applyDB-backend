package com.applyDB.module.user.exception;

import com.applyDB.common.exception.ConflictException;

public class EmailAlreadyExistsException extends ConflictException {

    public EmailAlreadyExistsException() {
        super("Email is already registered");
    }
}