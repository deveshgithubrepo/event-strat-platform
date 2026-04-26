package com.events.platform.site.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.site.dto.SectionDto;
import com.events.platform.site.dto.SectionRequests;
import com.events.platform.site.service.SectionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class SectionController {

    private final SectionService sectionService;

    @GetMapping("/api/pages/{pageId}/sections")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<SectionDto>> list(@PathVariable Long pageId) {
        return ApiResponse.ok(sectionService.listForPage(pageId).stream().map(SectionDto::from).toList());
    }

    @PostMapping("/api/pages/{pageId}/sections")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SectionDto> create(@PathVariable Long pageId,
                                          @Valid @RequestBody SectionRequests.CreateSection req) {
        return ApiResponse.ok(SectionDto.from(sectionService.create(pageId, req)), "Section created");
    }

    @PostMapping("/api/pages/{pageId}/sections/reorder")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> reorder(@PathVariable Long pageId,
                                     @RequestBody SectionRequests.ReorderSections req) {
        sectionService.reorder(pageId, req.sectionIds());
        return ApiResponse.message("Sections reordered");
    }

    @PutMapping("/api/sections/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<SectionDto> update(@PathVariable Long id,
                                          @Valid @RequestBody SectionRequests.UpdateSection req) {
        return ApiResponse.ok(SectionDto.from(sectionService.update(id, req)), "Section updated");
    }

    @DeleteMapping("/api/sections/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sectionService.delete(id);
        return ApiResponse.message("Section deleted");
    }
}
