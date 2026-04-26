package com.events.platform.form.dto;

import com.events.platform.form.entity.FieldType;
import com.events.platform.form.entity.FormField;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
public record FieldDto(
        Long id,
        Long formId,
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
    public static FieldDto from(FormField f) {
        return FieldDto.builder()
                .id(f.getId())
                .formId(f.getForm() == null ? null : f.getForm().getId())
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
