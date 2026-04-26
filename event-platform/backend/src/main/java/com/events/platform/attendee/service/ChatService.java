package com.events.platform.attendee.service;

import com.events.platform.attendee.dto.AttendeeDtos;
import com.events.platform.attendee.entity.ChatMessage;
import com.events.platform.attendee.repository.ChatMessageRepository;
import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository repository;
    private final UserRepository userRepository;

    @Transactional
    public ChatMessage send(User sender, AttendeeDtos.SendMessage req) {
        if (sender.getId().equals(req.recipientUserId())) {
            throw new BadRequestException("Cannot send a message to yourself");
        }
        User recipient = userRepository.findById(req.recipientUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User", req.recipientUserId()));
        ChatMessage m = ChatMessage.builder()
                .sender(sender).recipient(recipient)
                .body(req.body())
                .build();
        return repository.save(m);
    }

    @Transactional
    public List<ChatMessage> thread(Long viewerId, Long peerId) {
        List<ChatMessage> messages = repository.findThread(viewerId, peerId);
        // Mark inbound messages as read on view
        repository.markRead(viewerId, peerId);
        return messages;
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> incomingSince(Long userId, Instant since) {
        return repository.findIncomingAfter(userId, since);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return repository.countByRecipientIdAndReadAtIsNull(userId);
    }

    @Transactional(readOnly = true)
    public List<AttendeeDtos.ThreadSummary> inbox(Long userId) {
        List<Object[]> rows = repository.findThreadSummaries(userId);
        if (rows.isEmpty()) return List.of();

        List<Long> peerIds = rows.stream().map(r -> ((Number) r[0]).longValue()).toList();
        var users = userRepository.findAllById(peerIds);

        List<AttendeeDtos.ThreadSummary> out = new ArrayList<>();
        for (Object[] r : rows) {
            Long peerId = ((Number) r[0]).longValue();
            Instant lastAt = ((Timestamp) r[1]).toInstant();
            String lastBody = (String) r[2];
            long unread = ((Number) r[3]).longValue();
            String name = users.stream().filter(u -> u.getId().equals(peerId)).findFirst()
                    .map(User::fullName).orElse("Unknown");
            out.add(AttendeeDtos.ThreadSummary.builder()
                    .peerId(peerId).peerName(name)
                    .lastMessage(lastBody).lastAt(lastAt).unread(unread)
                    .build());
        }
        return out;
    }
}
