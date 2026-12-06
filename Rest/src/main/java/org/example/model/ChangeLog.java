package org.example.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "change_log")
public class ChangeLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "change_type", nullable = false, length = 10)
    private String changeType;

    @Column(name = "entity_class", nullable = false, length = 50)
    private String entityClass;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ChangeLog() {}

    public ChangeLog(String changeType, String entityClass, Long entityId, String details) {
        this.changeType = changeType;
        this.entityClass = entityClass;
        this.entityId = entityId;
        this.details = details;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getChangeType() { return changeType; }
    public String getEntityClass() { return entityClass; }
    public Long getEntityId() { return entityId; }
    public String getDetails() { return details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
