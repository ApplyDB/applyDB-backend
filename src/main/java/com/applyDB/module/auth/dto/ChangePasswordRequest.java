package com.applyDB.module.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

public record ChangePasswordRequest(
        @NotBlank @Size(max = 72) String currentPassword,
        @NotBlank @Size(min = 8) String newPassword) {

    // BCrypt accepts at most 72 bytes
    @AssertTrue(message = "Password is too long")
    public boolean isNewPasswordWithinLimit() {
        return newPassword == null || newPassword.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "ChangePasswordRequest[]";
    }
}