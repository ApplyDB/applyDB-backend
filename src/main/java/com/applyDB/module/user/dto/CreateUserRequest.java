package com.applyDB.module.user.dto;

public record CreateUserRequest(String name, String email, String passwordHash) {

    // keeps the hash out of logs
    @Override
    public String toString() {
        return "CreateUserRequest[name=" + name + ", email=" + email + "]";
    }
}