package dev.rudra.portfolio.service;

import dev.rudra.portfolio.dto.view.AboutView;
import dev.rudra.portfolio.dto.view.ContactView;
import dev.rudra.portfolio.dto.view.EducationView;
import dev.rudra.portfolio.dto.view.ExperienceView;
import dev.rudra.portfolio.dto.view.PageCopyView;
import dev.rudra.portfolio.dto.view.PortfolioSummaryView;
import dev.rudra.portfolio.dto.view.ProfileView;
import dev.rudra.portfolio.dto.view.ProjectDetailView;
import dev.rudra.portfolio.dto.view.ProjectSummaryView;
import dev.rudra.portfolio.dto.view.SkillCategoryView;
import dev.rudra.portfolio.dto.view.SocialProfileView;
import dev.rudra.portfolio.dto.view.TerminalView;
import dev.rudra.portfolio.entity.IdentityContent;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.PortfolioProfile;
import dev.rudra.portfolio.mapper.PortfolioViewMapper;
import dev.rudra.portfolio.repository.EducationRepository;
import dev.rudra.portfolio.repository.ExperienceRepository;
import dev.rudra.portfolio.repository.ProjectRepository;
import dev.rudra.portfolio.repository.SkillCategoryRepository;
import dev.rudra.portfolio.repository.SocialProfileRepository;
import dev.rudra.portfolio.validation.TextBlocks;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Read-only, identity-scoped public portfolio data used by both the page
 * controllers and the public JSON API. Only published records belonging to
 * (or shared with) the requested identity are returned. Results are cached per
 * identity and cleared after any administrative change commits.
 */
@Service
@Transactional(readOnly = true)
public class PublicPortfolioService {

    private static final Pattern SLUG = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    private final ProfileService profiles;
    private final IdentityContentService contents;
    private final ProjectRepository projects;
    private final ExperienceRepository experiences;
    private final EducationRepository education;
    private final SkillCategoryRepository skills;
    private final SocialProfileRepository socials;
    private final SiteSettingsService siteSettings;

    public PublicPortfolioService(ProfileService profiles, IdentityContentService contents, ProjectRepository projects,
                                  ExperienceRepository experiences, EducationRepository education,
                                  SkillCategoryRepository skills, SocialProfileRepository socials,
                                  SiteSettingsService siteSettings) {
        this.profiles = profiles;
        this.contents = contents;
        this.projects = projects;
        this.experiences = experiences;
        this.education = education;
        this.skills = skills;
        this.socials = socials;
        this.siteSettings = siteSettings;
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'profile:' + #identity.name()")
    public ProfileView profile(IdentityType identity) {
        return PortfolioViewMapper.profile(profiles.get(), identity);
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'summary:' + #identity.name()")
    public PortfolioSummaryView summary(IdentityType identity) {
        PortfolioProfile profile = profiles.get();
        IdentityContent content = contents.content(identity);
        return new PortfolioSummaryView(profile.getFullName(), identity.getLabel(), content.getHeroIntroduction(),
                terminal(identity));
    }

    public TerminalView terminal(IdentityType identity) {
        return PortfolioViewMapper.terminal(contents.terminal(identity));
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'about:' + #identity.name()")
    public AboutView about(IdentityType identity) {
        return PortfolioViewMapper.about(contents.content(identity), profiles.get());
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'copy:' + #identity.name()")
    public PageCopyView pageCopy(IdentityType identity) {
        return PortfolioViewMapper.pageCopy(contents.content(identity));
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'projects:' + #identity.name()")
    public List<ProjectSummaryView> projects(IdentityType identity) {
        return projects.findByIdentityTypeAndPublishedTrueOrderByFeaturedDescDisplayOrderAscIdAsc(identity).stream()
                .map(PortfolioViewMapper::projectSummary)
                .toList();
    }

    /** Only well-formed slugs are looked up, and only hits are cached, so random URLs cannot grow the cache. */
    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'project:' + #identity.name() + ':' + #slug",
            condition = "#slug != null && #slug.length() <= 80", unless = "#result == null")
    public Optional<ProjectDetailView> project(IdentityType identity, String slug) {
        if (slug == null || slug.length() > 80 || !SLUG.matcher(slug).matches()) {
            return Optional.empty();
        }
        return projects.findByIdentityTypeAndSlugAndPublishedTrue(identity, slug)
                .map(PortfolioViewMapper::projectDetail);
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'experience:' + #identity.name()")
    public List<ExperienceView> experience(IdentityType identity) {
        return experiences.findByPublishedTrueOrderByDisplayOrderAscStartDateDesc().stream()
                .filter(e -> e.isVisibleIn(identity))
                .map(e -> PortfolioViewMapper.experience(e, identity))
                .toList();
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'education:' + #identity.name()")
    public List<EducationView> education(IdentityType identity) {
        return education.findByPublishedTrueOrderByDisplayOrderAscEndYearDesc().stream()
                .filter(e -> e.isVisibleIn(identity))
                .map(PortfolioViewMapper::education)
                .toList();
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'skills:' + #identity.name()")
    public List<SkillCategoryView> skills(IdentityType identity) {
        return skills.findByIdentityTypeOrderByDisplayOrderAscNameAsc(identity).stream()
                .filter(c -> !c.getSkills().isEmpty())
                .map(PortfolioViewMapper::skillCategory)
                .toList();
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'profiles'")
    public List<SocialProfileView> socialProfiles() {
        return socials.findByVisibleTrueOrderByDisplayOrderAscIdAsc().stream()
                .map(PortfolioViewMapper::social)
                .toList();
    }

    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'contact:' + #identity.name()")
    public ContactView contact(IdentityType identity) {
        PortfolioProfile profile = profiles.get();
        IdentityContent content = contents.content(identity);
        return new ContactView(profile.getPublicEmail(), profile.getLocation(),
                TextBlocks.paragraphs(profile.getContactNote()), TextBlocks.paragraphs(content.getContactIntro()),
                siteSettings.get().isContactFormEnabled(), socialProfiles());
    }
}
