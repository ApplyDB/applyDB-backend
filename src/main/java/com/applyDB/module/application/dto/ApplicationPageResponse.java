package com.applyDB.module.application.dto;

import java.util.List;

public record ApplicationPageResponse(
        List<ApplicationResponse> items,
        int page,
        int size,
        long total,
        int totalPages
) {
}