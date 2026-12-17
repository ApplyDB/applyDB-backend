package com.applyDB.module.refreshtoken.dto;

import java.util.UUID;

public record RotatedToken(UUID userId, String refreshToken) {
}