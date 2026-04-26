package com.events.platform.form.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.form.dto.FieldDto;
import com.events.platform.form.dto.FormRequests;
import com.events.platform.form.service.FieldService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class FieldController {

    private final FieldService fieldService;

    @GetMapping("/api/forms/{formId}/fields")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<FieldDto>> list(@PathVariable Long formId) {
        return ApiResponse.ok(fieldService.listForForm(formId).stream().map(FieldDto::from).toList());
    }

    @PostMapping("/api/forms/{formId}/fields")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<FieldDto> create(@PathVariable Long formId,
                                        @Valid @RequestBody FormRequests.CreateField req) {
        return ApiResponse.ok(FieldDto.from(fieldService.create(formId, req)), "Field created");
    }

    @PostMapping("/api/forms/{formId}/fields/reorder")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> reorder(@PathVariable Long formId,
                                     @RequestBody FormRequests.ReorderFields req) {
        fieldService.reorder(formId, req.fieldIds());
        return ApiResponse.message("Fields reordered");
    }

    @PutMapping("/api/fields/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<FieldDto> update(@PathVariable Long id,
                                        @Valid @RequestBody FormRequests.UpdateField req) {
        return ApiResponse.ok(FieldDto.from(fieldService.update(id, req)), "Field updated");
    }

    @DeleteMapping("/api/fields/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        fieldService.delete(id);
        return ApiResponse.message("Field deleted");
    }
}
