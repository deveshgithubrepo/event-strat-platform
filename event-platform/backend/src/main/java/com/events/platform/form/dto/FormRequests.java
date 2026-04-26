package com.events.platform.form.dto;

import com.events.platform.form.entity.FieldType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public final class FormRequests {
    private FormRequests() {}

    public record CreateForm(
            @NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 120) @Pattern(regexp = "^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$") String slug,
            String description,
            Boolean multiStep,
            Long siteId,
            String successMessage
    ) {}

    public record UpdateForm(
            @Size(max = 255) String name,
            String description,
            Boolean multiStep,
            Long siteId,
            String successMessage
    ) {}

    public record CreateField(
            @NotNull FieldType type,
            @NotBlank @Size(max = 80) @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_]*$",
                    message = "fieldKey must start with a letter and contain only letters/digits/underscores") String fieldKey,
            @NotBlank @Size(max = 255) String label,
            @Size(max = 255) String placeholder,
            @Size(max = 500) String helpText,
            Boolean required,
            Integer step,
            List<Map<String, Object>> options,
            Map<String, Object> validation,
            Map<String, Object> conditional
    ) {}

    public record UpdateField(
            FieldType type,
            @Size(max = 255) String label,
            @Size(max = 255) String placeholder,
            @Size(max = 500) String helpText,
            Boolean required,
            Integer step,
            List<Map<String, Object>> options,
            Map<String, Object> validation,
            Map<String, Object> conditional
    ) {}

    public record ReorderFields(List<Long> fieldIds) {}

    public record SubmitForm(@NotNull Map<String, Object> data) {}
}
