package com.applyDB.module.file.service;

import com.applyDB.infrastructure.storage.FileProperties;
import com.applyDB.infrastructure.storage.FileStorage;
import com.applyDB.module.file.dto.FileInfo;
import com.applyDB.module.file.dto.FileResponse;
import com.applyDB.module.file.entity.FileStatus;
import com.applyDB.module.file.entity.StoredFile;
import com.applyDB.module.file.exception.FileTooLargeException;
import com.applyDB.module.file.exception.InvalidFileException;
import com.applyDB.module.file.repository.StoredFileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private static final int CLEANUP_BATCH = 50;

    /** Allowed extensions and the type we store for them. The client's own content type is ignored. */
    private static final Map<String, String> TYPES = Map.of(
            "pdf", "application/pdf",
            "doc", "application/msword",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "txt", "text/plain",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "webp", "image/webp");

    private final StoredFileRepository repository;
    private final FileStorage fileStorage;
    private final FileProperties properties;

    /** Not transactional on purpose: the slow upload to storage must not hold a database transaction. */
    public FileResponse upload(UUID userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Choose a file to upload");
        }
        long limit = properties.maxSize().toBytes();
        if (file.getSize() > limit) {
            throw new FileTooLargeException("The file is too large. The limit is " + properties.maxSize().toMegabytes() + " MB");
        }

        String name = cleanName(file.getOriginalFilename());
        if (name.isEmpty()) {
            throw new InvalidFileException("The file has no name");
        }
        String extension = extensionOf(name);
        String mimeType = TYPES.get(extension);
        if (mimeType == null) {
            throw new InvalidFileException("This file type is not allowed. Use a PDF, Word, text or image file");
        }

        byte[] content = read(file);
        if (!matchesContent(extension, content)) {
            throw new InvalidFileException("The file content does not match its type");
        }

        String key = userId + "/" + UUID.randomUUID() + "." + extension;
        fileStorage.upload(key, content);

        try {
            StoredFile saved = repository.saveAndFlush(StoredFile.builder()
                    .userId(userId)
                    .storageKey(key)
                    .originalName(name)
                    .mimeType(mimeType)
                    .sizeBytes(content.length)
                    .build());
            return toResponse(saved);
        } catch (RuntimeException e) {
            // The row was not saved, so nothing would ever clean this upload up.
            try {
                fileStorage.delete(key);
            } catch (RuntimeException cleanupFailure) {
                log.warn("Could not remove {} after a failed save", key, cleanupFailure);
            }
            throw e;
        }
    }

    /**
     * The file, if the user owns it and it can be used by this application:
     * not attached yet, or already attached to the same application.
     */
    @Transactional(readOnly = true)
    public Optional<FileInfo> findUsable(UUID userId, UUID fileId, UUID applicationId) {
        return repository.findByIdAndUserId(fileId, userId)
                .filter(file -> isUsable(file, applicationId))
                .map(file -> new FileInfo(file.getId(), file.getOriginalName(), file.getSizeBytes(), file.getMimeType()));
    }

    /**
     * Makes the application own exactly these files. New ones become attached, and files it owned
     * before that are no longer referenced are marked for deletion.
     */
    @Transactional
    public void syncAttachments(UUID userId, UUID applicationId, Set<UUID> referenced) {
        Map<UUID, StoredFile> locked = new HashMap<>();
        if (!referenced.isEmpty()) {
            repository.lockAllByIdAndUserId(referenced, userId).forEach(file -> locked.put(file.getId(), file));
        }
        for (UUID id : referenced) {
            StoredFile file = locked.get(id);
            if (file == null || !isUsable(file, applicationId)) {
                throw new InvalidFileException("An attached file is no longer available. Upload it again");
            }
            file.attachTo(applicationId);
        }
        for (StoredFile existing : repository.findAllByApplicationIdAndStatus(applicationId, FileStatus.ATTACHED)) {
            if (!referenced.contains(existing.getId())) {
                existing.markDeleting();
            }
        }
    }

    /** The application is going away: all its files are marked for deletion. */
    @Transactional
    public void releaseAll(UUID applicationId) {
        repository.findAllByApplicationIdAndStatus(applicationId, FileStatus.ATTACHED)
                .forEach(StoredFile::markDeleting);
    }

    /** Files with fresh signed links, by id. Files that are gone or being deleted are left out. */
    @Transactional(readOnly = true)
    public Map<UUID, FileResponse> getResponses(UUID userId, Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, FileResponse> result = new HashMap<>();
        for (StoredFile file : repository.findAllByIdInAndUserId(ids, userId)) {
            if (file.getStatus() != FileStatus.DELETING) {
                result.put(file.getId(), toResponse(file));
            }
        }
        return result;
    }

    /** Removes one batch of files from storage and then from the table. Returns how many were removed. */
    public int cleanup() {
        Instant cutoff = Instant.now().minus(properties.unattachedTtl());
        List<StoredFile> batch = repository.findCleanupCandidates(cutoff, PageRequest.of(0, CLEANUP_BATCH));
        int removed = 0;
        for (StoredFile file : batch) {
            try {
                fileStorage.delete(file.getStorageKey());
                repository.deleteById(file.getId());
                removed++;
            } catch (RuntimeException e) {
                // Storage is down or the row is locked: the next run tries again.
                log.warn("Could not remove stored file {}", file.getId(), e);
            }
        }
        return removed;
    }

    private boolean isUsable(StoredFile file, UUID applicationId) {
        if (file.getStatus() == FileStatus.PENDING) {
            return true;
        }
        return file.getStatus() == FileStatus.ATTACHED
                && applicationId != null
                && applicationId.equals(file.getApplicationId());
    }

    private FileResponse toResponse(StoredFile file) {
        return new FileResponse(
                file.getId(),
                file.getOriginalName(),
                file.getSizeBytes(),
                file.getMimeType(),
                fileStorage.signedDownloadUrl(file.getStorageKey(), properties.urlTtl()));
    }

    private byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new InvalidFileException("The file could not be read");
        }
    }

    private static String cleanName(String raw) {
        String name = raw == null ? "" : raw.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** The first bytes must look like the claimed type, so an executable cannot be renamed to .pdf. */
    private static boolean matchesContent(String extension, byte[] bytes) {
        return switch (extension) {
            case "pdf" -> startsWith(bytes, '%', 'P', 'D', 'F', '-');
            case "png" -> startsWith(bytes, 0x89, 'P', 'N', 'G');
            case "jpg", "jpeg" -> startsWith(bytes, 0xFF, 0xD8, 0xFF);
            case "webp" -> startsWith(bytes, 'R', 'I', 'F', 'F')
                    && bytes.length >= 12
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            case "docx" -> startsWith(bytes, 0x50, 0x4B, 0x03, 0x04);
            case "doc" -> startsWith(bytes, 0xD0, 0xCF, 0x11, 0xE0);
            case "txt" -> hasNoNullBytes(bytes);
            default -> false;
        };
    }

    private static boolean startsWith(byte[] bytes, int... prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if ((bytes[i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasNoNullBytes(byte[] bytes) {
        int length = Math.min(bytes.length, 8192);
        for (int i = 0; i < length; i++) {
            if (bytes[i] == 0) {
                return false;
            }
        }
        return true;
    }
}