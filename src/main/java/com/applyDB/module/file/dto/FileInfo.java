package com.applyDB.module.file.dto;

import java.util.UUID;

/** What an application keeps about a file. No link, no storage key. */
public record FileInfo(UUID id, String name, long size, String mimeType) {
}