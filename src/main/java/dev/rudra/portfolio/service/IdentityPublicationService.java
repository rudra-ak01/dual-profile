package dev.rudra.portfolio.service;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.PortfolioIdentity;
import dev.rudra.portfolio.entity.PublicationAction;
import dev.rudra.portfolio.entity.PublishedIdentityHistory;
import dev.rudra.portfolio.entity.SiteSettings;
import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.exception.NotFoundException;
import dev.rudra.portfolio.repository.IdentityContentRepository;
import dev.rudra.portfolio.repository.PortfolioIdentityRepository;
import dev.rudra.portfolio.repository.PublishedIdentityHistoryRepository;
import dev.rudra.portfolio.repository.SiteSettingsRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Selecting, publishing and restoring the public identity.
 * <ul>
 *     <li>Selecting only records the administrator's choice; it never publishes.</li>
 *     <li>Publishing is an explicit, confirmed, transactional operation that
 *     locks the single site-settings row, so there is always exactly one
 *     active identity and concurrent publications cannot interleave.</li>
 *     <li>Every change is written to the audit history with a new configuration version.</li>
 * </ul>
 */
@Service
public class IdentityPublicationService {

    private final SiteSettingsRepository siteSettings;
    private final PublishedIdentityHistoryRepository history;
    private final PortfolioIdentityRepository identities;
    private final IdentityContentRepository contents;
    private final DesignConfigurationService designs;
    private final ApplicationEventPublisher events;

    public IdentityPublicationService(SiteSettingsRepository siteSettings, PublishedIdentityHistoryRepository history,
                                      PortfolioIdentityRepository identities, IdentityContentRepository contents,
                                      DesignConfigurationService designs, ApplicationEventPublisher events) {
        this.siteSettings = siteSettings;
        this.history = history;
        this.identities = identities;
        this.contents = contents;
        this.designs = designs;
        this.events = events;
    }

    public enum Status { PUBLISHED, SELECTED, AVAILABLE }

    public record IdentityCard(IdentityType type, String displayName, String description, Status status,
                               Instant lastUpdated, int designVersion, boolean hasDraftDesign) {
    }

    @Transactional(readOnly = true)
    public List<IdentityCard> overview() {
        SiteSettings settings = settings();
        return Arrays.stream(IdentityType.values()).map(type -> {
            PortfolioIdentity identity = identities.findByIdentityType(type)
                    .orElseThrow(() -> new IllegalStateException("Identity row missing: " + type));
            Status status = type == settings.getActiveIdentity() ? Status.PUBLISHED
                    : type == settings.getSelectedIdentity() ? Status.SELECTED : Status.AVAILABLE;
            var design = designs.published(type);
            Instant lastUpdated = Stream.of(identity.getUpdatedAt(),
                            contents.findByIdentityType(type).map(c -> c.getUpdatedAt()).orElse(null),
                            design.getCreatedAt())
                    .filter(java.util.Objects::nonNull)
                    .max(Instant::compareTo)
                    .orElse(null);
            return new IdentityCard(type, identity.getDisplayName(), identity.getDescription(), status,
                    lastUpdated, design.getVersionNumber(), designs.draft(type).isPresent());
        }).toList();
    }

    /** Records the administrator's choice without publishing it. */
    @Transactional
    public void select(IdentityType identity, String admin) {
        SiteSettings settings = lockedSettings();
        settings.setSelectedIdentity(identity == settings.getActiveIdentity() ? null : identity);
        settings.markUpdated(admin);
    }

    @Transactional
    public void clearSelection(String admin) {
        SiteSettings settings = lockedSettings();
        settings.setSelectedIdentity(null);
        settings.markUpdated(admin);
    }

    /**
     * Publishes {@code target}. {@code confirmed} must be true: the controller
     * passes the administrator's explicit confirmation through.
     */
    @Transactional
    public PublishedIdentityHistory publish(IdentityType target, boolean confirmed, String admin) {
        if (!confirmed) {
            throw new BusinessRuleException("Publication needs explicit confirmation.");
        }
        return switchTo(target, PublicationAction.PUBLISH, admin);
    }

    /** Restores the identity that was live before the most recent switch. */
    @Transactional
    public PublishedIdentityHistory restorePrevious(String admin) {
        SiteSettings settings = lockedSettings();
        if (settings.getPreviousIdentity() == null) {
            throw new BusinessRuleException("There is no previously published identity to restore.");
        }
        return switchTo(settings.getPreviousIdentity(), PublicationAction.RESTORE, admin);
    }

    /** Re-publishes the identity that a given history entry published. */
    @Transactional
    public PublishedIdentityHistory restoreFromHistory(long historyId, String admin) {
        PublishedIdentityHistory entry = history.findById(historyId)
                .orElseThrow(() -> new NotFoundException("History entry not found"));
        return switchTo(entry.getNewIdentity(), PublicationAction.RESTORE, admin);
    }

    @Transactional(readOnly = true)
    public Page<PublishedIdentityHistory> history(int page, int size) {
        return history.findAllByOrderByPublishedAtDescIdDesc(PageRequest.of(Math.max(page, 0), size));
    }

    private PublishedIdentityHistory switchTo(IdentityType target, PublicationAction action, String admin) {
        SiteSettings settings = lockedSettings();
        IdentityType current = settings.getActiveIdentity();
        if (current == target) {
            throw new BusinessRuleException(target.getLabel() + " is already the published identity.");
        }
        settings.setPreviousIdentity(current);
        settings.setActiveIdentity(target);
        settings.setSelectedIdentity(null);
        long version = settings.nextConfigVersion();
        settings.markUpdated(admin);
        siteSettings.save(settings);
        PublishedIdentityHistory entry = history.save(new PublishedIdentityHistory(current, target, action, admin, version));
        events.publishEvent(new ContentChangedEvent("identity"));
        return entry;
    }

    private SiteSettings lockedSettings() {
        return siteSettings.findForUpdate(SiteSettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("site_settings row missing"));
    }

    private SiteSettings settings() {
        return siteSettings.findById(SiteSettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("site_settings row missing"));
    }
}
