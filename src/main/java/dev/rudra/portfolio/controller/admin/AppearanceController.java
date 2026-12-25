package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.design.ImageTreatment;
import dev.rudra.portfolio.design.LayoutWidth;
import dev.rudra.portfolio.design.MotionPreference;
import dev.rudra.portfolio.design.NavIndicator;
import dev.rudra.portfolio.design.SiteTheme;
import dev.rudra.portfolio.dto.admin.DesignConfigForm;
import dev.rudra.portfolio.entity.DesignConfiguration;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.security.CurrentAdmin;
import dev.rudra.portfolio.service.DesignConfigurationService;
import dev.rudra.portfolio.service.PreviewService;
import dev.rudra.portfolio.service.SiteSettingsService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Identity-specific design tokens: draft, preview, publish, version rollback. */
@Controller
@RequestMapping("/admin/appearance")
public class AppearanceController {

    private final DesignConfigurationService designs;
    private final PreviewService previews;
    private final SiteSettingsService siteSettings;

    public AppearanceController(DesignConfigurationService designs, PreviewService previews,
                                SiteSettingsService siteSettings) {
        this.designs = designs;
        this.previews = previews;
        this.siteSettings = siteSettings;
    }

    @GetMapping
    public String index() {
        return "redirect:/admin/appearance/" + siteSettings.activeIdentity().getAssetKey();
    }

    @GetMapping("/{identity}")
    public String page(@PathVariable IdentityType identity, Model model) {
        if (!model.containsAttribute("designForm")) {
            DesignConfiguration source = designs.draft(identity).orElseGet(() -> designs.published(identity));
            DesignConfigForm form = DesignConfigForm.from(source);
            if (designs.draft(identity).isEmpty()) {
                form.setNote(null); // a new draft starts without the published version's note
            }
            model.addAttribute("designForm", form);
        }
        populate(identity, model);
        return "admin/appearance";
    }

    @PostMapping("/{identity}")
    public String saveDraft(@PathVariable IdentityType identity, @Valid @ModelAttribute("designForm") DesignConfigForm form,
                            BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            populate(identity, model);
            return "admin/appearance";
        }
        DesignConfiguration draft = designs.saveDraft(identity, form, CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage", "Draft saved as version " + draft.getVersionNumber()
                + ". The public site is unchanged until you publish it.");
        return "redirect:/admin/appearance/" + identity.getAssetKey();
    }

    @PostMapping("/{identity}/preview")
    public String preview(@PathVariable IdentityType identity, HttpSession session) {
        previews.start(session, identity, true);
        return "redirect:/";
    }

    @PostMapping("/{identity}/publish")
    public String publish(@PathVariable IdentityType identity, RedirectAttributes redirect) {
        DesignConfiguration published = designs.publishDraft(identity, CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage", "Design version " + published.getVersionNumber() + " published.");
        return "redirect:/admin/appearance/" + identity.getAssetKey();
    }

    @PostMapping("/{identity}/discard")
    public String discard(@PathVariable IdentityType identity, RedirectAttributes redirect) {
        designs.discardDraft(identity);
        redirect.addFlashAttribute("successMessage", "Draft discarded.");
        return "redirect:/admin/appearance/" + identity.getAssetKey();
    }

    @PostMapping("/{identity}/rollback/{versionId}")
    public String rollback(@PathVariable IdentityType identity, @PathVariable long versionId,
                           RedirectAttributes redirect) {
        DesignConfiguration restored = designs.rollback(identity, versionId, CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage", "Rolled back. " + restored.getNote() + " is live as version "
                + restored.getVersionNumber() + ".");
        return "redirect:/admin/appearance/" + identity.getAssetKey();
    }

    private void populate(IdentityType identity, Model model) {
        model.addAttribute("identity", identity);
        model.addAttribute("identities", IdentityType.values());
        model.addAttribute("published", designs.published(identity));
        model.addAttribute("draft", designs.draft(identity).orElse(null));
        model.addAttribute("versions", designs.versions(identity));
        model.addAttribute("themes", SiteTheme.values());
        model.addAttribute("layoutWidths", LayoutWidth.values());
        model.addAttribute("motions", MotionPreference.values());
        model.addAttribute("navIndicators", NavIndicator.values());
        model.addAttribute("imageTreatments", ImageTreatment.values());
    }
}
