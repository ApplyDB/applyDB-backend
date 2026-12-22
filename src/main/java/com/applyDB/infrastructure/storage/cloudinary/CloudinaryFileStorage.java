package com.applyDB.infrastructure.storage.cloudinary;

import com.applyDB.infrastructure.storage.FileStorage;
import com.applyDB.infrastructure.storage.StorageException;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Every file is stored as a "raw" asset with the "authenticated" delivery type, so there is no
 * public URL. Access is only through short-lived signed download links.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CloudinaryFileStorage implements FileStorage {

    private static final String RESOURCE_TYPE = "raw";
    private static final String DELIVERY_TYPE = "authenticated";

    private final Cloudinary cloudinary;
    private final CloudinaryProperties properties;

    @Override
    public void upload(String key, byte[] content) {
        try {
            cloudinary.uploader().upload(content, ObjectUtils.asMap(
                    "public_id", publicId(key),
                    "resource_type", RESOURCE_TYPE,
                    "type", DELIVERY_TYPE,
                    "overwrite", false,
                    "unique_filename", false,
                    "use_filename", false));
        } catch (Exception e) {
            log.error("Cloudinary upload failed for {}", key, e);
            throw new StorageException("File storage is not available right now. Try again later");
        }
    }

    @Override
    public String signedDownloadUrl(String key, Duration validFor) {
        long expiresAt = Instant.now().plus(validFor).getEpochSecond();
        try {
            // Unverified: the signature of this SDK method. The link is signed locally, no network call.
            return cloudinary.privateDownload(publicId(key), "", ObjectUtils.asMap(
                    "resource_type", RESOURCE_TYPE,
                    "type", DELIVERY_TYPE,
                    "expires_at", expiresAt));
        } catch (Exception e) {
            log.error("Could not sign a download link for {}", key, e);
            throw new StorageException("Could not create a file link. Try again later");
        }
    }

    @Override
    public void delete(String key) {
        String outcome;
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(publicId(key), ObjectUtils.asMap(
                    "resource_type", RESOURCE_TYPE,
                    "type", DELIVERY_TYPE,
                    "invalidate", true));
            outcome = String.valueOf(result.get("result"));
        } catch (Exception e) {
            log.error("Cloudinary delete failed for {}", key, e);
            throw new StorageException("File storage is not available right now. Try again later");
        }
        if (!"ok".equals(outcome) && !"not found".equals(outcome)) {
            log.error("Cloudinary delete returned '{}' for {}", outcome, key);
            throw new StorageException("The file could not be deleted");
        }
    }

    private String publicId(String key) {
        return properties.folder() + "/" + key;
    }
}