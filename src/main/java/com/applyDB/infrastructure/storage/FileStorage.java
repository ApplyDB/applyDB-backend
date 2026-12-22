package com.applyDB.infrastructure.storage;

import java.time.Duration;

/** Where file bytes live. Keys are storage-agnostic, for example "<userId>/<uuid>.pdf". */
public interface FileStorage {

    void upload(String key, byte[] content);

    /** A link that works for the given time only. */
    String signedDownloadUrl(String key, Duration validFor);

    /** Deleting a file that is already gone is not an error. */
    void delete(String key);
}