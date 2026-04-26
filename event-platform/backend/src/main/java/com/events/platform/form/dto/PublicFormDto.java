package com.events.platform.form.dto;

import com.events.platform.form.entity.FieldType;
import com.events.platform.form.entity.Form;
import com.events.platform.form.entity.FormField;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
public record PublicFormDto(
        String name,
        String slug,
        String description,
        boolean multiStep,
        String successMessage,
        List<PublicField> fields
) {
    @Builder
    public record PublicField(
            int step,
            int ord,
            FieldType type,
            String fieldKey,
            String label,
            String placeholder,
            String helpText,
            boolean required,
            List<Map<String, Object>> options,
            Map<String, Object> validation,
            Map<String, Object> conditional
    ) {
        public static PublicField from(FormField f) {
            return PublicField.builder()
                    .step(f.getStep())
                    .ord(f.getOrd())
                    .type(f.getType())
                    .fieldKey(f.getFieldKey())
                    .label(f.getLabel())
                    .placeholder(f.getPlaceholder())
                    .helpText(f.getHelpText())
                    .required(f.isRequired())
                    .options(f.getOptions())
                    .validation(f.getValidation())
                    .conditional(f.getConditional())
                    .build();
        }
    }

    public static PublicFormDto from(Form form, List<FormField> fields) {
        return PublicFormDto.builder()
                .name(form.getName())
                .slug(form.getSlug())
                .description(form.getDescription())
                .multiStep(form.isMultiStep())
                .successMessage(form.getSuccessMessage())
                .fields(fields.stream().map(PublicField::from).toList())
                .build();
    }
}
