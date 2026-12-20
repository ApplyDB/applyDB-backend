package com.applyDB.module.template.service;

import com.applyDB.common.exception.ResourceNotFoundException;
import com.applyDB.module.template.dto.CreateFieldRequest;
import com.applyDB.module.template.dto.CreateTemplateRequest;
import com.applyDB.module.template.dto.FieldDefinition;
import com.applyDB.module.template.dto.ReorderFieldsRequest;
import com.applyDB.module.template.dto.TemplateResponse;
import com.applyDB.module.template.dto.TemplateStructure;
import com.applyDB.module.template.dto.TemplateSummaryResponse;
import com.applyDB.module.template.dto.UpdateFieldRequest;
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
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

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

    @Transactional
    public TemplateResponse addField(UUID userId, UUID id, CreateFieldRequest request) {
        Template template = getOwned(userId, id);
        List<FieldDefinition> fields = new ArrayList<>(template.getStructure().fields());

        Set<String> usedIds = fields.stream().map(FieldDefinition::id).collect(Collectors.toSet());
        fields.add(fieldFactory.create(request, fields.size() + 1, usedIds));

        return saveFields(template, fields);
    }

    @Transactional
    public TemplateResponse updateField(UUID userId, UUID id, String fieldId, UpdateFieldRequest request) {
        Template template = getOwned(userId, id);
        List<FieldDefinition> fields = new ArrayList<>(template.getStructure().fields());

        int index = indexOfField(fields, fieldId);
        fields.set(index, fieldFactory.update(fields.get(index), request));

        return saveFields(template, fields);
    }

    @Transactional
    public TemplateResponse deleteField(UUID userId, UUID id, String fieldId) {
        Template template = getOwned(userId, id);
        List<FieldDefinition> fields = new ArrayList<>(template.getStructure().fields());

        fields.remove(indexOfField(fields, fieldId));

        return saveFields(template, fields);
    }

    @Transactional
    public TemplateResponse reorderFields(UUID userId, UUID id, ReorderFieldsRequest request) {
        Template template = getOwned(userId, id);
        List<FieldDefinition> fields = template.getStructure().fields();
        List<String> requested = request.fieldIds();

        Map<String, FieldDefinition> byId = fields.stream()
                .collect(Collectors.toMap(FieldDefinition::id, Function.identity()));

        boolean exactPermutation = requested.size() == fields.size()
                && new HashSet<>(requested).size() == requested.size()
                && byId.keySet().containsAll(requested);
        if (!exactPermutation) {
            throw new InvalidTemplateException("fieldIds must list every field exactly once");
        }

        List<FieldDefinition> ordered = requested.stream().map(byId::get).toList();
        return saveFields(template, ordered);
    }

    private TemplateResponse saveFields(Template template, List<FieldDefinition> fields) {
        TemplateStructure structure = new TemplateStructure(renumber(fields));
        structureValidator.validate(structure);

        template.replaceStructure(structure);
        return templateMapper.toResponse(templateRepository.saveAndFlush(template));
    }

    private List<FieldDefinition> renumber(List<FieldDefinition> fields) {
        List<FieldDefinition> result = new ArrayList<>(fields.size());
        for (int i = 0; i < fields.size(); i++) {
            FieldDefinition f = fields.get(i);
            result.add(new FieldDefinition(
                    f.id(), f.name(), f.type(), f.required(), i + 1,
                    f.placeholder(), f.visible(), f.config()));
        }
        return result;
    }

    private int indexOfField(List<FieldDefinition> fields, String fieldId) {
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i).id().equals(fieldId)) {
                return i;
            }
        }
        throw new ResourceNotFoundException("Field not found");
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