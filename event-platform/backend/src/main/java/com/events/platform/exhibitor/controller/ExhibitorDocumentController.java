package com.events.platform.exhibitor.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.exhibitor.dto.ExhibitorDtos;
import com.events.platform.exhibitor.service.ExhibitorDocumentService;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ExhibitorDocumentController {

    private final ExhibitorDocumentService docService;
    private final UserService userService;

    @GetMapping("/api/exhibitors/{exhibitorId}/documents")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ExhibitorDtos.DocumentView>> list(@PathVariable Long exhibitorId) {
        return ApiResponse.ok(docService.listFor(exhibitorId).stream()
                .map(ExhibitorDtos.DocumentView::from).toList());
    }

    @PostMapping("/api/exhibitors/{exhibitorId}/documents")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ExhibitorDtos.DocumentView> upload(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long exhibitorId,
            @Valid @RequestBody ExhibitorDtos.DocumentCreate req
    ) {
        var uploader = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(ExhibitorDtos.DocumentView.from(docService.upload(exhibitorId, uploader, req)),
                "Document uploaded");
    }

    @PostMapping("/api/documents/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ExhibitorDtos.DocumentView> review(
            @PathVariable Long id,
            @RequestBody ExhibitorDtos.DocumentReview req
    ) {
        return ApiResponse.ok(ExhibitorDtos.DocumentView.from(docService.review(id, req)),
                "Document reviewed");
    }

    @DeleteMapping("/api/documents/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        docService.delete(id);
        return ApiResponse.message("Document deleted");
    }
}
