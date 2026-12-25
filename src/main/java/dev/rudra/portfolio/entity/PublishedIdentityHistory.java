package dev.rudra.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Immutable audit record of a publication event. */
@Entity
@Table(name = "published_identity_history")
public class PublishedIdentityHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_identity", length = 32, updatable = false)
    private IdentityType previousIdentity;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_identity", nullable = false, length = 32, updatable = false)
    private IdentityType newIdentity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private PublicationAction action;

    @Column(name = "published_by", nullable = false, length = 60, updatable = false)
    private String publishedBy;

    @Column(name = "published_at", nullable = false, updatable = false)
    private Instant publishedAt;

    @Column(name = "config_version", nullable = false, updatable = false)
    private long configVersion;

    protected PublishedIdentityHistory() {
    }

    public PublishedIdentityHistory(IdentityType previousIdentity, IdentityType newIdentity, PublicationAction action,
                                    String publishedBy, long configVersion) {
        this.previousIdentity = previousIdentity;
        this.newIdentity = newIdentity;
        this.action = action;
        this.publishedBy = publishedBy;
        this.configVersion = configVersion;
        this.publishedAt = Instant.now();
    }

    public Long getId() { return id; }

    public IdentityType getPreviousIdentity() { return previousIdentity; }

    public IdentityType getNewIdentity() { return newIdentity; }

    public PublicationAction getAction() { return action; }

    public String getPublishedBy() { return publishedBy; }

    public Instant getPublishedAt() { return publishedAt; }

    public long getConfigVersion() { return configVersion; }
}
