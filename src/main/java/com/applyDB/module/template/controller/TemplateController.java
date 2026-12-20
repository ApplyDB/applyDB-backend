package com.applyDB.module.template.controller;

import com.applyDB.infrastructure.security.AuthPrincipal;
import com.applyDB.module.template.dto.SaveTemplateRequest;
import com.applyDB.module.template.dto.TemplateResponse;
import com.applyDB.module.template.dto.UpdateTemplateRequest;
import com.applyDB.module.template.service.TemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @PostMapping
    public ResponseEntity<TemplateResponse> create(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody SaveTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(templateService.create(principal.id(), request));
    }

    @GetMapping
    public List<TemplateResponse> list(@AuthenticationPrincipal AuthPrincipal principal) {
        return templateService.findAll(principal.id());
    }

    @GetMapping("/{id}")
    public TemplateResponse get(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        return templateService.findById(principal.id(), id);
    }

    @PutMapping("/{id}")
    public TemplateResponse replace(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody SaveTemplateRequest request) {
        return templateService.replace(principal.id(), id, request);
    }

    @PatchMapping("/{id}")
    public TemplateResponse update(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTemplateRequest request) {
        return templateService.update(principal.id(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        templateService.delete(principal.id(), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/default")
    public TemplateResponse setDefault(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID id) {
        return templateService.setDefault(principal.id(), id);
    }
}