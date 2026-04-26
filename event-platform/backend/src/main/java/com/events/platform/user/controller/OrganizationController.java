package com.events.platform.user.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.user.dto.OrganizationDto;
import com.events.platform.user.service.OrganizationService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService organizationService;

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<OrganizationDto> getOne(@PathVariable Long id) {
        return ApiResponse.ok(OrganizationDto.from(organizationService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrganizationDto> create(@RequestBody CreateOrganizationRequest req) {
        var org = organizationService.create(req.name(), req.slug(), req.description());
        return ApiResponse.ok(OrganizationDto.from(org), "Organization created");
    }

    public record CreateOrganizationRequest(
            @NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 120) String slug,
            String description
    ) {}
}
