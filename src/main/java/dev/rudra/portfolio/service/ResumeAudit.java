package dev.rudra.portfolio.service;

import dev.rudra.portfolio.dto.view.ExperienceView;
import dev.rudra.portfolio.dto.view.ResumeView;
import dev.rudra.portfolio.dto.view.SkillCategoryView;
import dev.rudra.portfolio.entity.EvidenceLevel;
import dev.rudra.portfolio.entity.IdentityContent;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.PortfolioProfile;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Reviews a résumé the way a recruiter and an applicant tracking system would,
 * and lists anything that would count against it. The layout is ATS-safe by
 * construction; these checks cover the content the administrator writes.
 */
@Service
@Transactional(readOnly = true)
public class ResumeAudit {

    public enum Severity { RED_FLAG, IMPROVEMENT }

    /** One finding, with where in the admin to fix it. */
    public record Finding(Severity severity, String message, String fixPath, String fixLabel) {
        public boolean redFlag() {
            return severity == Severity.RED_FLAG;
        }
    }

    /** The full report for one identity's résumé. */
    public record Report(IdentityType identity, int pages, List<Finding> findings) {
        public long redFlags() {
            return findings.stream().filter(Finding::redFlag).count();
        }

        public long improvements() {
            return findings.size() - redFlags();
        }
    }

    private static final Pattern WEAK_OPENER = Pattern.compile(
            "^(responsible for|worked on|helped( with)?|assisted( with)?|participated in|involved in|tasked with"
                    + "|duties included|in charge of)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern FIRST_PERSON = Pattern.compile("\\b(I|I'm|I've|I'd|me|my|myself)\\b");
    private static final Pattern WEAK_TITLE = Pattern.compile(
            "\\b(enthusiast|aspiring|wannabe|aspirant|hobbyist|beginner|learner)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLICHES = Pattern.compile(
            "\\b(hard[- ]?working|team player|go-getter|self[- ]motivated|detail[- ]oriented|results[- ]driven"
                    + "|think outside the box|synergy|rockstar|ninja|guru|passionate about|quick learner"
                    + "|dynamic individual)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern DIGIT = Pattern.compile("\\d");
    private static final int LONG_BULLET = 220;

    private static final String PROFILE = "/admin/content/profile";
    private static final String LINKS = "/admin/settings/social";
    private static final String SITE = "/admin/settings";
    private static final String SKILLS = "/admin/skills";
    private static final String EXPERIENCE = "/admin/experience";
    private static final String PROJECTS = "/admin/projects";
    private static final String EDUCATION = "/admin/education";

    private final ResumeService resumes;
    private final ProfileService profiles;
    private final IdentityContentService contents;
    private final PublicPortfolioService portfolio;
    private final SiteSettingsService siteSettings;

    public ResumeAudit(ResumeService resumes, ProfileService profiles, IdentityContentService contents,
                       PublicPortfolioService portfolio, SiteSettingsService siteSettings) {
        this.resumes = resumes;
        this.profiles = profiles;
        this.contents = contents;
        this.portfolio = portfolio;
        this.siteSettings = siteSettings;
    }

    public Report review(IdentityType identity) {
        ResumeView view = resumes.build(identity);
        PortfolioProfile profile = profiles.get();
        IdentityContent content = contents.content(identity);
        String identityText = "/admin/content/" + identity.getAssetKey();
        List<Finding> f = new ArrayList<>();

        // ---- contact details
        if (blank(profile.getPublicEmail())) {
            f.add(red("No email address. Recruiters cannot reply and most ATS reject a résumé without one.",
                    PROFILE, "Add a public email"));
        }
        if (blank(profile.getPhone())) {
            f.add(red("No phone number. Recruiters expect one, and many screen by phone first.",
                    PROFILE, "Add a phone number"));
        }
        if (blank(profile.getLocation())) {
            f.add(improve("No location. Add city and country; ATS filter candidates by location.",
                    PROFILE, "Add a location"));
        }
        if (missingContact(view, "linkedin")) {
            f.add(improve("No LinkedIn profile link. Recruiters check it as a matter of course.",
                    LINKS, "Add a LinkedIn link"));
        }
        if (missingContact(view, "github")) {
            f.add(improve("No GitHub link. For technical roles it is your evidence of real code.",
                    LINKS, "Add a GitHub link"));
        }
        if (siteSettings.configuredBaseUrl().filter(ResumeService::isPublicAddress).isEmpty()) {
            f.add(improve("The portfolio address is not printed: no public site address is set (local addresses "
                    + "such as localhost are left out).",
                    SITE, "Set the site address"));
        }

        // ---- headline and summary
        if (view.headline() != null && WEAK_TITLE.matcher(view.headline()).find()) {
            f.add(red("The headline \"" + view.headline() + "\" reads as a hobby, not a job title. Use the title "
                    + "you are applying for, e.g. \"Security Analyst\" or \"Junior Penetration Tester\".",
                    identityText, "Set a résumé headline"));
        }
        if (view.summary() == null) {
            f.add(red("No professional summary.", identityText, "Write a summary"));
        } else {
            int words = view.summary().split("\\s+").length;
            if (blank(content.getResumeSummary())) {
                f.add(improve("The summary reuses the website's hero introduction. A résumé-specific summary with "
                        + "your target role, core stack and strongest result reads better.",
                        identityText, "Write a résumé summary"));
            }
            if (words < 20 || words > 90) {
                f.add(improve("The summary has " + words + " words; 40–70 is ideal (2–4 sentences).",
                        identityText, "Edit the summary"));
            }
            if (FIRST_PERSON.matcher(view.summary()).find()) {
                f.add(improve("The summary uses \"I\" or \"my\". Résumés are written without pronouns "
                        + "(\"Backend developer building…\").", identityText, "Edit the summary"));
            }
            clichesIn(view.summary(), "summary", identityText, f);
        }

        // ---- skills
        long learningOnly = portfolio.skills(identity).stream().map(SkillCategoryView::skills).flatMap(List::stream)
                .filter(s -> EvidenceLevel.LEARNING.getKey().equals(s.evidenceKey())).count();
        long listed = view.skills().stream().mapToLong(s -> s.skills().split(", ").length).sum();
        if (listed == 0) {
            f.add(red("No skills are listed. ATS match candidates mostly on skill keywords.",
                    SKILLS, "Add skills"));
        } else if (listed < 6) {
            f.add(improve("Only " + listed + " skills are listed. Add the tools and technologies you have really "
                    + "used, named as job adverts name them.", SKILLS, "Add skills"));
        }
        if (learningOnly > 0) {
            f.add(improve(learningOnly + " skill(s) marked \"Currently learning\" are left off the résumé on "
                    + "purpose, so nothing on it can be challenged in an interview.", SKILLS, "Review skills"));
        }

        // ---- experience
        List<ExperienceView> roles = portfolio.experience(identity);
        if (roles.isEmpty()) {
            f.add(improve("No experience entries. That is fine for a student: projects and education carry the "
                    + "résumé. Add internships, freelance or volunteer work if you have any.",
                    EXPERIENCE, "Add experience"));
        }
        for (ResumeView.Role role : view.experience()) {
            if (role.bullets().isEmpty()) {
                f.add(red("\"" + role.position() + "\" has no description. Add 3–5 achievement bullets.",
                        EXPERIENCE, "Edit experience"));
            }
        }
        for (int i = 1; i < roles.size(); i++) {
            ExperienceView previous = roles.get(i - 1);
            ExperienceView current = roles.get(i);
            boolean outOfOrder = (current.current() && !previous.current())
                    || (current.current() == previous.current()
                    && current.startIso().compareTo(previous.startIso()) > 0);
            if (outOfOrder) {
                f.add(improve("Experience is not in reverse-chronological order (\"" + current.position()
                        + "\" is newer than the entry above it). Adjust the display order.",
                        EXPERIENCE, "Reorder experience"));
                break;
            }
        }

        // ---- projects and education
        if (view.projects().isEmpty()) {
            f.add(roles.isEmpty()
                    ? red("No published projects and no experience: nothing shows what you have built.",
                    PROJECTS, "Publish a project")
                    : improve("No published projects.", PROJECTS, "Publish a project"));
        }
        view.projects().stream().filter(p -> p.technologies() == null).forEach(p -> f.add(improve(
                "Project \"" + p.title() + "\" lists no technologies, so it adds no skill keywords.",
                PROJECTS, "Add technologies")));
        if (view.education().isEmpty()) {
            f.add(red("No education entry.", EDUCATION, "Add education"));
        }

        // ---- bullet quality across experience and projects
        List<String> bullets = Stream.concat(view.experience().stream().flatMap(r -> r.bullets().stream()),
                view.projects().stream().flatMap(p -> p.bullets().stream())).toList();
        bullets.stream().filter(b -> WEAK_OPENER.matcher(b).find()).findFirst().ifPresent(b -> f.add(improve(
                "Bullets such as \"" + shorten(b) + "\" describe duties, not results. Start with a strong verb "
                        + "(Built, Reduced, Automated, Secured…) and say what changed.", EXPERIENCE, "Edit bullets")));
        bullets.stream().filter(b -> FIRST_PERSON.matcher(b).find()).findFirst().ifPresent(b -> f.add(improve(
                "Bullets such as \"" + shorten(b) + "\" use \"I\" or \"my\"; leave pronouns out.",
                EXPERIENCE, "Edit bullets")));
        bullets.stream().filter(b -> b.length() > LONG_BULLET).findFirst().ifPresent(b -> f.add(improve(
                "Some bullets are longer than two lines (\"" + shorten(b) + "\"). Keep each to one or two lines.",
                EXPERIENCE, "Edit bullets")));
        if (!bullets.isEmpty() && bullets.stream().noneMatch(b -> DIGIT.matcher(b).find())) {
            f.add(improve("No bullet contains a number. Quantify at least a few results (users, %, time saved, "
                    + "tests, requests per second, vulnerabilities found).", EXPERIENCE, "Edit bullets"));
        }
        bullets.forEach(b -> clichesIn(b, "a bullet", EXPERIENCE, f));

        // ---- length
        int pages = pages(resumes.pdf(identity));
        if (pages > 2) {
            f.add(red("The résumé is " + pages + " pages. Keep it to one page (students and early career) or two "
                    + "at most: publish fewer projects or shorten bullets.", PROJECTS, "Trim content"));
        } else if (pages == 2 && roles.size() < 2) {
            f.add(improve("The résumé runs to two pages. With little work experience, one page is expected.",
                    PROJECTS, "Trim content"));
        }

        return new Report(identity, pages, f.stream().distinct().toList());
    }

    private static void clichesIn(String text, String where, String fixPath, List<Finding> f) {
        var m = CLICHES.matcher(text);
        if (m.find()) {
            f.add(new Finding(Severity.IMPROVEMENT, "\"" + m.group() + "\" in " + where
                    + " is a cliché recruiters skip. Replace it with evidence.", fixPath, "Edit text"));
        }
    }

    private static boolean missingContact(ResumeView view, String kind) {
        return view.contacts().stream().noneMatch(c -> kind.equals(c.kind()));
    }

    private static int pages(byte[] pdf) {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return doc.getNumberOfPages();
        } catch (IOException ex) {
            return 0;
        }
    }

    private static String shorten(String text) {
        return text.length() <= 60 ? text : text.substring(0, 57).strip() + "…";
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static Finding red(String message, String fixPath, String fixLabel) {
        return new Finding(Severity.RED_FLAG, message, fixPath, fixLabel);
    }

    private static Finding improve(String message, String fixPath, String fixLabel) {
        return new Finding(Severity.IMPROVEMENT, message, fixPath, fixLabel);
    }
}
