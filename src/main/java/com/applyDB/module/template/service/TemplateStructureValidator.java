package com.applyDB.module.template.service;

import com.applyDB.module.template.dto.FieldDefinition;
import com.applyDB.module.template.dto.FieldType;
import com.applyDB.module.template.dto.SelectOption;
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
    static final int MAX_LABEL_LENGTH = 100;
    static final int MAX_PLACEHOLDER_LENGTH = 255;
    static final int MAX_TEXT_LENGTH = 10_000;

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    public void validate(TemplateStructure structure) {
        List<FieldDefinition> fields = structure.fields();

        if (fields.size() > MAX_FIELDS) {
            throw new InvalidTemplateException("A template can have at most " + MAX_FIELDS + " fields");
        }

        Set<String> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (FieldDefinition field : fields) {
            if (field == null) {
                throw new InvalidTemplateException("Fields must not contain null");
            }
            validateField(field);
            if (!ids.add(field.id())) {
                throw new InvalidTemplateException("Duplicate field id: " + field.id());
            }
            if (!names.add(field.name().toLowerCase(Locale.ROOT))) {
                throw new InvalidTemplateException("Two fields are named '" + field.name() + "'");
            }
        }
    }

    private void validateField(FieldDefinition field) {
        if (field.id() == null || !ID.matcher(field.id()).matches()) {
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

        FieldType type = field.type();

        if (type == FieldType.SELECT || type == FieldType.MULTI_SELECT) {
            validateOptions(field);
        } else if (field.options() != null) {
            throw invalid(field, "options are only allowed on select fields");
        }

        if (type == FieldType.NUMBER) {
            if (field.min() != null && field.max() != null && field.min().compareTo(field.max()) > 0) {
                throw invalid(field, "min must not be greater than max");
            }
        } else if (field.min() != null || field.max() != null) {
            throw invalid(field, "min and max are only allowed on number fields");
        }

        if (type == FieldType.TEXT || type == FieldType.TEXTAREA) {
            Integer maxLength = field.maxLength();
            if (maxLength != null && (maxLength < 1 || maxLength > MAX_TEXT_LENGTH)) {
                throw invalid(field, "maxLength must be between 1 and " + MAX_TEXT_LENGTH);
            }
        } else if (field.maxLength() != null) {
            throw invalid(field, "maxLength is only allowed on text fields");
        }
    }

    private void validateOptions(FieldDefinition field) {
        List<SelectOption> options = field.options();
        if (options == null || options.isEmpty()) {
            throw invalid(field, "at least one option is required");
        }
        if (options.size() > MAX_OPTIONS) {
            throw invalid(field, "at most " + MAX_OPTIONS + " options are allowed");
        }

        Set<String> ids = new HashSet<>();
        Set<String> labels = new HashSet<>();
        for (SelectOption option : options) {
            if (option == null) {
                throw invalid(field, "options must not be null");
            }
            if (option.id() == null || !ID.matcher(option.id()).matches()) {
                throw invalid(field, "invalid option id");
            }
            if (option.label() == null || option.label().isBlank()) {
                throw invalid(field, "options must not be blank");
            }
            if (option.label().length() > MAX_LABEL_LENGTH) {
                throw invalid(field, "each option must be at most " + MAX_LABEL_LENGTH + " characters");
            }
            if (!ids.add(option.id())) {
                throw invalid(field, "duplicate option id");
            }
            if (!labels.add(option.label().toLowerCase(Locale.ROOT))) {
                throw invalid(field, "options must be unique");
            }
        }
    }

    private static InvalidTemplateException invalid(FieldDefinition field, String message) {
        return new InvalidTemplateException("Field '" + field.name() + "': " + message);
    }
}