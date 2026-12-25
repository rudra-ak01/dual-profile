package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.PublishedIdentityHistory;
import dev.rudra.portfolio.security.CurrentAdmin;
import dev.rudra.portfolio.service.IdentityPublicationService;
import dev.rudra.portfolio.service.PreviewService;
import dev.rudra.portfolio.service.SiteSettingsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** ADMIN DASHBOARD → PORTFOLIO IDENTITY & APPEARANCE: select, preview, publish, restore. */
@Controller
@RequestMapping("/admin/identity")
public class IdentityManagementController {

    private final IdentityPublicationService publication;
    private final PreviewService previews;
    private final SiteSettingsService siteSettings;

    public IdentityManagementController(IdentityPublicationService publication, PreviewService previews,
                                        SiteSettingsService siteSettings) {
        this.publication = publication;
        this.previews = previews;
        this.siteSettings = siteSettings;
    }

    @GetMapping
    public String page(@RequestParam(defaultValue = "0") int page, HttpServletRequest request, Model model) {
        Page<PublishedIdentityHistory> history = publication.history(page, 15);
        model.addAttribute("cards", publication.overview());
        model.addAttribute("settings", siteSettings.get());
        model.addAttribute("history", history);
        model.addAttribute("preview", previews.current(request).orElse(null));
        return "admin/identity-management";
    }

    @PostMapping("/select")
    public String select(@RequestParam IdentityType identity, RedirectAttributes redirect) {
        publication.select(identity, CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage",
                identity.getLabel() + " selected. Preview it, then confirm publication when ready. Nothing public has changed.");
        return "redirect:/admin/identity";
    }

    @PostMapping("/clear-selection")
    public String clearSelection(RedirectAttributes redirect) {
        publication.clearSelection(CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage", "Selection cleared.");
        return "redirect:/admin/identity";
    }

    @PostMapping("/preview")
    public String preview(@RequestParam IdentityType identity,
                          @RequestParam(defaultValue = "false") boolean draftDesign, HttpSession session) {
        previews.start(session, identity, draftDesign);
        return "redirect:/";
    }

    @PostMapping("/preview/cancel")
    public String cancelPreview(HttpSession session, RedirectAttributes redirect) {
        previews.cancel(session);
        redirect.addFlashAttribute("successMessage", "Preview closed.");
        return "redirect:/admin/identity";
    }

    @PostMapping("/publish")
    public String publish(@RequestParam IdentityType identity,
                          @RequestParam(defaultValue = "false") boolean confirm,
                          HttpSession session, RedirectAttributes redirect) {
        publication.publish(identity, confirm, CurrentAdmin.username());
        previews.cancel(session);
        redirect.addFlashAttribute("successMessage", identity.getLabel() + " is now the public identity.");
        return "redirect:/admin/identity";
    }

    @PostMapping("/restore-previous")
    public String restorePrevious(@RequestParam(defaultValue = "false") boolean confirm, HttpSession session,
                                  RedirectAttributes redirect) {
        if (!confirm) {
            redirect.addFlashAttribute("errorMessage", "Tick the confirmation box to restore the previous identity.");
            return "redirect:/admin/identity";
        }
        PublishedIdentityHistory entry = publication.restorePrevious(CurrentAdmin.username());
        previews.cancel(session);
        redirect.addFlashAttribute("successMessage", entry.getNewIdentity().getLabel() + " has been restored.");
        return "redirect:/admin/identity";
    }

    @PostMapping("/history/{id}/restore")
    public String restoreFromHistory(@PathVariable long id, @RequestParam(defaultValue = "false") boolean confirm,
                                     HttpSession session, RedirectAttributes redirect) {
        if (!confirm) {
            redirect.addFlashAttribute("errorMessage", "Confirm the restore to continue.");
            return "redirect:/admin/identity";
        }
        PublishedIdentityHistory entry = publication.restoreFromHistory(id, CurrentAdmin.username());
        previews.cancel(session);
        redirect.addFlashAttribute("successMessage", entry.getNewIdentity().getLabel() + " has been restored.");
        return "redirect:/admin/identity";
    }
}
