package dev.rudra.portfolio.mapper;

import dev.rudra.portfolio.dto.view.AboutView;
import dev.rudra.portfolio.dto.view.EducationView;
import dev.rudra.portfolio.dto.view.ExperienceView;
import dev.rudra.portfolio.dto.view.ImageView;
import dev.rudra.portfolio.dto.view.PageCopyView;
import dev.rudra.portfolio.dto.view.ProfileView;
import dev.rudra.portfolio.dto.view.ProjectDetailView;
import dev.rudra.portfolio.dto.view.ProjectSummaryView;
import dev.rudra.portfolio.dto.view.SkillCategoryView;
import dev.rudra.portfolio.dto.view.SkillView;
import dev.rudra.portfolio.dto.view.SocialProfileView;
import dev.rudra.portfolio.dto.view.TerminalView;
import dev.rudra.portfolio.entity.Education;
import dev.rudra.portfolio.entity.Experience;
import dev.rudra.portfolio.entity.IdentityContent;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.MediaAsset;
import dev.rudra.portfolio.entity.PortfolioProfile;
import dev.rudra.portfolio.entity.Project;
import dev.rudra.portfolio.entity.ProjectImage;
import dev.rudra.portfolio.entity.SkillCategory;
import dev.rudra.portfolio.entity.SocialProfile;
import dev.rudra.portfolio.entity.TerminalConfiguration;
import dev.rudra.portfolio.validation.TextBlocks;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Converts entities into the public view records. This is the only place
 * that decides which fields become public, so internal fields (ids, audit
 * columns, unpublished flags, uploader names, hashes) can never leak.
 */
public final class PortfolioViewMapper {

    private static final DateTimeFormatter MONTH_YEAR = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private PortfolioViewMapper() {
    }

    public static ProfileView profile(PortfolioProfile p, IdentityType identity) {
        String full = p.getFullName().strip();
        int split = full.lastIndexOf(' ');
        String leading = split > 0 ? full.substring(0, split) : "";
        String last = split > 0 ? full.substring(split + 1) : full;
        return new ProfileView(full, p.getShortName(), initials(full), identity.getLabel(), leading, last);
    }

    public static String initials(String fullName) {
        return Arrays.stream(fullName.strip().split("\\s+"))
                .filter(s -> !s.isEmpty())
                .map(s -> s.substring(0, 1).toUpperCase(Locale.ROOT))
                .collect(Collectors.joining());
    }

    public static AboutView about(IdentityContent c, PortfolioProfile p) {
        ImageView portrait = p.getProfileImage() == null ? null
                : image(p.getProfileImage(), p.getProfileImage().getAltText() != null
                ? p.getProfileImage().getAltText() : "Portrait of " + p.getFullName(), null);
        return new AboutView(c.getHeroIntroduction(), TextBlocks.paragraphs(c.getBiography()),
                TextBlocks.lines(c.getInterests()), TextBlocks.paragraphs(c.getLearningJourney()), portrait);
    }

    public static PageCopyView pageCopy(IdentityContent c) {
        return new PageCopyView(TextBlocks.paragraphs(c.getExperienceIntro()), TextBlocks.paragraphs(c.getWorkIntro()),
                TextBlocks.paragraphs(c.getTechnicalProfileIntro()), TextBlocks.paragraphs(c.getEducationIntro()),
                TextBlocks.paragraphs(c.getContactIntro()), c.getSeoTitle(), c.getSeoDescription());
    }

    public static TerminalView terminal(TerminalConfiguration t) {
        return new TerminalView(t.getPromptUser(), t.getPromptHost(), t.getWelcomeMessage(), t.isWelcomeAnimation());
    }

    public static ProjectSummaryView projectSummary(Project p) {
        ImageView cover = p.getImages().isEmpty() ? null : image(p.getImages().getFirst());
        return new ProjectSummaryView(p.getSlug(), p.getTitle(), p.getSummary(), p.getTechnologyList(),
                p.getRepositoryUrl(), p.getLiveUrl(), p.isFeatured(), "/work/" + p.getSlug(), cover);
    }

    public static ProjectDetailView projectDetail(Project p) {
        return new ProjectDetailView(p.getSlug(), p.getTitle(), p.getSummary(),
                TextBlocks.paragraphs(p.getProblemStatement()), TextBlocks.paragraphs(p.getMotivation()),
                TextBlocks.paragraphs(p.getArchitecture()), TextBlocks.paragraphs(p.getImplementationDetails()),
                TextBlocks.paragraphs(p.getChallenges()), TextBlocks.paragraphs(p.getEngineeringDecisions()),
                TextBlocks.paragraphs(p.getOutcomes()), p.getTechnologyList(), p.getRepositoryUrl(), p.getLiveUrl(),
                p.getImages().stream().map(PortfolioViewMapper::image).toList(), p.getUpdatedAt());
    }

    public static ExperienceView experience(Experience e, IdentityType identity) {
        String start = e.getStartDate().format(MONTH_YEAR);
        String end = e.isCurrent() || e.getEndDate() == null ? "Present" : e.getEndDate().format(MONTH_YEAR);
        return new ExperienceView(e.getOrganization(), e.getPositionTitle(), e.getEmploymentType(), e.getLocation(),
                start + " – " + end, e.getStartDate().toString(),
                e.getEndDate() == null ? null : e.getEndDate().toString(), e.isCurrent(),
                TextBlocks.paragraphs(e.getSummary()), e.highlightFor(identity),
                TextBlocks.lines(e.getResponsibilities()), TextBlocks.lines(e.getAccomplishments()));
    }

    public static EducationView education(Education e) {
        String period;
        if (e.getStartYear() != null && e.getEndYear() != null) {
            period = e.getStartYear() + " – " + e.getEndYear();
        } else if (e.getEndYear() != null) {
            period = String.valueOf(e.getEndYear());
        } else if (e.getStartYear() != null) {
            period = e.getStartYear() + " – " + (e.getStartYear() > LocalDate.now().getYear() ? "" : "Present");
        } else {
            period = null;
        }
        return new EducationView(e.getInstitution(), e.getQualification(), e.getFieldOfStudy(), e.getLocation(),
                period, TextBlocks.paragraphs(e.getDetails()));
    }

    public static SkillCategoryView skillCategory(SkillCategory c) {
        return new SkillCategoryView(c.getName(), c.getDescription(), c.getSkills().stream()
                .map(s -> new SkillView(s.getName(), s.getEvidenceLevel().getLabel(), s.getEvidenceLevel().getKey(),
                        s.getContextNote()))
                .toList());
    }

    public static SocialProfileView social(SocialProfile s) {
        return new SocialProfileView(s.getPlatform().name().toLowerCase(Locale.ROOT), s.getLabel(), s.getUrl());
    }

    private static ImageView image(ProjectImage i) {
        return image(i.getMediaAsset(), i.getAltText(), i.getCaption());
    }

    private static ImageView image(MediaAsset a, String alt, String caption) {
        return new ImageView(a.getPublicUrl(), alt, a.getWidth(), a.getHeight(), caption);
    }
}
