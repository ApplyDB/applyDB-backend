package com.applyDB.module.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Query parameters of the application list. Everything is optional. */
public record ApplicationSearchRequest(
        @Size(max = 200) String q,
        @Size(max = 200) String company,
        List<String> status,
        String date,
        String from,
        String to,
        String sort,
        String dir,
        @Min(1) Integer page,
        @Min(1) @Max(100) Integer size
) {

    public ApplicationSearchRequest {
        status = status == null ? List.of() : status;
        page = page == null ? 1 : page;
        size = size == null ? 8 : size;
    }
}