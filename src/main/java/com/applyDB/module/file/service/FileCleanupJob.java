package com.applyDB.module.file.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FileCleanupJob {

    private final FileService fileService;

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "${app.files.cleanup-delay}")
    public void run() {
        int removed = fileService.cleanup();
        if (removed > 0) {
            log.info("Removed {} stored file(s)", removed);
        }
    }
}