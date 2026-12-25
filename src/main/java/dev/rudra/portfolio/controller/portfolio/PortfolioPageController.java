package dev.rudra.portfolio.controller.portfolio;

import dev.rudra.portfolio.dto.publicform.ContactForm;
import dev.rudra.portfolio.dto.view.AboutView;
import dev.rudra.portfolio.dto.view.ProjectDetailView;
import dev.rudra.portfolio.dto.view.ProjectSummaryView;
import dev.rudra.portfolio.entity.EvidenceLevel;
import dev.rudra.portfolio.service.ContactService;
import dev.rudra.portfolio.service.IdentityResolver;
import dev.rudra.portfolio.service.PublicPortfolioService;
import dev.rudra.portfolio.service.RenderContext;
import dev.rudra.portfolio.service.SeoService;
import dev.rudra.portfolio.service.ResumeService;
import dev.rudra.portfolio.service.SiteSettingsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Public pages. Every handler resolves the identity once and renders that
 * identity's own template set; URLs are identical for both identities and
 * there is no visitor-facing way to choose between them.
 */
@Controller
public class PortfolioPageController {

    private static final DateTimeFormatter UPDATED_FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH).withZone(ZoneOffset.UTC);

    private final IdentityResolver resolver;
    private final PublicPortfolioService portfolio;
    private final SeoService seo;
    private final ContactService contact;
    private final SiteSettingsService siteSettings;
    private final ResumeService resumes;

    public PortfolioPageController(IdentityResolver resolver, PublicPortfolioService portfolio, SeoService seo,
                                   ContactService contact, SiteSettingsService siteSettings, ResumeService resumes) {
        this.resolver = resolver;
        this.portfolio = portfolio;
        this.seo = seo;
        this.contact = contact;
        this.siteSettings = siteSettings;
        this.resumes = resumes;
    }

    @GetMapping("/")
    public String home(HttpServletRequest request, HttpServletResponse response, Model model) {
        RenderContext ctx = prepare(request, response, model, "home");
        model.addAttribute("summary", portfolio.summary(ctx.identity()));
        model.addAttribute("featured", portfolio.projects(ctx.identity()).stream()
                .filter(ProjectSummaryView::featured).limit(3).toList());
        model.addAttribute("meta", seo.build(ctx, request, null, null, "/", null, true));
        return ctx.view("home");
    }

    @GetMapping("/about")
    public String about(HttpServletRequest request, HttpServletResponse response, Model model) {
        RenderContext ctx = prepare(request, response, model, "about");
        AboutView about = portfolio.about(ctx.identity());
        model.addAttribute("about", about);
        String image = ctx.design().showPortrait() && about.portrait() != null ? about.portrait().url() : null;
        String description = about.biography().isEmpty() ? null : about.biography().getFirst();
        model.addAttribute("meta", seo.build(ctx, request, "About", description, "/about", image, true));
        return ctx.view("about");
    }

    @GetMapping("/experience")
    public String experience(HttpServletRequest request, HttpServletResponse response, Model model) {
        RenderContext ctx = prepare(request, response, model, "experience");
        model.addAttribute("experiences", portfolio.experience(ctx.identity()));
        var intro = portfolio.pageCopy(ctx.identity()).experienceIntro();
        model.addAttribute("meta", seo.build(ctx, request, "Experience", intro.isEmpty() ? null : intro.getFirst(),
                "/experience", null, false));
        return ctx.view("experience");
    }

    @GetMapping("/work")
    public String work(HttpServletRequest request, HttpServletResponse response, Model model) {
        RenderContext ctx = prepare(request, response, model, "work");
        model.addAttribute("projects", portfolio.projects(ctx.identity()));
        var intro = portfolio.pageCopy(ctx.identity()).workIntro();
        String title = ctx.isJava() ? "Work" : "Security Work";
        model.addAttribute("meta", seo.build(ctx, request, title, intro.isEmpty() ? null : intro.getFirst(),
                "/work", null, false));
        return ctx.view("work");
    }

    @GetMapping("/work/{slug}")
    public String project(@PathVariable String slug, HttpServletRequest request, HttpServletResponse response,
                          Model model) {
        RenderContext ctx = prepare(request, response, model, "work");
        ProjectDetailView project = portfolio.project(ctx.identity(), slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("project", project);
        model.addAttribute("sections", CaseSection.of(project, ctx.identity()));
        model.addAttribute("updatedLabel", UPDATED_FORMAT.format(project.updatedAt()));
        String image = project.images().isEmpty() ? null : project.images().getFirst().url();
        model.addAttribute("meta", seo.build(ctx, request, project.title(), project.summary(),
                "/work/" + project.slug(), image, false));
        return ctx.view("project-detail");
    }

    @GetMapping("/technical-profile")
    public String technicalProfile(HttpServletRequest request, HttpServletResponse response, Model model) {
        RenderContext ctx = prepare(request, response, model, "technical-profile");
        model.addAttribute("categories", portfolio.skills(ctx.identity()));
        model.addAttribute("evidenceLevels", EvidenceLevel.values());
        var intro = portfolio.pageCopy(ctx.identity()).technicalProfileIntro();
        model.addAttribute("meta", seo.build(ctx, request, "Technical Profile", intro.isEmpty() ? null : intro.getFirst(),
                "/technical-profile", null, false));
        return ctx.view("technical-profile");
    }

    @GetMapping("/education")
    public String education(HttpServletRequest request, HttpServletResponse response, Model model) {
        RenderContext ctx = prepare(request, response, model, "education");
        model.addAttribute("educationRecords", portfolio.education(ctx.identity()));
        var intro = portfolio.pageCopy(ctx.identity()).educationIntro();
        model.addAttribute("meta", seo.build(ctx, request, "Education", intro.isEmpty() ? null : intro.getFirst(),
                "/education", null, false));
        return ctx.view("education");
    }

    @GetMapping("/contact")
    public String contactPage(HttpServletRequest request, HttpServletResponse response, Model model) {
        if (!model.containsAttribute("contactForm")) {
            model.addAttribute("contactForm", new ContactForm());
        }
        return renderContact(request, response, model);
    }

    @PostMapping("/contact")
    public String submitContact(@Valid @ModelAttribute("contactForm") ContactForm form, BindingResult binding,
                                HttpServletRequest request, HttpServletResponse response, Model model,
                                RedirectAttributes redirect) {
        RenderContext ctx = resolver.resolve(request);
        if (binding.hasErrors()) {
            response.setStatus(HttpStatus.UNPROCESSABLE_ENTITY.value());
            return renderContact(request, response, model);
        }
        ContactService.Outcome outcome = contact.submit(form, ctx.identity(), request.getRemoteAddr());
        switch (outcome) {
            case ACCEPTED, SPAM_DISCARDED -> {
                // Bots get the same success response so they learn nothing.
                redirect.addFlashAttribute("contactSent", true);
                return "redirect:/contact";
            }
            case RATE_LIMITED -> model.addAttribute("contactError",
                    "You've sent several messages recently. Please try again a little later.");
            case EXPIRED -> model.addAttribute("contactError",
                    "That form was open too briefly or for too long. Please check your message and send it again.");
            case DISABLED -> model.addAttribute("contactError", "The contact form is currently closed.");
        }
        response.setStatus(HttpStatus.UNPROCESSABLE_ENTITY.value());
        return renderContact(request, response, model);
    }

    private String renderContact(HttpServletRequest request, HttpServletResponse response, Model model) {
        RenderContext ctx = prepare(request, response, model, "contact");
        model.addAttribute("contact", portfolio.contact(ctx.identity()));
        model.addAttribute("formToken", contact.issueToken());
        var intro = portfolio.pageCopy(ctx.identity()).contactIntro();
        model.addAttribute("meta", seo.build(ctx, request, "Contact", intro.isEmpty() ? null : intro.getFirst(),
                "/contact", null, false));
        return ctx.view("contact");
    }

    private RenderContext prepare(HttpServletRequest request, HttpServletResponse response, Model model, String page) {
        RenderContext ctx = resolver.resolve(request);
        if (ctx.preview()) {
            response.setHeader("X-Robots-Tag", "noindex, nofollow");
            response.setHeader("Cache-Control", "no-store");
        }
        model.addAttribute("ctx", ctx);
        model.addAttribute("design", ctx.design());
        model.addAttribute("profile", portfolio.profile(ctx.identity()));
        model.addAttribute("nav", NavItem.forIdentity(ctx.identity()));
        model.addAttribute("activePage", page);
        model.addAttribute("socialProfiles", portfolio.socialProfiles());
        model.addAttribute("terminal", portfolio.terminal(ctx.identity()));
        model.addAttribute("copy", portfolio.pageCopy(ctx.identity()));
        model.addAttribute("resumeEnabled", ctx.preview() || siteSettings.get().isResumeEnabled());
        model.addAttribute("resumeFileName", resumes.fileName());
        return ctx;
    }
}
