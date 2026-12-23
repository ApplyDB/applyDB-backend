package com.applyDB.module.user.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String name,
        String email,
        boolean hasPassword,
        @JsonInclude(JsonInclude.Include.NON_NULL) String avatarUrl) {
}