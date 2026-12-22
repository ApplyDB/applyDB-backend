package com.applyDB.module.user.dto;

import java.util.UUID;

public record UserResponse(UUID id, String name, String email, boolean hasPassword) {
}