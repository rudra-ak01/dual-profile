package dev.rudra.portfolio.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import dev.rudra.portfolio.dto.view.EducationView;
import dev.rudra.portfolio.dto.view.ExperienceView;
import dev.rudra.portfolio.dto.view.ProjectDetailView;
import dev.rudra.portfolio.dto.view.ProjectSummaryView;
import dev.rudra.portfolio.dto.view.ResumeView;
import dev.rudra.portfolio.dto.view.ResumeView.Contact;
import dev.rudra.portfolio.dto.view.ResumeView.EducationItem;
import dev.rudra.portfolio.dto.view.ResumeView.ProjectItem;
import dev.rudra.portfolio.dto.view.ResumeView.Role;
import dev.rudra.portfolio.dto.view.ResumeView.SkillLine;
import dev.rudra.portfolio.dto.view.SkillCategoryView;
import dev.rudra.portfolio.dto.view.SkillView;
import dev.rudra.portfolio.dto.view.SocialProfileView;
import dev.rudra.portfolio.entity.EvidenceLevel;
import dev.rudra.portfolio.entity.IdentityContent;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.PortfolioProfile;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds the downloadable résumé from one identity's <em>published</em> content
 * and renders it to a text-based PDF.
 *
 * <p>ATS-friendly by construction: one column, standard section headings, no
 * tables, images, icons or text in headers and footers; real selectable text in
 * a standard font; consistent "MMM yyyy – MMM yyyy" dates; reverse-chronological
 * order; skills that are only "currently learning" are left out. The PDF is
 * cached per identity and rebuilt after any administrative change.
 */
@Service
@Transactional(readOnly = true)
public class ResumeService {

    static final int MAX_BULLETS_PER_ROLE = 6;
    private static final int MIN_BULLETS_PER_ROLE = 3;
    static final int MAX_PROJECTS = 4;
    static final int MAX_BULLETS_PER_PROJECT = 3;
    static final int MAX_DETAILS_PER_EDUCATION = 3;
    static final int MAX_KEYWORDS = 40;

    private final PublicPortfolioService portfolio;
    private final ProfileService profiles;
    private final IdentityContentService contents;
    private final SiteSettingsService siteSettings;
    private final ITemplateEngine templates;

    public ResumeService(PublicPortfolioService portfolio, ProfileService profiles, IdentityContentService contents,
                         SiteSettingsService siteSettings, ITemplateEngine templates) {
        this.portfolio = portfolio;
        this.profiles = profiles;
        this.contents = contents;
        this.siteSettings = siteSettings;
        this.templates = templates;
    }

    /** The PDF for one identity, cached until the next administrative change. */
    @Cacheable(cacheNames = PublicCacheInvalidator.CACHE, key = "'resume:' + #identity.name()")
    public byte[] pdf(IdentityType identity) {
        return render(build(identity));
    }

    /** Download name, e.g. {@code Rudra-Prasad-Acharya-Resume.pdf} (ASCII only, safe in any header). */
    public String fileName() {
        String ascii = Normalizer.normalize(profiles.get().getFullName(), Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^A-Za-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        return (ascii.isEmpty() ? "" : ascii + "-") + "Resume.pdf";
    }

    public ResumeView build(IdentityType identity) {
        PortfolioProfile profile = profiles.get();
        IdentityContent content = contents.content(identity);

        String name = ResumeText.line(profile.getFullName());
        String headline = ResumeText.line(firstNonBlank(content.getResumeHeadline(), identity.getLabel()));
        List<SkillLine> skills = skills(identity);

        String keywords = skills.stream()
                .flatMap(line -> Stream.of(line.skills().split(", ")))
                .distinct()
                .limit(MAX_KEYWORDS)
                .collect(Collectors.joining(", "));

        return new ResumeView(name, headline, contacts(profile), summary(content), skills,
                experience(identity), projects(identity), education(identity),
                name + " - " + headline + " - Resume", keywords);
    }

    public byte[] render(ResumeView view) {
        Context context = new Context(Locale.ENGLISH);
        context.setVariable("r", view);
        String html = templates.process("resume/resume", context);

        ByteArrayOutputStream out = new ByteArrayOutputStream(64 * 1024);
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useFastMode();
        builder.useUnicodeLineBreaker(new SpaceOnlyBreaker());
        builder.withHtmlContent(html, null);
        builder.withProducer(view.fullName());
        builder.toStream(out);
        try {
            builder.run();
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not render the résumé PDF", ex);
        }
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ sections

    private List<Contact> contacts(PortfolioProfile profile) {
        List<Contact> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        add(out, seen, new Contact("location", ResumeText.line(profile.getLocation()), null));
        String phone = ResumeText.line(profile.getPhone());
        if (phone != null) {
            add(out, seen, new Contact("phone", phone, "tel:" + phone.replaceAll("[^+0-9]", "")));
        }
        String email = ResumeText.line(profile.getPublicEmail());
        if (email != null) {
            add(out, seen, new Contact("email", email, "mailto:" + email));
        }
        List<SocialProfileView> socials = portfolio.socialProfiles();
        for (String platform : List.of("linkedin", "github", "website")) {
            socials.stream().filter(s -> platform.equals(s.platform())).findFirst()
                    .ifPresent(s -> add(out, seen, new Contact(platform, displayUrl(s.url()), s.url())));
        }
        siteSettings.configuredBaseUrl().filter(ResumeService::isPublicAddress)
                .ifPresent(url -> add(out, seen, new Contact("portfolio", displayUrl(url), url)));
        return List.copyOf(out);
    }

    private static void add(List<Contact> out, Set<String> seen, Contact contact) {
        if (contact.text() != null && seen.add(contact.text().toLowerCase(Locale.ROOT))) {
            out.add(contact);
        }
    }

    private static String summary(IdentityContent content) {
        return ResumeText.line(firstNonBlank(content.getResumeSummary(), content.getHeroIntroduction()));
    }

    private List<SkillLine> skills(IdentityType identity) {
        List<SkillLine> lines = new ArrayList<>();
        for (SkillCategoryView category : portfolio.skills(identity)) {
            String names = category.skills().stream()
                    .filter(s -> !EvidenceLevel.LEARNING.getKey().equals(s.evidenceKey()))
                    .map(SkillView::name)
                    .map(ResumeText::line)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.joining(", "));
            String label = ResumeText.line(category.name());
            if (!names.isEmpty() && label != null) {
                lines.add(new SkillLine(label, names));
            }
        }
        return List.copyOf(lines);
    }

    private List<Role> experience(IdentityType identity) {
        List<Role> roles = new ArrayList<>();
        for (ExperienceView e : portfolio.experience(identity)) {
            // Results first. Duties only fill in when there are too few results to describe the role.
            List<String> bullets = bullets(MAX_BULLETS_PER_ROLE,
                    Stream.concat(Stream.of(e.highlight()), e.accomplishments().stream()));
            if (bullets.size() < MIN_BULLETS_PER_ROLE) {
                bullets = bullets(MAX_BULLETS_PER_ROLE, Stream.concat(bullets.stream(), e.responsibilities().stream()));
            }
            if (bullets.isEmpty()) {
                bullets = bullets(3, e.summary().stream());
            }
            String place = join(" | ", ResumeText.line(e.location()), ResumeText.line(e.employmentType()));
            roles.add(new Role(ResumeText.line(e.position()), ResumeText.line(e.organization()),
                    ResumeText.line(e.period()), place, bullets));
        }
        return List.copyOf(roles);
    }

    private List<ProjectItem> projects(IdentityType identity) {
        List<ProjectItem> items = new ArrayList<>();
        for (ProjectSummaryView p : portfolio.projects(identity).stream().limit(MAX_PROJECTS).toList()) {
            List<String> outcomes = portfolio.project(identity, p.slug())
                    .map(ProjectDetailView::outcomes).orElse(List.of());
            List<String> bullets = bullets(MAX_BULLETS_PER_PROJECT,
                    Stream.concat(Stream.of(p.summary()), outcomes.stream()));
            String link = firstNonBlank(p.repositoryUrl(), p.liveUrl());
            String technologies = p.technologies().stream().map(ResumeText::line).filter(Objects::nonNull)
                    .distinct().collect(Collectors.joining(", "));
            items.add(new ProjectItem(ResumeText.line(p.title()), link == null ? null : displayUrl(link), link,
                    technologies.isEmpty() ? null : technologies, bullets));
        }
        return List.copyOf(items);
    }

    private List<EducationItem> education(IdentityType identity) {
        List<EducationItem> items = new ArrayList<>();
        for (EducationView e : portfolio.education(identity)) {
            String qualification = join(", ", ResumeText.line(e.qualification()), ResumeText.line(e.fieldOfStudy()));
            String period = e.period() == null ? null
                    : ResumeText.line(e.period().replaceAll("\\s*[–-]\\s*$", ""));
            String institution = join(" | ", ResumeText.line(e.institution()), ResumeText.line(e.location()));
            items.add(new EducationItem(qualification, institution, period,
                    bullets(MAX_DETAILS_PER_EDUCATION, e.details().stream())));
        }
        return List.copyOf(items);
    }

    // ------------------------------------------------------------------ helpers

    /** Clean, de-duplicated bullet lines (in order), at most {@code max}. */
    private static List<String> bullets(int max, Stream<String> lines) {
        return lines.map(ResumeText::line)
                .filter(Objects::nonNull)
                .map(l -> l.replaceFirst("^[-*•]\\s*", ""))
                .filter(l -> !l.isEmpty())
                .collect(ArrayList<String>::new, (kept, line) -> {
                    if (kept.size() < max && kept.stream().noneMatch(k -> sameIdea(k, line))) {
                        kept.add(line);
                    }
                }, List::addAll)
                .stream().toList();
    }

    /**
     * True when two bullets say the same thing in slightly different words (for example a role's highlight
     * repeating one of its responsibilities): most of the shorter one's words appear in the other.
     */
    static boolean sameIdea(String a, String b) {
        Set<String> wa = words(a);
        Set<String> wb = words(b);
        if (wa.isEmpty() || wb.isEmpty()) {
            return a.equalsIgnoreCase(b);
        }
        Set<String> small = wa.size() <= wb.size() ? wa : wb;
        Set<String> large = small == wa ? wb : wa;
        long shared = small.stream().filter(large::contains).count();
        return shared >= 4 && shared >= Math.ceil(small.size() * 0.75);
    }

    private static Set<String> words(String text) {
        Set<String> out = new HashSet<>();
        for (String w : text.toLowerCase(Locale.ROOT).split("[^a-z0-9+#]+")) {
            if (w.length() > 3) {
                out.add(w.endsWith("s") ? w.substring(0, w.length() - 1) : w);   // "promotes" = "promote"
            }
        }
        return out;
    }

    /** A local or private address (dev and test setups) must never be printed as the portfolio link. */
    public static boolean isPublicAddress(String url) {
        String host;
        try {
            host = java.net.URI.create(url.strip()).getHost();
        } catch (IllegalArgumentException ex) {
            return false;
        }
        if (host == null) {
            return false;
        }
        host = host.toLowerCase(Locale.ROOT);
        return !(host.equals("localhost") || host.endsWith(".localhost") || host.endsWith(".local")
                || host.endsWith(".internal") || host.matches("^(127|10)\\..*")
                || host.matches("^192\\.168\\..*") || host.matches("^172\\.(1[6-9]|2[0-9]|3[01])\\..*")
                || host.matches("^[0-9.]+$") || host.contains(":"));
    }

    /** "https://www.github.com/user/" → "github.com/user": what recruiters read and ATS index as text. */
    static String displayUrl(String url) {
        return ResumeText.line(url.strip().replaceFirst("(?i)^https?://", "").replaceFirst("(?i)^www\\.", "")
                .replaceAll("/+$", ""));
    }

    private static String join(String separator, String... parts) {
        String joined = Stream.of(parts).filter(Objects::nonNull).collect(Collectors.joining(separator));
        return joined.isEmpty() ? null : joined;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    /**
     * Breaks lines only at spaces. The default breaker also breaks after hyphens, so "role-based" could end
     * a line as "role-" and be read back by a parser as "rolebased", losing the keyword.
     */
    static final class SpaceOnlyBreaker implements com.openhtmltopdf.extend.FSTextBreaker {
        private String text = "";
        private int position;

        @Override
        public void setText(String newText) {
            text = newText == null ? "" : newText;
            position = 0;
        }

        @Override
        public int next() {
            if (position >= text.length()) {
                return java.text.BreakIterator.DONE;
            }
            int i = position;
            while (i < text.length() && !Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            position = i;
            return i;
        }
    }
}
