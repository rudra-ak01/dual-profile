package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.validation.HttpUrl;

public class SiteSettingsForm {

    /** Canonical public origin, e.g. https://example.dev (no trailing path). */
    @HttpUrl
    private String baseUrl;

    private boolean contactFormEnabled;

    private boolean resumeEnabled;

    public String getBaseUrl() { return baseUrl; }

    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public boolean isResumeEnabled() { return resumeEnabled; }

    public void setResumeEnabled(boolean resumeEnabled) { this.resumeEnabled = resumeEnabled; }

    public boolean isContactFormEnabled() { return contactFormEnabled; }

    public void setContactFormEnabled(boolean contactFormEnabled) { this.contactFormEnabled = contactFormEnabled; }
}
