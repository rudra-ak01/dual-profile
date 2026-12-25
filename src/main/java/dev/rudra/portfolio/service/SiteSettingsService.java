package dev.rudra.portfolio.service;

import dev.rudra.portfolio.config.PortfolioProperties;
import dev.rudra.portfolio.dto.admin.SiteSettingsForm;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.SiteSettings;
import dev.rudra.portfolio.repository.SiteSettingsRepository;
import dev.rudra.portfolio.validation.TextBlocks;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class SiteSettingsService {

    private final SiteSettingsRepository repository;
    private final PortfolioProperties properties;
    private final ApplicationEventPublisher events;

    public SiteSettingsService(SiteSettingsRepository repository, PortfolioProperties properties,
                               ApplicationEventPublisher events) {
        this.repository = repository;
        this.properties = properties;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public SiteSettings get() {
        return repository.findById(SiteSettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("site_settings row missing; check migrations"));
    }

    /** The one identity the public sees. Read on every request: a primary-key lookup on one row. */
    @Transactional(readOnly = true)
    public IdentityType activeIdentity() {
        return get().getActiveIdentity();
    }

    /** Configured canonical origin without trailing slash, if any. Admin setting wins over the property. */
    @Transactional(readOnly = true)
    public Optional<String> configuredBaseUrl() {
        String fromAdmin = get().getBaseUrl();
        String value = fromAdmin != null && !fromAdmin.isBlank() ? fromAdmin : properties.site().baseUrl();
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value.replaceAll("/+$", ""));
    }

    @Transactional
    public void update(SiteSettingsForm form, String admin) {
        SiteSettings settings = get();
        settings.setBaseUrl(TextBlocks.clean(form.getBaseUrl()));
        settings.setContactFormEnabled(form.isContactFormEnabled());
        settings.setResumeEnabled(form.isResumeEnabled());
        settings.markUpdated(admin);
        repository.save(settings);
        events.publishEvent(new ContentChangedEvent("settings"));
    }
}
