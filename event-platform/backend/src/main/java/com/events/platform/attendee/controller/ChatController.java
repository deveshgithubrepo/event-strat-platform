package com.events.platform.attendee.controller;

import com.events.platform.attendee.dto.AttendeeDtos;
import com.events.platform.attendee.service.ChatService;
import com.events.platform.common.response.ApiResponse;
import com.events.platform.user.entity.User;
import com.events.platform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/attendee/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final UserService userService;

    @GetMapping("/inbox")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AttendeeDtos.ThreadSummary>> inbox(@AuthenticationPrincipal UserDetails principal) {
        User u = userService.getByEmail(principal.getUsername());
        return ApiResponse.ok(chatService.inbox(u.getId()));
    }

    @GetMapping("/threads/{peerId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AttendeeDtos.ChatMessageView>> thread(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long peerId
    ) {
        User u = userService.getByEmail(principal.getUsername());
        var msgs = chatService.thread(u.getId(), peerId);
        return ApiResponse.ok(msgs.stream()
                .map(m -> AttendeeDtos.ChatMessageView.from(m, u.getId())).toList());
    }

    @PostMapping("/send")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AttendeeDtos.ChatMessageView> send(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody AttendeeDtos.SendMessage req
    ) {
        User u = userService.getByEmail(principal.getUsername());
        var saved = chatService.send(u, req);
        return ApiResponse.ok(AttendeeDtos.ChatMessageView.from(saved, u.getId()), "Sent");
    }

    /** Polling endpoint — returns all messages received after the supplied cursor. */
    @GetMapping("/poll")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PollResult> poll(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(name = "since", required = false) String sinceIso
    ) {
        User u = userService.getByEmail(principal.getUsername());
        Instant since = sinceIso == null || sinceIso.isBlank()
                ? Instant.now().minusSeconds(30)
                : Instant.parse(sinceIso);
        var incoming = chatService.incomingSince(u.getId(), since).stream()
                .map(m -> AttendeeDtos.ChatMessageView.from(m, u.getId())).toList();
        long unread = chatService.unreadCount(u.getId());
        return ApiResponse.ok(new PollResult(incoming, unread, Instant.now().toString()));
    }

    public record PollResult(List<AttendeeDtos.ChatMessageView> messages, long unread, String now) {}
}
