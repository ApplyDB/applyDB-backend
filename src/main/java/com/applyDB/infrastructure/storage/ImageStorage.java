package com.applyDB.infrastructure.storage;

/** Public images, for example profile pictures. Private files go through FileStorage. */
public interface ImageStorage {

    /** Stores the image and returns its permanent public URL. */
    String upload(String key, byte[] content);

    /** Deleting an image that is already gone is not an error. */
    void delete(String key);
}