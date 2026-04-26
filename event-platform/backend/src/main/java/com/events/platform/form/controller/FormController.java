package com.events.platform.form.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.form.dto.FormAnalyticsDto;
import com.events.platform.form.dto.FormDto;
import com.events.platform.form.dto.FormRequests;
import com.events.platform.form.dto.SubmissionDto;
import com.events.platform.form.service.FormService;
import com.events.platform.form.service.SubmissionService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/forms")
@RequiredArgsConstructor
public class FormController {

    private final FormService formService;
    private final SubmissionService submissionService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PagedResponse<FormDto>> list(
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort);
        return ApiResponse.ok(PagedResponse.of(formService.list(organizationId, pageable), FormDto::from));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<FormDto> getOne(@PathVariable Long id) {
        return ApiResponse.ok(FormDto.from(formService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<FormDto> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody FormRequests.CreateForm req
    ) {
        User user = userService.getByEmail(principal.getUsername());
        Long orgId = user.getOrganization() == null ? 1L : user.getOrganization().getId();
        return ApiResponse.ok(FormDto.from(formService.create(orgId, req)), "Form created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<FormDto> update(@PathVariable Long id,
                                       @Valid @RequestBody FormRequests.UpdateForm req) {
        return ApiResponse.ok(FormDto.from(formService.update(id, req)), "Form updated");
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<FormDto> publish(@PathVariable Long id) {
        return ApiResponse.ok(FormDto.from(formService.publish(id)), "Form published");
    }

    @PostMapping("/{id}/unpublish")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<FormDto> unpublish(@PathVariable Long id) {
        return ApiResponse.ok(FormDto.from(formService.unpublish(id)), "Form unpublished");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        formService.delete(id);
        return ApiResponse.message("Form deleted");
    }

    @GetMapping("/{id}/analytics")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<FormAnalyticsDto> analytics(@PathVariable Long id) {
        return ApiResponse.ok(submissionService.analytics(id));
    }

    @GetMapping("/{id}/submissions")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<PagedResponse<SubmissionDto>> submissions(
            @PathVariable Long id,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        var pageable = PageRequestFactory.of(page, size, sort == null ? "submittedAt,desc" : sort);
        return ApiResponse.ok(PagedResponse.of(
                submissionService.listForForm(id, pageable), SubmissionDto::from));
    }
}
