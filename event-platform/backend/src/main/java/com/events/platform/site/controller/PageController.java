package com.events.platform.site.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.site.dto.PageDto;
import com.events.platform.site.dto.PageRequests;
import com.events.platform.site.service.PageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PageController {

    private final PageService pageService;

    @GetMapping("/api/sites/{siteId}/pages")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<PageDto>> list(@PathVariable Long siteId) {
        return ApiResponse.ok(pageService.listForSite(siteId).stream().map(PageDto::from).toList());
    }

    @PostMapping("/api/sites/{siteId}/pages")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PageDto> create(@PathVariable Long siteId,
                                       @Valid @RequestBody PageRequests.CreatePage req) {
        return ApiResponse.ok(PageDto.from(pageService.create(siteId, req)), "Page created");
    }

    @PostMapping("/api/sites/{siteId}/pages/reorder")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> reorder(@PathVariable Long siteId,
                                     @RequestBody PageRequests.ReorderPages req) {
        pageService.reorder(siteId, req.pageIds());
        return ApiResponse.message("Pages reordered");
    }

    @GetMapping("/api/pages/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageDto> getOne(@PathVariable Long id) {
        return ApiResponse.ok(PageDto.from(pageService.getById(id)));
    }

    @PutMapping("/api/pages/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PageDto> update(@PathVariable Long id,
                                       @Valid @RequestBody PageRequests.UpdatePage req) {
        return ApiResponse.ok(PageDto.from(pageService.update(id, req)), "Page updated");
    }

    @PostMapping("/api/pages/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PageDto> publish(@PathVariable Long id) {
        return ApiResponse.ok(PageDto.from(pageService.publish(id)), "Page published");
    }

    @DeleteMapping("/api/pages/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        pageService.delete(id);
        return ApiResponse.message("Page deleted");
    }
}
