package com.applyDB.module.user.service;

import com.applyDB.common.exception.ResourceNotFoundException;
import com.applyDB.infrastructure.storage.ImageStorage;
import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.entity.User;
import com.applyDB.module.user.exception.ImageTooLargeException;
import com.applyDB.module.user.exception.InvalidImageException;
import com.applyDB.module.user.mapper.UserMapper;
import com.applyDB.module.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.UUID;

/** Not transactional on purpose: calls to storage must not hold a database transaction. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfilePictureService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final ImageStorage imageStorage;

    @Value("${app.profile-picture.max-size:5MB}")
    private DataSize maxSize;

    public UserResponse upload(UUID userId, MultipartFile file) {
        byte[] content = validate(file);
        String key = "avatars/" + UUID.randomUUID();
        String url = imageStorage.upload(key, content);

        String oldKey;
        User saved;
        try {
            User user = findUser(userId);
            oldKey = user.getProfilePicturePublicId();
            user.changePicture(url, key);
            saved = userRepository.save(user);
        } catch (RuntimeException e) {
            deleteQuietly(key);
            throw e;
        }
        deleteQuietly(oldKey);
        return userMapper.toResponse(saved);
    }

    public UserResponse remove(UUID userId) {
        User user = findUser(userId);
        String oldKey = user.getProfilePicturePublicId();
        user.removePicture();
        User saved = userRepository.save(user);
        deleteQuietly(oldKey);
        return userMapper.toResponse(saved);
    }

    private User findUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private byte[] validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidImageException("Choose a picture to upload");
        }
        if (file.getSize() > maxSize.toBytes()) {
            throw new ImageTooLargeException("The picture must be at most " + maxSize.toMegabytes() + " MB");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new InvalidImageException("The picture could not be read");
        }
        if (!isImage(content)) {
            throw new InvalidImageException("Use a PNG, JPG or WEBP picture");
        }
        return content;
    }

    /** Checks the first bytes, not the file name or the client's content type. */
    private static boolean isImage(byte[] b) {
        boolean png = matches(b, 0, 0x89, 'P', 'N', 'G');
        boolean jpg = matches(b, 0, 0xFF, 0xD8, 0xFF);
        boolean webp = matches(b, 0, 'R', 'I', 'F', 'F') && matches(b, 8, 'W', 'E', 'B', 'P');
        return png || jpg || webp;
    }

    private static boolean matches(byte[] bytes, int offset, int... expected) {
        if (bytes.length < offset + expected.length) {
            return false;
        }
        int[] actual = new int[expected.length];
        for (int i = 0; i < expected.length; i++) {
            actual[i] = bytes[offset + i] & 0xFF;
        }
        return Arrays.equals(actual, expected);
    }

    private void deleteQuietly(String key) {
        if (key == null) return;
        try {
            imageStorage.delete(key);
        } catch (RuntimeException e) {
            log.warn("Could not remove profile picture {}", key, e);
        }
    }
}