package com.applyDB.module.file.entity;

public enum FileStatus {
    /** Uploaded, not attached to an application yet. */
    PENDING,
    /** Belongs to an application. */
    ATTACHED,
    /** Waiting for the cleanup job to remove it from storage. */
    DELETING
}