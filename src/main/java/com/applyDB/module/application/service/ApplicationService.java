package com.applyDB.module.application.service;

import com.applyDB.common.exception.ResourceNotFoundException;
import com.applyDB.module.application.dto.ApplicationResponse;
import com.applyDB.module.application.dto.ApplicationSchema;
import com.applyDB.module.application.dto.ApplicationStatus;
import com.applyDB.module.application.dto.CreateApplicationRequest;
import com.applyDB.module.application.dto.UpdateApplicationRequest;
import com.applyDB.module.application.entity.Application;
import com.applyDB.module.application.exception.InvalidApplicationException;
import com.applyDB.module.application.mapper.ApplicationMapper;
import com.applyDB.module.application.repository.ApplicationRepository;
import com.applyDB.module.file.dto.FileResponse;
import com.applyDB.module.file.service.FileService;
import com.applyDB.module.template.dto.FieldDefinition;
import com.applyDB.module.template.dto.FieldType;
import com.applyDB.module.template.dto.TemplateSnapshotSource;
import com.applyDB.module.template.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.applyDB.module.application.dto.ApplicationPageResponse;
import com.applyDB.module.application.dto.ApplicationSearchRequest;
import com.applyDB.module.application.repository.ApplicationSearchCriteria;
import com.applyDB.module.application.repository.ApplicationSort;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationMapper applicationMapper;
    private final ApplicationDataValidator dataValidator;
    private final TemplateService templateService;
    private final FileService fileService;

    @Transactional
    public ApplicationResponse create(UUID userId, CreateApplicationRequest request) {
        // 404 when the template is missing, deleted or not the user's.
        TemplateSnapshotSource source = templateService.getSnapshotSource(userId, request.templateId());
        ApplicationSchema schema = new ApplicationSchema(source.name(), Instant.now().toString(), source.fields());

        // Validate first: a rejected request rolls back, so no index is used up.
        Map<String, Object> data = dataValidator.validate(userId, null, schema.fields(), request.data());
        int index = applicationRepository.nextIndex(userId);

        Application application = Application.builder()
                .userId(userId)
                .templateId(source.id())
                .appIndex(index)
                .company(request.company().strip())
                .position(request.position().strip())
                .appliedDate(request.appliedDate())
                .status(request.status())
                .notes(blankToNull(request.notes()))
                .schema(schema)
                .data(data)
                .build();

        Application saved = applicationRepository.saveAndFlush(application);
        fileService.syncAttachments(userId, saved.getId(),
                dataValidator.referencedFileIds(schema.fields(), data));
        return toResponse(userId, saved);
    }

    @Transactional(readOnly = true)
    public ApplicationPageResponse search(UUID userId, ApplicationSearchRequest request) {
        ApplicationSearchCriteria criteria = toCriteria(userId, request);

        long total = applicationRepository.countMatching(criteria);
        int size = request.size();
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        // A page past the end returns the last page.
        int page = Math.min(request.page(), totalPages);

        List<ApplicationResponse> items = applicationRepository
                .findMatching(criteria, (page - 1) * size, size)
                .stream()
                .map(applicationMapper::toResponse)
                .toList();

        return new ApplicationPageResponse(withFileUrls(userId, items), page, size, total, totalPages);
    }

    private ApplicationSearchCriteria toCriteria(UUID userId, ApplicationSearchRequest request) {
        LocalDate date = parseDate(request.date(), "date");
        LocalDate from = parseDate(request.from(), "from");
        LocalDate to = parseDate(request.to(), "to");

        if (date != null) {
            if (from != null || to != null) {
                throw new InvalidApplicationException("Use either date or from/to, not both");
            }
            from = date;
            to = date;
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidApplicationException("from must not be after to");
        }

        List<ApplicationStatus> statuses = request.status().stream()
                .filter(value -> !value.isBlank())
                .map(this::parseStatus)
                .toList();

        String sortParam = blankToNull(request.sort());
        ApplicationSort sort = sortParam == null
                ? ApplicationSort.APPLIED_DATE
                : ApplicationSort.fromParam(sortParam)
                .orElseThrow(() -> new InvalidApplicationException("Unknown sort"));

        String dir = blankToNull(request.dir());
        if (dir != null && !dir.equals("asc") && !dir.equals("desc")) {
            throw new InvalidApplicationException("dir must be asc or desc");
        }

        return new ApplicationSearchCriteria(userId, blankToNull(request.q()),
                blankToNull(request.company()), statuses, from, to, sort, "asc".equals(dir));
    }

    private ApplicationStatus parseStatus(String value) {
        try {
            return ApplicationStatus.fromLabel(value);
        } catch (IllegalArgumentException e) {
            throw new InvalidApplicationException("Unknown status");
        }
    }

    private LocalDate parseDate(String value, String name) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.strip());
        } catch (DateTimeParseException e) {
            throw new InvalidApplicationException(name + " must be a date (yyyy-MM-dd)");
        }
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(UUID userId, UUID id) {
        return toResponse(userId, getOwned(userId, id));
    }

    /** Partial update: a null property in the request means "leave unchanged". */
    @Transactional
    public ApplicationResponse update(UUID userId, UUID id, UpdateApplicationRequest request) {
        Application application = getOwned(userId, id);

        application.update(
                request.company() == null ? application.getCompany() : requireText(request.company(), "Company"),
                request.position() == null ? application.getPosition() : requireText(request.position(), "Position"),
                request.appliedDate() == null ? application.getAppliedDate() : request.appliedDate(),
                request.status() == null ? application.getStatus() : request.status(),
                request.notes() == null ? application.getNotes() : blankToNull(request.notes()));

        ApplicationSchema schema = application.getSchema();
        boolean valuesChanged = false;
        if (request.fields() != null) {
            schema = new ApplicationSchema(
                    schema.templateName(),
                    schema.capturedAt(),
                    templateService.normalizeAndValidateFields(request.fields()));
            application.replaceSchema(schema);
            valuesChanged = true;
        }

        if (request.data() != null) {
            application.replaceData(dataValidator.validate(userId, id, schema.fields(), request.data()));
            valuesChanged = true;
        } else if (request.fields() != null) {
            application.replaceData(dataValidator.reconcile(schema.fields(), application.getData()));
        }

        if (valuesChanged) {
            fileService.syncAttachments(userId, id,
                    dataValidator.referencedFileIds(schema.fields(), application.getData()));
        }

        return toResponse(userId, applicationRepository.saveAndFlush(application));
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        Application application = getOwned(userId, id);
        fileService.releaseAll(application.getId());
        applicationRepository.delete(application);
    }

    /** Number of applications per status. Every status is present, with 0 when there are none. */
    @Transactional(readOnly = true)
    public Map<ApplicationStatus, Long> countByStatus(UUID userId) {
        Map<ApplicationStatus, Long> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0L);
        }
        applicationRepository.countGroupedByStatus(userId)
                .forEach(row -> counts.put(row.status(), row.count()));
        return counts;
    }

    private ApplicationResponse toResponse(UUID userId, Application application) {
        return withFileUrls(userId, List.of(applicationMapper.toResponse(application))).getFirst();
    }

    /**
     * Replaces each stored file value ({id, name, size, mimeType}) with the full file object,
     * including a fresh signed link. One query for all files of all responses.
     */
    private List<ApplicationResponse> withFileUrls(UUID userId, List<ApplicationResponse> responses) {
        Set<UUID> ids = new LinkedHashSet<>();
        for (ApplicationResponse response : responses) {
            ids.addAll(dataValidator.referencedFileIds(response.schema().fields(), response.data()));
        }
        if (ids.isEmpty()) {
            return responses;
        }
        Map<UUID, FileResponse> files = fileService.getResponses(userId, ids);

        return responses.stream().map(response -> {
            Map<String, Object> data = new LinkedHashMap<>(response.data());
            for (FieldDefinition field : response.schema().fields()) {
                if (field.type() != FieldType.FILE) {
                    continue;
                }
                UUID fileId = ApplicationDataValidator.fileIdOf(data.get(field.id()));
                if (fileId != null) {
                    data.put(field.id(), files.get(fileId)); // null if the file is gone
                }
            }
            return response.withData(data);
        }).toList();
    }

    private Application getOwned(UUID userId, UUID id) {
        return applicationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private String requireText(String value, String label) {
        String text = value.strip();
        if (text.isEmpty()) {
            throw new InvalidApplicationException(label + " must not be blank");
        }
        return text;
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}