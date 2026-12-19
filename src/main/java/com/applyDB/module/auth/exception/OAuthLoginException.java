package com.applyDB.module.auth.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class OAuthLoginException extends ApiException {

    private final OAuthError error;

    public OAuthLoginException(OAuthError error) {
        super(HttpStatus.FORBIDDEN, "Sign-in with provider failed");
        this.error = error;
    }

    public OAuthError getError() {
        return error;
    }
}