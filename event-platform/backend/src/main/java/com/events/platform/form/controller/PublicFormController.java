package com.events.platform.form.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.form.dto.FormRequests;
import com.events.platform.form.dto.PublicFormDto;
import com.events.platform.form.dto.SubmissionDto;
import com.events.platform.form.entity.Form;
import com.events.platform.form.entity.FormSubmission;
import com.events.platform.form.repository.FormFieldRepository;
import com.events.platform.form.service.FormService;
import com.events.platform.form.service.SubmissionService;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/forms")
@RequiredArgsConstructor
public class PublicFormController {

    private final FormService formService;
    private final SubmissionService submissionService;
    private final FormFieldRepository fieldRepository;
    private final UserService userService;

    @GetMapping("/{slug}")
    public ApiResponse<PublicFormDto> getForm(@PathVariable String slug) {
        Form form = formService.getPublishedBySlug(slug);
        var fields = fieldRepository.findByFormIdOrderByStepAscOrdAsc(form.getId());
        return ApiResponse.ok(PublicFormDto.from(form, fields));
    }

    @PostMapping("/{slug}/submit")
    public ApiResponse<SubmissionDto> submit(
            @PathVariable String slug,
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody FormRequests.SubmitForm req,
            HttpServletRequest request
    ) {
        User submitter = principal == null ? null : userService.getByEmail(principal.getUsername());
        FormSubmission submission = submissionService.submit(slug, req.data(), submitter, request);
        return ApiResponse.ok(SubmissionDto.from(submission), "Submission received");
    }
}
