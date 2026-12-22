package com.applyDB.module.file.dto;

import java.util.UUID;

/** Same shape as the frontend ApplicationFile type. url is a short-lived signed link. */
public record FileResponse(UUID id, String name, long size, String mimeType, String url) {
}