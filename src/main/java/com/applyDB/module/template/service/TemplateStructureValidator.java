package com.applyDB.module.template.service;

import com.applyDB.module.template.dto.FieldConfig;
import com.applyDB.module.template.dto.FieldDefinition;
import com.applyDB.module.template.dto.FieldType;
import com.applyDB.module.template.dto.TemplateStructure;
import com.applyDB.module.template.exception.InvalidTemplateException;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class TemplateStructureValidator {

    static final int MAX_FIELDS = 50;
    static final int MAX_OPTIONS = 50;
    static final int MAX_NAME_LENGTH = 100;
    static final int MAX_OPTION_LENGTH = 100;
    static final int MAX_PLACEHOLDER_LENGTH = 255;

    private static final Pattern FIELD_ID = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    public void validate(TemplateStructure structure) {
        List<FieldDefinition> fields = structure.fields();

        if (fields.size() > MAX_FIELDS) {
            throw new InvalidTemplateException("A template can have at most " + MAX_FIELDS + " fields");
        }

        Set<String> ids = new HashSet<>();
        for (FieldDefinition field : fields) {
            validateField(field);
            if (!ids.add(field.id())) {
                throw new InvalidTemplateException("Duplicate field id: " + field.id());
            }
        }
    }

    private void validateField(FieldDefinition field) {
        if (field.id() == null || !FIELD_ID.matcher(field.id()).matches()) {
            throw new InvalidTemplateException("Invalid field id");
        }
        if (field.name() == null || field.name().isBlank()) {
            throw new InvalidTemplateException("Field name is required");
        }
        if (field.name().length() > MAX_NAME_LENGTH) {
            throw invalid(field, "name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        if (field.type() == null) {
            throw invalid(field, "type is required");
        }
        if (field.placeholder() != null && field.placeholder().length() > MAX_PLACEHOLDER_LENGTH) {
            throw invalid(field, "placeholder must be at most " + MAX_PLACEHOLDER_LENGTH + " characters");
        }
        validateConfig(field);
    }

    private void validateConfig(FieldDefinition field) {
        FieldType type = field.type();
        FieldConfig config = field.config();

        if (type == FieldType.SELECT || type == FieldType.MULTI_SELECT) {
            validateOptions(field, config.options());
        } else if (!config.options().isEmpty()) {
            throw invalid(field, "options are only allowed on select fields");
        }

        if (type == FieldType.NUMBER) {
            if (config.min() != null && config.max() != null && config.min().compareTo(config.max()) > 0) {
                throw invalid(field, "min must not be greater than max");
            }
        } else if (config.min() != null || config.max() != null) {
            throw invalid(field, "min and max are only allowed on number fields");
        }
    }

    private void validateOptions(FieldDefinition field, List<String> options) {
        if (options.isEmpty()) {
            throw invalid(field, "at least one option is required");
        }
        if (options.size() > MAX_OPTIONS) {
            throw invalid(field, "at most " + MAX_OPTIONS + " options are allowed");
        }

        Set<String> seen = new HashSet<>();
        for (String option : options) {
            if (option == null || option.isBlank()) {
                throw invalid(field, "options must not be blank");
            }
            if (option.length() > MAX_OPTION_LENGTH) {
                throw invalid(field, "each option must be at most " + MAX_OPTION_LENGTH + " characters");
            }
            if (!seen.add(option.strip().toLowerCase(Locale.ROOT))) {
                throw invalid(field, "options must be unique");
            }
        }
    }

    private static InvalidTemplateException invalid(FieldDefinition field, String message) {
        return new InvalidTemplateException("Field '" + field.name() + "': " + message);
    }
}