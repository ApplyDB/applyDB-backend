package com.applyDB.module.template.service;

import com.applyDB.common.exception.ResourceNotFoundException;
import com.applyDB.module.template.dto.CreateFieldRequest;
import com.applyDB.module.template.dto.CreateTemplateRequest;
import com.applyDB.module.template.dto.FieldDefinition;
import com.applyDB.module.template.dto.TemplateResponse;
import com.applyDB.module.template.dto.TemplateStructure;
import com.applyDB.module.template.dto.TemplateSummaryResponse;
import com.applyDB.module.template.dto.UpdateTemplateRequest;
import com.applyDB.module.template.entity.Template;
import com.applyDB.module.template.exception.InvalidTemplateException;
import com.applyDB.module.template.mapper.TemplateMapper;
import com.applyDB.module.template.repository.TemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final TemplateMapper templateMapper;
    private final TemplateStructureValidator structureValidator;
    private final FieldFactory fieldFactory;

    @Transactional
    public TemplateResponse create(UUID userId, CreateTemplateRequest request) {
        TemplateStructure structure = new TemplateStructure(buildFields(request.fields()));
        structureValidator.validate(structure);

        Template template = Template.builder()
                .userId(userId)
                .name(request.name().strip())
                .description(blankToNull(request.description()))
                .structure(structure)
                .build();

        return templateMapper.toResponse(templateRepository.saveAndFlush(template));
    }

    @Transactional(readOnly = true)
    public List<TemplateSummaryResponse> findAll(UUID userId) {
        return templateRepository.findAllByUserIdOrderByDefaultTemplateDescCreatedAtDesc(userId)
                .stream()
                .map(templateMapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public TemplateResponse findById(UUID userId, UUID id) {
        return templateMapper.toResponse(getOwned(userId, id));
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

    private List<FieldDefinition> buildFields(List<CreateFieldRequest> requests) {
        if (requests == null) {
            return List.of();
        }
        Set<String> usedIds = new HashSet<>();
        List<FieldDefinition> fields = new ArrayList<>();
        for (CreateFieldRequest request : requests) {
            FieldDefinition field = fieldFactory.create(request, fields.size() + 1, usedIds);
            usedIds.add(field.id());
            fields.add(field);
        }
        return fields;
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}