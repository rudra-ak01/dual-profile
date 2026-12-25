package dev.rudra.portfolio.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.rudra.portfolio.dto.view.ProfileView;
import dev.rudra.portfolio.dto.view.SocialProfileView;
import dev.rudra.portfolio.validation.TextBlocks;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds per-page metadata exclusively from the identity being rendered, so
 * the inactive identity's titles or descriptions can never appear in the
 * public page head, Open Graph tags or structured data.
 */
@Service
public class SeoService {

    private static final int DESCRIPTION_LIMIT = 160;

    private final SiteSettingsService siteSettings;
    private final PublicPortfolioService portfolio;
    private final ObjectMapper objectMapper;

    public SeoService(SiteSettingsService siteSettings, PublicPortfolioService portfolio, ObjectMapper objectMapper) {
        this.siteSettings = siteSettings;
        this.portfolio = portfolio;
        this.objectMapper = objectMapper;
    }

    public record PageMeta(String title, String description, String canonicalUrl, String siteName, String ogType,
                           String imageUrl, boolean noindex, String jsonLd) {
    }

    /**
     * @param pageTitle   null for the home page
     * @param description null to fall back to the identity's SEO description or introduction
     * @param path        canonical path, e.g. {@code /about}
     */
    public PageMeta build(RenderContext ctx, HttpServletRequest request, String pageTitle, String description,
                          String path, String imageUrl, boolean structuredPerson) {
        ProfileView profile = portfolio.profile(ctx.identity());
        var copy = portfolio.pageCopy(ctx.identity());
        String siteTitle = copy.seoTitle() != null ? copy.seoTitle() : profile.fullName() + " — " + profile.roleTitle();
        String title = pageTitle == null ? siteTitle : pageTitle + " · " + profile.fullName();

        String fallbackDescription = copy.seoDescription() != null ? copy.seoDescription()
                : portfolio.summary(ctx.identity()).introduction();
        String finalDescription = TextBlocks.truncate(description != null && !description.isBlank()
                ? description.replaceAll("\\s+", " ").strip() : fallbackDescription, DESCRIPTION_LIMIT);

        String base = baseUrl(request);
        String canonical = base + ("/".equals(path) ? "/" : path);
        String absoluteImage = imageUrl == null ? null : base + imageUrl;

        String jsonLd = null;
        if (structuredPerson) {
            jsonLd = personJsonLd(profile, base, finalDescription, absoluteImage, portfolio.socialProfiles());
        }
        String ogType = pageTitle == null ? "profile" : path.startsWith("/work/") ? "article" : "website";
        return new PageMeta(title, finalDescription, canonical, profile.fullName(), ogType,
                absoluteImage, ctx.preview(), jsonLd);
    }

    /** Configured canonical origin, or the request's own origin when none is configured. */
    public String baseUrl(HttpServletRequest request) {
        return siteSettings.configuredBaseUrl()
                .orElseGet(() -> ServletUriComponentsBuilder.fromContextPath(request).build().toUriString()
                        .replaceAll("/+$", ""));
    }

    private String personJsonLd(ProfileView profile, String base, String description, String image,
                                List<SocialProfileView> socials) {
        Map<String, Object> person = new LinkedHashMap<>();
        person.put("@context", "https://schema.org");
        person.put("@type", "Person");
        person.put("name", profile.fullName());
        person.put("jobTitle", profile.roleTitle());
        person.put("url", base + "/");
        person.put("description", description);
        if (image != null) {
            person.put("image", image);
        }
        if (!socials.isEmpty()) {
            person.put("sameAs", socials.stream().map(SocialProfileView::url).toList());
        }
        try {
            // Escape characters that could close the <script> element.
            return objectMapper.writeValueAsString(person)
                    .replace("<", "\\u003c").replace(">", "\\u003e").replace("&", "\\u0026");
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}
