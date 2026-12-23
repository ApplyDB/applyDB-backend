package com.applyDB.infrastructure.storage.cloudinary;

import com.applyDB.infrastructure.storage.ImageStorage;
import com.applyDB.infrastructure.storage.StorageException;
import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class CloudinaryImageStorage implements ImageStorage {

    private static final String RESOURCE_TYPE = "image";
    private static final String DELIVERY_TYPE = "upload"; // public
    private static final int SIZE = 512;

    private final Cloudinary cloudinary;
    private final CloudinaryProperties properties;

    @Override
    public String upload(String key, byte[] content) {
        try {
            // Unverified: that the SDK applies this transformation to the stored image
            Map<?, ?> result = cloudinary.uploader().upload(content, ObjectUtils.asMap(
                    "public_id", publicId(key),
                    "resource_type", RESOURCE_TYPE,
                    "type", DELIVERY_TYPE,
                    "overwrite", false,
                    "transformation", new Transformation<>()
                            .width(SIZE).height(SIZE).crop("fill").gravity("auto")));
            return (String) result.get("secure_url");
        } catch (Exception e) {
            log.error("Cloudinary image upload failed for {}", key, e);
            throw new StorageException("File storage is not available right now. Try again later");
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
            log.error("Cloudinary image delete failed for {}", key, e);
            throw new StorageException("File storage is not available right now. Try again later");
        }
        if (!"ok".equals(outcome) && !"not found".equals(outcome)) {
            log.error("Cloudinary delete returned '{}' for {}", outcome, key);
            throw new StorageException("The image could not be deleted");
        }
    }

    private String publicId(String key) {
        return properties.folder() + "/" + key;
    }
}