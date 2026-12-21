package com.applyDB.module.template.service;

import com.applyDB.common.exception.ResourceNotFoundException;
import com.applyDB.module.template.dto.TemplateSnapshotSource;
import com.applyDB.module.template.dto.FieldDefinition;
import com.applyDB.module.template.dto.SaveTemplateRequest;
import com.applyDB.module.template.dto.SelectOption;
import com.applyDB.module.template.dto.TemplateResponse;
import com.applyDB.module.template.dto.TemplateStructure;
import com.applyDB.module.template.dto.UpdateTemplateRequest;
import com.applyDB.module.template.entity.Template;
import com.applyDB.module.template.exception.InvalidTemplateException;
import com.applyDB.module.template.mapper.TemplateMapper;
import com.applyDB.module.template.repository.TemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final TemplateMapper templateMapper;
    private final TemplateStructureValidator structureValidator;

    @Transactional
    public TemplateResponse create(UUID userId, SaveTemplateRequest request) {
        TemplateStructure structure = buildStructure(request.fields());

        Template template = Template.builder()
                .userId(userId)
                .name(request.name().strip())
                .description(blankToNull(request.description()))
                .structure(structure)
                .build();

        return templateMapper.toResponse(templateRepository.saveAndFlush(template));
    }

    @Transactional(readOnly = true)
    public List<TemplateResponse> findAll(UUID userId) {
        return templateRepository.findAllByUserIdOrderByDefaultTemplateDescCreatedAtDesc(userId)
                .stream()
                .map(templateMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TemplateResponse findById(UUID userId, UUID id) {
        return templateMapper.toResponse(getOwned(userId, id));
    }

    /** Replaces name, description and all fields at once. */
    @Transactional
    public TemplateResponse replace(UUID userId, UUID id, SaveTemplateRequest request) {
        Template template = getOwned(userId, id);
        TemplateStructure structure = buildStructure(request.fields());

        template.update(request.name().strip(), blankToNull(request.description()));
        template.replaceStructure(structure);
        return templateMapper.toResponse(templateRepository.saveAndFlush(template));
    }

    @Transactional
    public TemplateResponse update(UUID userId, UUID id, UpdateTemplateRequest request) {
        Template template = getOwned(userId, id);

        String name = request.name() == null ? template.getName() : request.name().strip();
        if (name.isEmpty()) {
            throw new InvalidTemplateException("Template name must not be blank");
        }
        String description = request.description() == null
                ? template.getDescription()
                : blankToNull(request.description());

        template.update(name, description);
        return templateMapper.toResponse(templateRepository.saveAndFlush(template));
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        getOwned(userId, id).softDelete();
    }

    @Transactional
    public TemplateResponse setDefault(UUID userId, UUID id) {
        Template target = getOwned(userId, id);
        if (target.isDefaultTemplate()) {
            return templateMapper.toResponse(target);
        }

        // The partial unique index is not deferrable: clear the old default first.
        templateRepository.findByUserIdAndDefaultTemplateTrue(userId).ifPresent(current -> {
            current.unmarkDefault();
            templateRepository.flush();
        });

        target.markDefault();
        return templateMapper.toResponse(templateRepository.saveAndFlush(target));
    }

    private Template getOwned(UUID userId, UUID id) {
        return templateRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Template not found"));
    }

    private TemplateStructure buildStructure(List<FieldDefinition> fields) {
        TemplateStructure structure = new TemplateStructure(
                fields.stream().map(this::normalize).toList());
        structureValidator.validate(structure);
        return structure;
    }

    /** Trims text. The client owns field and option ids; the validator checks them. */
    private FieldDefinition normalize(FieldDefinition field) {
        if (field == null) {
            return null;
        }
        return new FieldDefinition(
                strip(field.id()),
                strip(field.name()),
                field.type(),
                field.required(),
                blankToNull(field.placeholder()),
                field.maxLength(),
                field.min(),
                field.max(),
                field.options() == null ? null : field.options().stream().map(this::normalize).toList()
        );
    }

    private SelectOption normalize(SelectOption option) {
        if (option == null) {
            return null;
        }
        return new SelectOption(strip(option.id()), strip(option.label()));
    }

    private String strip(String value) {
        return value == null ? null : value.strip();
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }

    /** For other modules: the owner's template name and fields, to copy into a snapshot. */
    @Transactional(readOnly = true)
    public TemplateSnapshotSource getSnapshotSource(UUID userId, UUID id) {
        Template template = getOwned(userId, id);
        return new TemplateSnapshotSource(
                template.getId(),
                template.getName(),
                template.getStructure().fields());
    }

    /** For other modules: trims and validates field definitions with the template rules. */
    public List<FieldDefinition> normalizeAndValidateFields(List<FieldDefinition> fields) {
        return buildStructure(fields).fields();
    }

    /** For other modules: how many templates the user has (deleted ones are not counted). */
    @Transactional(readOnly = true)
    public long count(UUID userId) {
        return templateRepository.countByUserId(userId);
    }
}