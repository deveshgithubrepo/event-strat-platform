package com.events.platform.ops.controller;

import com.events.platform.common.pagination.PageRequestFactory;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.common.response.PagedResponse;
import com.events.platform.ops.dto.OpsDtos;
import com.events.platform.ops.entity.StaffTask;
import com.events.platform.ops.service.StaffTaskService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class StaffTaskController {

    private final StaffTaskService taskService;
    private final UserService userService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PagedResponse<OpsDtos.TaskView>> list(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) StaffTask.Status status,
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort
    ) {
        Long orgId = organizationId;
        if (orgId == null) {
            User u = userService.getByEmail(principal.getUsername());
            orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        }
        var pageable = PageRequestFactory.of(page, size, sort == null ? "createdAt,desc" : sort);
        return ApiResponse.ok(PagedResponse.of(taskService.list(orgId, status, pageable), OpsDtos.TaskView::from));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<OpsDtos.TaskView>> mine(@AuthenticationPrincipal UserDetails principal) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(taskService.myTasks(u.getId()).stream().map(OpsDtos.TaskView::from).toList());
    }

    @GetMapping("/summary")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<OpsDtos.TaskBoardSummary> summary(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) Long organizationId
    ) {
        Long orgId = organizationId;
        if (orgId == null) {
            User u = userService.getByEmail(principal.getUsername());
            orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        }
        return ApiResponse.ok(taskService.summary(orgId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<OpsDtos.TaskView> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody OpsDtos.TaskCreate req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Long orgId = u.getOrganization() == null ? 1L : u.getOrganization().getId();
        return ApiResponse.ok(OpsDtos.TaskView.from(taskService.create(orgId, u, req)), "Task created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<OpsDtos.TaskView> update(@PathVariable Long id,
                                                 @Valid @RequestBody OpsDtos.TaskUpdate req) {
        return ApiResponse.ok(OpsDtos.TaskView.from(taskService.update(id, req)), "Task updated");
    }

    @PostMapping("/{id}/auto-assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<OpsDtos.TaskView> autoAssign(@PathVariable Long id) {
        return ApiResponse.ok(OpsDtos.TaskView.from(taskService.autoAssign(id)),
                "Task auto-assigned");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        taskService.delete(id);
        return ApiResponse.message("Task deleted");
    }
}
