package com.events.platform.form.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "form_fields", uniqueConstraints = @UniqueConstraint(columnNames = {"form_id", "field_key"}))
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FormField {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "form_id", nullable = false)
    private Form form;

    @Column(nullable = false)
    @Builder.Default
    private int step = 1;

    @Column(nullable = false)
    @Builder.Default
    private int ord = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private FieldType type;

    @Column(name = "field_key", nullable = false, length = 80)
    private String fieldKey;

    @Column(nullable = false, length = 255)
    private String label;

    @Column(length = 255)
    private String placeholder;

    @Column(name = "help_text", length = 500)
    private String helpText;

    @Column(nullable = false)
    @Builder.Default
    private boolean required = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "options", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<Map<String, Object>> options = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "validation", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private Map<String, Object> validation = new HashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "conditional", columnDefinition = "jsonb")
    private Map<String, Object> conditional;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
