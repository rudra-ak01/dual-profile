package dev.rudra.portfolio.controller.portfolio;

import dev.rudra.portfolio.dto.view.ProjectSummaryView;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.service.PublicPortfolioService;
import dev.rudra.portfolio.service.SeoService;
import dev.rudra.portfolio.service.SiteSettingsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.util.HtmlUtils;

import java.time.Duration;
import java.util.List;

/** robots.txt and sitemap.xml for the published identity only (never the preview). */
@Controller
public class SeoController {

    private static final List<String> PAGES = List.of("/", "/about", "/experience", "/work", "/technical-profile",
            "/education", "/contact");

    private final SiteSettingsService siteSettings;
    private final PublicPortfolioService portfolio;
    private final SeoService seo;

    public SeoController(SiteSettingsService siteSettings, PublicPortfolioService portfolio, SeoService seo) {
        this.siteSettings = siteSettings;
        this.portfolio = portfolio;
        this.seo = seo;
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> robots(HttpServletRequest request) {
        String body = """
                User-agent: *
                Allow: /
                Disallow: /admin
                Disallow: /api/

                Sitemap: %s/sitemap.xml
                """.formatted(seo.baseUrl(request));
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic()).body(body);
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> sitemap(HttpServletRequest request) {
        IdentityType active = siteSettings.activeIdentity();
        String base = seo.baseUrl(request);
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        PAGES.forEach(path -> appendUrl(xml, base + path));
        for (ProjectSummaryView project : portfolio.projects(active)) {
            appendUrl(xml, base + project.path());
        }
        xml.append("</urlset>\n");
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic()).body(xml.toString());
    }

    private static void appendUrl(StringBuilder xml, String loc) {
        xml.append("  <url><loc>").append(HtmlUtils.htmlEscape(loc)).append("</loc></url>\n");
    }
}
