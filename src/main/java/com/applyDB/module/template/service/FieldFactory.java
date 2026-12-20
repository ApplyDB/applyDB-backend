package com.applyDB.module.template.service;

import com.applyDB.module.template.dto.CreateFieldRequest;
import com.applyDB.module.template.dto.FieldConfig;
import com.applyDB.module.template.dto.FieldDefinition;
import com.applyDB.module.template.dto.UpdateFieldRequest;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
public class FieldFactory {

    public FieldDefinition create(CreateFieldRequest request, int displayOrder, Set<String> usedIds) {
        return new FieldDefinition(
                newId(usedIds),
                request.name().strip(),
                request.type(),
                request.required(),
                displayOrder,
                blankToNull(request.placeholder()),
                request.visible(),
                cleanConfig(request.config())
        );
    }

    /** A null property in the request means "leave unchanged". */
    public FieldDefinition update(FieldDefinition existing, UpdateFieldRequest request) {
        return new FieldDefinition(
                existing.id(),
                request.name() == null ? existing.name() : request.name().strip(),
                request.type() == null ? existing.type() : request.type(),
                request.required() == null ? existing.required() : request.required(),
                existing.displayOrder(),
                request.placeholder() == null ? existing.placeholder() : blankToNull(request.placeholder()),
                request.visible() == null ? existing.visible() : request.visible(),
                request.config() == null ? existing.config() : cleanConfig(request.config())
        );
    }

    private String newId(Set<String> usedIds) {
        String id;
        do {
            id = "f" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        } while (usedIds.contains(id));
        return id;
    }

    private FieldConfig cleanConfig(FieldConfig config) {
        if (config == null) {
            return null;
        }
        return new FieldConfig(
                config.options().stream().map(String::strip).toList(),
                config.min(),
                config.max()
        );
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}