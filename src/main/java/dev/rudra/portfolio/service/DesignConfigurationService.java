package dev.rudra.portfolio.service;

import dev.rudra.portfolio.design.DesignTokens;
import dev.rudra.portfolio.dto.admin.DesignConfigForm;
import dev.rudra.portfolio.entity.DesignConfiguration;
import dev.rudra.portfolio.entity.DesignStatus;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.PublicationAction;
import dev.rudra.portfolio.entity.PublishedIdentityHistory;
import dev.rudra.portfolio.entity.SiteSettings;
import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.exception.NotFoundException;
import dev.rudra.portfolio.repository.DesignConfigurationRepository;
import dev.rudra.portfolio.repository.PublishedIdentityHistoryRepository;
import dev.rudra.portfolio.repository.SiteSettingsRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Versioned, identity-specific design configuration with
 * draft → preview → publish and rollback. Each identity always has exactly one
 * PUBLISHED version; publication operations lock the site settings row so
 * they are serialised with identity publication.
 */
@Service
public class DesignConfigurationService {

    private final DesignConfigurationRepository repository;
    private final SiteSettingsRepository siteSettings;
    private final PublishedIdentityHistoryRepository history;
    private final ApplicationEventPublisher events;

    public DesignConfigurationService(DesignConfigurationRepository repository, SiteSettingsRepository siteSettings,
                                      PublishedIdentityHistoryRepository history, ApplicationEventPublisher events) {
        this.repository = repository;
        this.siteSettings = siteSettings;
        this.history = history;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public DesignConfiguration published(IdentityType identity) {
        return repository.findFirstByIdentityTypeAndStatusOrderByVersionNumberDesc(identity, DesignStatus.PUBLISHED)
                .orElseThrow(() -> new IllegalStateException("No published design for " + identity));
    }

    @Transactional(readOnly = true)
    public Optional<DesignConfiguration> draft(IdentityType identity) {
        return repository.findFirstByIdentityTypeAndStatusOrderByVersionNumberDesc(identity, DesignStatus.DRAFT);
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'design:' + #identity.name()")
    @Transactional(readOnly = true)
    public DesignTokens publishedTokens(IdentityType identity) {
        return published(identity).toTokens();
    }

    @Transactional(readOnly = true)
    public DesignTokens draftOrPublishedTokens(IdentityType identity) {
        return draft(identity).orElseGet(() -> published(identity)).toTokens();
    }

    @Transactional(readOnly = true)
    public List<DesignConfiguration> versions(IdentityType identity) {
        return repository.findByIdentityTypeOrderByVersionNumberDesc(identity);
    }

    /** Creates or updates the identity's single draft. Never affects the published design. */
    @Transactional
    public DesignConfiguration saveDraft(IdentityType identity, DesignConfigForm form, String admin) {
        DesignConfiguration draft = draft(identity).orElseGet(() ->
                new DesignConfiguration(identity, repository.maxVersion(identity) + 1, DesignStatus.DRAFT, admin));
        form.applyTo(draft);
        return repository.save(draft);
    }

    @Transactional
    public void discardDraft(IdentityType identity) {
        draft(identity).ifPresent(repository::delete);
    }

    @Transactional
    public DesignConfiguration publishDraft(IdentityType identity, String admin) {
        SiteSettings settings = lockSettings();
        DesignConfiguration draft = draft(identity)
                .orElseThrow(() -> new BusinessRuleException("There is no draft design to publish."));
        archiveCurrent(identity);
        draft.setStatus(DesignStatus.PUBLISHED);
        repository.save(draft);
        recordHistory(settings, identity, PublicationAction.DESIGN_PUBLISH, admin);
        events.publishEvent(new ContentChangedEvent("design"));
        return draft;
    }

    /** Re-publishes an older version by copying it forward as a new version; history is never rewritten. */
    @Transactional
    public DesignConfiguration rollback(IdentityType identity, long versionId, String admin) {
        SiteSettings settings = lockSettings();
        DesignConfiguration source = repository.findById(versionId)
                .filter(d -> d.getIdentityType() == identity)
                .orElseThrow(() -> new NotFoundException("Design version not found"));
        if (source.getStatus() == DesignStatus.PUBLISHED) {
            throw new BusinessRuleException("That version is already the published design.");
        }
        if (source.getStatus() == DesignStatus.DRAFT) {
            throw new BusinessRuleException("Publish the draft instead of rolling back to it.");
        }
        archiveCurrent(identity);
        repository.flush();
        DesignConfiguration restored = source.copyAs(repository.maxVersion(identity) + 1, DesignStatus.PUBLISHED, admin,
                "Rollback to version " + source.getVersionNumber());
        repository.save(restored);
        recordHistory(settings, identity, PublicationAction.DESIGN_ROLLBACK, admin);
        events.publishEvent(new ContentChangedEvent("design"));
        return restored;
    }

    private SiteSettings lockSettings() {
        return siteSettings.findForUpdate(SiteSettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("site_settings row missing"));
    }

    private void archiveCurrent(IdentityType identity) {
        DesignConfiguration current = published(identity);
        current.setStatus(DesignStatus.ARCHIVED);
        repository.save(current);
    }

    private void recordHistory(SiteSettings settings, IdentityType identity, PublicationAction action, String admin) {
        long version = settings.nextConfigVersion();
        settings.markUpdated(admin);
        history.save(new PublishedIdentityHistory(settings.getActiveIdentity(), identity, action, admin, version));
    }
}
