package com.applyDB.module.application.service;

import com.applyDB.module.application.exception.InvalidApplicationException;
import com.applyDB.module.file.dto.FileInfo;
import com.applyDB.module.file.service.FileService;
import com.applyDB.module.template.dto.FieldDefinition;
import com.applyDB.module.template.dto.FieldType;
import com.applyDB.module.template.dto.SelectOption;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Validates submitted values against an application's field definitions and returns
 * them normalized: every field id present, with the same empty values the frontend uses.
 */
@Component
@RequiredArgsConstructor
public class ApplicationDataValidator {

    private static final int DEFAULT_TEXT_LIMIT = 10_000;
    private static final int URL_LIMIT = 2048;
    // Same rule as the frontend (src/lib/fields.ts).
    private static final Pattern URL_PATTERN =
            Pattern.compile("^https?://[^\\s.]+\\.\\S+$", Pattern.CASE_INSENSITIVE);

    private final FileService fileService;

    /** applicationId is null while the application is being created. */
    public Map<String, Object> validate(UUID userId, UUID applicationId,
                                        List<FieldDefinition> fields, Map<String, Object> data) {
        Set<String> knownIds = new HashSet<>();
        fields.forEach(field -> knownIds.add(field.id()));
        for (String key : data.keySet()) {
            if (!knownIds.contains(key)) {
                throw new InvalidApplicationException(
                        "Data contains a value for a field that does not exist in this application");
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        for (FieldDefinition field : fields) {
            result.put(field.id(), normalize(userId, applicationId, field, data.get(field.id())));
        }
        return result;
    }

    /**
     * Makes stored data match changed fields without complaining: drops removed fields,
     * clears stale options and resets values of the wrong type. Required rules are not applied.
     */
    public Map<String, Object> reconcile(List<FieldDefinition> fields, Map<String, Object> data) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (FieldDefinition field : fields) {
            Object value = data.get(field.id());
            result.put(field.id(), switch (field.type()) {
                case TEXT, TEXTAREA, DATE, URL -> value instanceof String text ? text : "";
                case NUMBER -> value instanceof Number number ? number : "";
                case BOOLEAN -> Boolean.TRUE.equals(value);
                case SELECT -> value instanceof String id && optionIds(field).contains(id) ? id : "";
                case MULTI_SELECT -> value instanceof List<?> items
                        ? items.stream()
                        .filter(item -> item instanceof String id && optionIds(field).contains(id))
                        .toList()
                        : List.of();
                case FILE -> value instanceof Map<?, ?> ? value : null;
            });
        }
        return result;
    }

    /** The ids of the files that these values point to. */
    public Set<UUID> referencedFileIds(List<FieldDefinition> fields, Map<String, Object> data) {
        Set<UUID> ids = new LinkedHashSet<>();
        for (FieldDefinition field : fields) {
            if (field.type() == FieldType.FILE) {
                UUID id = fileIdOf(data.get(field.id()));
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    /** The file id inside a stored or submitted FILE value, or null. */
    public static UUID fileIdOf(Object value) {
        if (value instanceof Map<?, ?> map && map.get("id") instanceof String text) {
            try {
                return UUID.fromString(text);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return null;
    }

    private Object normalize(UUID userId, UUID applicationId, FieldDefinition field, Object raw) {
        return switch (field.type()) {
            case TEXT, TEXTAREA -> text(field, raw);
            case URL -> url(field, raw);
            case DATE -> date(field, raw);
            case NUMBER -> number(field, raw);
            case BOOLEAN -> bool(field, raw);
            case SELECT -> select(field, raw);
            case MULTI_SELECT -> multiSelect(field, raw);
            case FILE -> file(userId, applicationId, field, raw);
        };
    }

    private Object text(FieldDefinition field, Object raw) {
        String value = asString(field, raw);
        if (value.isEmpty()) {
            requireFilled(field);
            return "";
        }
        int limit = field.maxLength() != null ? field.maxLength() : DEFAULT_TEXT_LIMIT;
        if (value.length() > limit) {
            throw invalid(field, "must be at most " + limit + " characters");
        }
        return value;
    }

    private Object url(FieldDefinition field, Object raw) {
        String value = asString(field, raw);
        if (value.isEmpty()) {
            requireFilled(field);
            return "";
        }
        if (value.length() > URL_LIMIT || !URL_PATTERN.matcher(value).matches()) {
            throw invalid(field, "must be a full link, such as https://example.com");
        }
        return value;
    }

    private Object date(FieldDefinition field, Object raw) {
        String value = asString(field, raw);
        if (value.isEmpty()) {
            requireFilled(field);
            return "";
        }
        try {
            LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw invalid(field, "must be a date in yyyy-MM-dd format");
        }
        return value;
    }

    private Object number(FieldDefinition field, Object raw) {
        if (raw == null || (raw instanceof String text && text.isBlank())) {
            requireFilled(field);
            return "";
        }
        if (!(raw instanceof Number number)) {
            throw invalid(field, "must be a number");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(number.toString());
        } catch (NumberFormatException e) {
            throw invalid(field, "must be a number");
        }
        if (field.min() != null && value.compareTo(field.min()) < 0) {
            throw invalid(field, "must be at least " + field.min().toPlainString());
        }
        if (field.max() != null && value.compareTo(field.max()) > 0) {
            throw invalid(field, "must be at most " + field.max().toPlainString());
        }
        return number;
    }

    private Object bool(FieldDefinition field, Object raw) {
        boolean value;
        if (raw == null) {
            value = false;
        } else if (raw instanceof Boolean flag) {
            value = flag;
        } else {
            throw invalid(field, "must be true or false");
        }
        if (!value && field.required()) {
            throw invalid(field, "must be checked");
        }
        return value;
    }

    private Object select(FieldDefinition field, Object raw) {
        String value = asString(field, raw);
        if (value.isEmpty()) {
            requireFilled(field);
            return "";
        }
        if (!optionIds(field).contains(value)) {
            throw invalid(field, "has an option that does not exist");
        }
        return value;
    }

    private Object multiSelect(FieldDefinition field, Object raw) {
        if (raw == null) {
            requireFilled(field);
            return List.of();
        }
        if (!(raw instanceof List<?> items)) {
            throw invalid(field, "must be a list of options");
        }
        Set<String> allowed = optionIds(field);
        Set<String> selected = new LinkedHashSet<>();
        for (Object item : items) {
            if (!(item instanceof String id) || !allowed.contains(id)) {
                throw invalid(field, "has an option that does not exist");
            }
            selected.add(id);
        }
        if (selected.isEmpty()) {
            requireFilled(field);
            return List.of();
        }
        return new ArrayList<>(selected);
    }

    /**
     * Only the file id is taken from the request. The name, size and type come from our own
     * record of the upload, so a client cannot claim different ones.
     */
    private Object file(UUID userId, UUID applicationId, FieldDefinition field, Object raw) {
        if (raw == null) {
            requireFilled(field);
            return null;
        }
        UUID fileId = fileIdOf(raw);
        if (fileId == null) {
            throw invalid(field, "must be an uploaded file");
        }
        FileInfo info = fileService.findUsable(userId, fileId, applicationId)
                .orElseThrow(() -> invalid(field, "the file was not found. Upload it again"));

        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", info.id().toString());
        value.put("name", info.name());
        value.put("size", info.size());
        value.put("mimeType", info.mimeType());
        return value;
    }

    /** Null and blank become an empty string; any other non-text value is rejected. */
    private String asString(FieldDefinition field, Object raw) {
        if (raw == null) {
            return "";
        }
        if (raw instanceof String text) {
            return text.strip();
        }
        throw invalid(field, "must be text");
    }

    private void requireFilled(FieldDefinition field) {
        if (field.required()) {
            throw invalid(field, "is required");
        }
    }

    private Set<String> optionIds(FieldDefinition field) {
        if (field.options() == null) {
            return Set.of();
        }
        return field.options().stream().map(SelectOption::id).collect(Collectors.toSet());
    }

    private InvalidApplicationException invalid(FieldDefinition field, String problem) {
        return new InvalidApplicationException("Field '" + field.name() + "': " + problem);
    }
}