package com.events.platform.attendee.repository;

import com.events.platform.attendee.entity.ChatMessage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** All messages exchanged between user A and user B, oldest first. */
    @EntityGraph(attributePaths = {"sender", "recipient"})
    @Query("""
           SELECT m FROM ChatMessage m
           WHERE (m.sender.id = :a AND m.recipient.id = :b)
              OR (m.sender.id = :b AND m.recipient.id = :a)
           ORDER BY m.sentAt ASC
           """)
    List<ChatMessage> findThread(@Param("a") Long a, @Param("b") Long b);

    /** Messages sent to me after a given cursor (used by the polling endpoint). */
    @EntityGraph(attributePaths = {"sender", "recipient"})
    @Query("""
           SELECT m FROM ChatMessage m
           WHERE m.recipient.id = :userId AND m.sentAt > :since
           ORDER BY m.sentAt ASC
           """)
    List<ChatMessage> findIncomingAfter(@Param("userId") Long userId, @Param("since") Instant since);

    long countByRecipientIdAndReadAtIsNull(Long userId);

    @Modifying
    @Query("""
           UPDATE ChatMessage m SET m.readAt = CURRENT_TIMESTAMP
           WHERE m.recipient.id = :userId AND m.sender.id = :peerId AND m.readAt IS NULL
           """)
    int markRead(@Param("userId") Long userId, @Param("peerId") Long peerId);

    /**
     * Each thread the user has a chat in — peer id, last-message-time. Used to render the inbox.
     */
    @Query(value = """
            SELECT peer_id, MAX(sent_at) AS last_at, MAX(body) FILTER (WHERE rn = 1) AS last_body,
                   COUNT(*) FILTER (WHERE recipient_id = :userId AND read_at IS NULL) AS unread
            FROM (
                SELECT m.*,
                       CASE WHEN sender_id = :userId THEN recipient_id ELSE sender_id END AS peer_id,
                       ROW_NUMBER() OVER (PARTITION BY
                           LEAST(sender_id, recipient_id), GREATEST(sender_id, recipient_id)
                           ORDER BY sent_at DESC) AS rn
                FROM chat_messages m
                WHERE m.sender_id = :userId OR m.recipient_id = :userId
            ) sub
            GROUP BY peer_id
            ORDER BY last_at DESC
            """, nativeQuery = true)
    List<Object[]> findThreadSummaries(@Param("userId") Long userId);
}
