package dev.rudra.portfolio.service;

import dev.rudra.portfolio.entity.IdentityType;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

/** Decides, per request, which identity and design to render. */
@Service
public class IdentityResolver {

    private final SiteSettingsService siteSettings;
    private final PreviewService previews;
    private final DesignConfigurationService designs;

    public IdentityResolver(SiteSettingsService siteSettings, PreviewService previews,
                            DesignConfigurationService designs) {
        this.siteSettings = siteSettings;
        this.previews = previews;
        this.designs = designs;
    }

    public RenderContext resolve(HttpServletRequest request) {
        return previews.current(request)
                .map(p -> new RenderContext(p.identity(),
                        p.draftDesign() ? designs.draftOrPublishedTokens(p.identity()) : designs.publishedTokens(p.identity()),
                        true, p.draftDesign()))
                .orElseGet(() -> {
                    IdentityType active = siteSettings.activeIdentity();
                    return new RenderContext(active, designs.publishedTokens(active), false, false);
                });
    }
}
