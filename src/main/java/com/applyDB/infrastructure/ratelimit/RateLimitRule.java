package com.applyDB.infrastructure.ratelimit;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RateLimitRule {
    LOGIN(false),
    REGISTER(false),
    REFRESH(false),
    FILE_UPLOAD(true),
    PICTURE_UPLOAD(true),
    LOGIN_FAILURE(false),
    PASSWORD_CHECK(true);

    private final boolean perUser;
}