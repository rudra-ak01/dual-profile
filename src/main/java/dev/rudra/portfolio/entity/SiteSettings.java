package dev.rudra.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

/**
 * Single-row (id = 1) publication state. Because exactly one row exists and
 * {@code active_identity} is NOT NULL, the site always has exactly one
 * published identity.
 */
@Entity
@Table(name = "site_settings")
public class SiteSettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Enumerated(EnumType.STRING)
    @Column(name = "active_identity", nullable = false, length = 32)
    private IdentityType activeIdentity;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_identity", length = 32)
    private IdentityType previousIdentity;

    /** Identity chosen by the administrator but not yet published. */
    @Enumerated(EnumType.STRING)
    @Column(name = "selected_identity", length = 32)
    private IdentityType selectedIdentity;

    @Column(name = "config_version", nullable = false)
    private long configVersion;

    @Column(name = "base_url", length = 200)
    private String baseUrl;

    @Column(name = "contact_form_enabled", nullable = false)
    private boolean contactFormEnabled = true;

    @Column(name = "resume_enabled", nullable = false)
    private boolean resumeEnabled = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by", nullable = false, length = 60)
    private String updatedBy;

    @Version
    private long version;

    public void markUpdated(String by) {
        this.updatedBy = by;
        this.updatedAt = Instant.now();
    }

    public long nextConfigVersion() {
        return ++configVersion;
    }

    public Long getId() { return id; }

    public IdentityType getActiveIdentity() { return activeIdentity; }

    public void setActiveIdentity(IdentityType activeIdentity) { this.activeIdentity = activeIdentity; }

    public IdentityType getPreviousIdentity() { return previousIdentity; }

    public void setPreviousIdentity(IdentityType previousIdentity) { this.previousIdentity = previousIdentity; }

    public IdentityType getSelectedIdentity() { return selectedIdentity; }

    public void setSelectedIdentity(IdentityType selectedIdentity) { this.selectedIdentity = selectedIdentity; }

    public long getConfigVersion() { return configVersion; }

    public String getBaseUrl() { return baseUrl; }

    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public boolean isResumeEnabled() { return resumeEnabled; }

    public void setResumeEnabled(boolean resumeEnabled) { this.resumeEnabled = resumeEnabled; }

    public boolean isContactFormEnabled() { return contactFormEnabled; }

    public void setContactFormEnabled(boolean contactFormEnabled) { this.contactFormEnabled = contactFormEnabled; }

    public Instant getUpdatedAt() { return updatedAt; }

    public String getUpdatedBy() { return updatedBy; }
}
