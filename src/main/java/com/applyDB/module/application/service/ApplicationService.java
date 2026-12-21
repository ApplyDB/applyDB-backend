package com.applyDB.module.application.service;

import com.applyDB.common.exception.ResourceNotFoundException;
import com.applyDB.module.application.dto.ApplicationResponse;
import com.applyDB.module.application.dto.ApplicationSchema;
import com.applyDB.module.application.dto.CreateApplicationRequest;
import com.applyDB.module.application.dto.UpdateApplicationRequest;
import com.applyDB.module.application.entity.Application;
import com.applyDB.module.application.exception.InvalidApplicationException;
import com.applyDB.module.application.mapper.ApplicationMapper;
import com.applyDB.module.application.repository.ApplicationRepository;
import com.applyDB.module.template.dto.TemplateSnapshotSource;
import com.applyDB.module.template.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.applyDB.module.application.dto.ApplicationStatus;
import java.util.EnumMap;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationMapper applicationMapper;
    private final ApplicationDataValidator dataValidator;
    private final TemplateService templateService;

    @Transactional
    public ApplicationResponse create(UUID userId, CreateApplicationRequest request) {
        // 404 when the template is missing, deleted or not the user's.
        TemplateSnapshotSource source = templateService.getSnapshotSource(userId, request.templateId());
        ApplicationSchema schema = new ApplicationSchema(source.name(), Instant.now().toString(), source.fields());

        // Validate first: a rejected request rolls back, so no index is used up.
        Map<String, Object> data = dataValidator.validate(schema.fields(), request.data());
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

        return applicationMapper.toResponse(applicationRepository.saveAndFlush(application));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(UUID userId) {
        return applicationRepository.findAllByUserIdOrderByAppIndexDesc(userId)
                .stream()
                .map(applicationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(UUID userId, UUID id) {
        return applicationMapper.toResponse(getOwned(userId, id));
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
        if (request.fields() != null) {
            schema = new ApplicationSchema(
                    schema.templateName(),
                    schema.capturedAt(),
                    templateService.normalizeAndValidateFields(request.fields()));
            application.replaceSchema(schema);
        }

        if (request.data() != null) {
            application.replaceData(dataValidator.validate(schema.fields(), request.data()));
        } else if (request.fields() != null) {
            application.replaceData(dataValidator.reconcile(schema.fields(), application.getData()));
        }

        return applicationMapper.toResponse(applicationRepository.saveAndFlush(application));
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

    @Transactional
    public void delete(UUID userId, UUID id) {
        applicationRepository.delete(getOwned(userId, id));
    }
}