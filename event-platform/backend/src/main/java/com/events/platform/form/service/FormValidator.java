package com.events.platform.form.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.form.entity.FieldType;
import com.events.platform.form.entity.FormField;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@Component
public class FormValidator {

    private static final Pattern EMAIL_RE = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern URL_RE = Pattern.compile("^https?://.+", Pattern.CASE_INSENSITIVE);

    public void validate(List<FormField> fields, Map<String, Object> data) {
        for (FormField field : fields) {
            if (!isVisible(field, data)) continue;

            Object value = data.get(field.getFieldKey());
            boolean empty = isEmpty(value);

            if (field.isRequired() && empty) {
                throw new BadRequestException("Field '%s' is required".formatted(field.getFieldKey()));
            }
            if (empty) continue;

            switch (field.getType()) {
                case TEXT, TEXTAREA -> validateString(field, value);
                case EMAIL -> {
                    String s = String.valueOf(value);
                    if (!EMAIL_RE.matcher(s).matches()) {
                        throw new BadRequestException("Field '%s' must be a valid email".formatted(field.getFieldKey()));
                    }
                }
                case URL -> {
                    if (!URL_RE.matcher(String.valueOf(value)).matches()) {
                        throw new BadRequestException("Field '%s' must be a valid URL".formatted(field.getFieldKey()));
                    }
                }
                case NUMBER -> validateNumber(field, value);
                case PHONE -> {
                    String s = String.valueOf(value).replaceAll("[\\s\\-()]", "");
                    if (!s.matches("\\+?\\d{6,20}")) {
                        throw new BadRequestException("Field '%s' must be a valid phone".formatted(field.getFieldKey()));
                    }
                }
                case SELECT, RADIO -> validateInOptions(field, List.of(String.valueOf(value)));
                case MULTI_CHECKBOX -> {
                    if (!(value instanceof List<?> list)) {
                        throw new BadRequestException("Field '%s' must be an array".formatted(field.getFieldKey()));
                    }
                    validateInOptions(field, list.stream().map(String::valueOf).toList());
                }
                case CHECKBOX -> {
                    if (!(value instanceof Boolean)) {
                        throw new BadRequestException("Field '%s' must be true or false".formatted(field.getFieldKey()));
                    }
                }
                case DATE, FILE, HEADING, PARAGRAPH -> { /* lightweight types: no extra validation */ }
            }
        }
    }

    private boolean isVisible(FormField field, Map<String, Object> data) {
        Map<String, Object> cond = field.getConditional();
        if (cond == null || cond.isEmpty()) return true;
        // Simple model: { "field": "<key>", "equals": "<value>" }
        Object key = cond.get("field");
        Object expected = cond.get("equals");
        if (key == null) return true;
        Object actual = data.get(String.valueOf(key));
        return Objects.equals(String.valueOf(actual), String.valueOf(expected));
    }

    private boolean isEmpty(Object v) {
        if (v == null) return true;
        if (v instanceof String s) return s.isBlank();
        if (v instanceof List<?> l) return l.isEmpty();
        return false;
    }

    private void validateString(FormField field, Object value) {
        String s = String.valueOf(value);
        Map<String, Object> rules = field.getValidation();
        if (rules == null) return;
        Integer min = asInt(rules.get("minLength"));
        Integer max = asInt(rules.get("maxLength"));
        Object pattern = rules.get("pattern");
        if (min != null && s.length() < min) {
            throw new BadRequestException("Field '%s' must be at least %d characters"
                    .formatted(field.getFieldKey(), min));
        }
        if (max != null && s.length() > max) {
            throw new BadRequestException("Field '%s' must be at most %d characters"
                    .formatted(field.getFieldKey(), max));
        }
        if (pattern != null && !s.matches(String.valueOf(pattern))) {
            throw new BadRequestException("Field '%s' has invalid format".formatted(field.getFieldKey()));
        }
    }

    private void validateNumber(FormField field, Object value) {
        double n;
        try {
            n = Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new BadRequestException("Field '%s' must be a number".formatted(field.getFieldKey()));
        }
        Map<String, Object> rules = field.getValidation();
        if (rules == null) return;
        Number min = (Number) rules.get("min");
        Number max = (Number) rules.get("max");
        if (min != null && n < min.doubleValue()) {
            throw new BadRequestException("Field '%s' must be ≥ %s".formatted(field.getFieldKey(), min));
        }
        if (max != null && n > max.doubleValue()) {
            throw new BadRequestException("Field '%s' must be ≤ %s".formatted(field.getFieldKey(), max));
        }
    }

    private void validateInOptions(FormField field, List<String> values) {
        List<Map<String, Object>> options = field.getOptions();
        if (options == null || options.isEmpty()) return;
        var allowed = options.stream().map(o -> String.valueOf(o.get("value"))).toList();
        for (String v : values) {
            if (!allowed.contains(v)) {
                throw new BadRequestException("Field '%s' has an invalid option: %s"
                        .formatted(field.getFieldKey(), v));
            }
        }
    }

    private Integer asInt(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
