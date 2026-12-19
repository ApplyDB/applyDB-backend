package com.applyDB.module.auth.dto;

public record OAuthProfile(String provider, String providerUserId,
                           String email, boolean emailVerified, String name) {
}