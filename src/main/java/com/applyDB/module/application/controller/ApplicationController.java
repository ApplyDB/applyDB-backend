package com.applyDB.module.application.controller;

import com.applyDB.infrastructure.security.AuthPrincipal;
import com.applyDB.module.application.dto.*;
import com.applyDB.module.application.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    public ResponseEntity<ApplicationResponse> create(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody CreateApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.create(principal.id(), request));
    }

    @GetMapping
    public ApplicationPageResponse list(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @ModelAttribute ApplicationSearchRequest request) {
        return applicationService.search(principal.id(), request);
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        return applicationService.findById(principal.id(), id);
    }

    @PatchMapping("/{id}")
    public ApplicationResponse update(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateApplicationRequest request) {
        return applicationService.update(principal.id(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        applicationService.delete(principal.id(), id);
        return ResponseEntity.noContent().build();
    }


}