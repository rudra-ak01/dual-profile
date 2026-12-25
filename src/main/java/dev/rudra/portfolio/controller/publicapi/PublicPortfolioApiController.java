package dev.rudra.portfolio.controller.publicapi;

import dev.rudra.portfolio.dto.view.AboutView;
import dev.rudra.portfolio.dto.view.ContactView;
import dev.rudra.portfolio.dto.view.EducationView;
import dev.rudra.portfolio.dto.view.ExperienceView;
import dev.rudra.portfolio.dto.view.PortfolioSummaryView;
import dev.rudra.portfolio.dto.view.ProjectSummaryView;
import dev.rudra.portfolio.dto.view.SkillCategoryView;
import dev.rudra.portfolio.dto.view.SocialProfileView;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.service.IdentityResolver;
import dev.rudra.portfolio.service.PublicPortfolioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only public portfolio data for the hero terminal. Exposes only the
 * view records produced by {@code PortfolioViewMapper}; no entity, admin,
 * message or configuration data is reachable from here. GET only: Spring
 * Security denies every other method under /api.
 */
@RestController
@RequestMapping("/api/public/portfolio")
public class PublicPortfolioApiController {

    private static final CacheControl CACHE = CacheControl.noCache().cachePrivate();

    private final IdentityResolver resolver;
    private final PublicPortfolioService portfolio;

    public PublicPortfolioApiController(IdentityResolver resolver, PublicPortfolioService portfolio) {
        this.resolver = resolver;
        this.portfolio = portfolio;
    }

    @GetMapping
    public ResponseEntity<PortfolioSummaryView> summary(HttpServletRequest request) {
        return ok(portfolio.summary(identity(request)));
    }

    @GetMapping("/about")
    public ResponseEntity<AboutView> about(HttpServletRequest request) {
        return ok(portfolio.about(identity(request)));
    }

    @GetMapping("/skills")
    public ResponseEntity<List<SkillCategoryView>> skills(HttpServletRequest request) {
        return ok(portfolio.skills(identity(request)));
    }

    @GetMapping("/projects")
    public ResponseEntity<List<ProjectSummaryView>> projects(HttpServletRequest request) {
        return ok(portfolio.projects(identity(request)));
    }

    @GetMapping("/experience")
    public ResponseEntity<List<ExperienceView>> experience(HttpServletRequest request) {
        return ok(portfolio.experience(identity(request)));
    }

    @GetMapping("/education")
    public ResponseEntity<List<EducationView>> education(HttpServletRequest request) {
        return ok(portfolio.education(identity(request)));
    }

    @GetMapping("/contact")
    public ResponseEntity<ContactView> contact(HttpServletRequest request) {
        return ok(portfolio.contact(identity(request)));
    }

    @GetMapping("/profiles")
    public ResponseEntity<List<SocialProfileView>> profiles() {
        return ok(portfolio.socialProfiles());
    }

    private IdentityType identity(HttpServletRequest request) {
        return resolver.resolve(request).identity();
    }

    private static <T> ResponseEntity<T> ok(T body) {
        return ResponseEntity.ok().cacheControl(CACHE).body(body);
    }
}
