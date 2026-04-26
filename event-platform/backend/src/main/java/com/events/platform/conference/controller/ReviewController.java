package com.events.platform.conference.controller;

import com.events.platform.common.response.ApiResponse;
import com.events.platform.conference.dto.ConferenceDtos;
import com.events.platform.conference.service.ReviewService;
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
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final UserService userService;

    @GetMapping("/api/abstracts/{abstractId}/reviews")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<List<ConferenceDtos.ReviewView>> listForAbstract(@PathVariable Long abstractId) {
        return ApiResponse.ok(reviewService.listForAbstract(abstractId).stream()
                .map(ConferenceDtos.ReviewView::from).toList());
    }

    @PostMapping("/api/abstracts/{abstractId}/reviews")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<ConferenceDtos.ReviewView> upsert(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long abstractId,
            @Valid @RequestBody ConferenceDtos.ReviewUpsert req
    ) {
        User reviewer = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(ConferenceDtos.ReviewView.from(reviewService.upsert(abstractId, reviewer, req)),
                "Review saved");
    }

    @GetMapping("/api/reviews/me")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<List<ConferenceDtos.ReviewView>> myReviews(@AuthenticationPrincipal UserDetails principal) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(reviewService.listForReviewer(u.getId()).stream()
                .map(ConferenceDtos.ReviewView::from).toList());
    }

    @DeleteMapping("/api/reviews/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        reviewService.delete(id);
        return ApiResponse.message("Review deleted");
    }
}
