package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.dto.admin.PasswordChangeForm;
import dev.rudra.portfolio.dto.admin.SiteSettingsForm;
import dev.rudra.portfolio.dto.admin.SocialProfileForm;
import dev.rudra.portfolio.entity.SiteSettings;
import dev.rudra.portfolio.entity.SocialPlatform;
import dev.rudra.portfolio.security.CurrentAdmin;
import dev.rudra.portfolio.service.AdminAccountService;
import dev.rudra.portfolio.service.ContactService;
import dev.rudra.portfolio.service.SiteSettingsService;
import dev.rudra.portfolio.service.SocialProfileService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Site settings, account password, public profile links and contact messages. */
@Controller
public class SettingsAdminController {

    private final SiteSettingsService siteSettings;
    private final AdminAccountService accounts;
    private final SocialProfileService socials;
    private final ContactService contact;

    public SettingsAdminController(SiteSettingsService siteSettings, AdminAccountService accounts,
                                   SocialProfileService socials, ContactService contact) {
        this.siteSettings = siteSettings;
        this.accounts = accounts;
        this.socials = socials;
        this.contact = contact;
    }

    // ---------------- Site settings & account ----------------

    @GetMapping("/admin/settings")
    public String settings(Model model) {
        SiteSettings settings = siteSettings.get();
        if (!model.containsAttribute("siteForm")) {
            SiteSettingsForm form = new SiteSettingsForm();
            form.setBaseUrl(settings.getBaseUrl());
            form.setContactFormEnabled(settings.isContactFormEnabled());
            form.setResumeEnabled(settings.isResumeEnabled());
            model.addAttribute("siteForm", form);
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new PasswordChangeForm());
        }
        return "admin/settings/site";
    }

    @PostMapping("/admin/settings/site")
    public String updateSite(@Valid @ModelAttribute("siteForm") SiteSettingsForm form, BindingResult binding,
                             Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("passwordForm", new PasswordChangeForm());
            return "admin/settings/site";
        }
        siteSettings.update(form, CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage", "Site settings saved.");
        return "redirect:/admin/settings";
    }

    @PostMapping("/admin/settings/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordChangeForm form, BindingResult binding,
                                 Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            SiteSettingsForm siteForm = new SiteSettingsForm();
            siteForm.setBaseUrl(siteSettings.get().getBaseUrl());
            siteForm.setContactFormEnabled(siteSettings.get().isContactFormEnabled());
            siteForm.setResumeEnabled(siteSettings.get().isResumeEnabled());
            model.addAttribute("siteForm", siteForm);
            return "admin/settings/site";
        }
        accounts.changePassword(CurrentAdmin.username(), form.getCurrentPassword(), form.getNewPassword());
        redirect.addFlashAttribute("successMessage", "Password changed.");
        return "redirect:/admin/settings";
    }

    // ---------------- Public profile links ----------------

    @GetMapping("/admin/settings/social")
    public String social(Model model) {
        model.addAttribute("socialProfiles", socials.all());
        model.addAttribute("platforms", SocialPlatform.values());
        if (!model.containsAttribute("socialForm")) {
            model.addAttribute("socialForm", new SocialProfileForm());
        }
        return "admin/settings/social";
    }

    @PostMapping("/admin/settings/social")
    public String createSocial(@Valid @ModelAttribute("socialForm") SocialProfileForm form, BindingResult binding,
                               Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("socialProfiles", socials.all());
            model.addAttribute("platforms", SocialPlatform.values());
            return "admin/settings/social";
        }
        socials.create(form);
        redirect.addFlashAttribute("successMessage", "Profile link added.");
        return "redirect:/admin/settings/social";
    }

    @PostMapping("/admin/settings/social/{id}")
    public String updateSocial(@PathVariable long id, @Valid @ModelAttribute SocialProfileForm form,
                               BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", "Not saved: links need a label and a full https:// address.");
            return "redirect:/admin/settings/social";
        }
        socials.update(id, form);
        redirect.addFlashAttribute("successMessage", "Profile link saved.");
        return "redirect:/admin/settings/social";
    }

    @PostMapping("/admin/settings/social/{id}/delete")
    public String deleteSocial(@PathVariable long id, RedirectAttributes redirect) {
        socials.delete(id);
        redirect.addFlashAttribute("successMessage", "Profile link deleted.");
        return "redirect:/admin/settings/social";
    }

    // ---------------- Contact messages ----------------

    @GetMapping("/admin/messages")
    public String messages(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("messages", contact.page(page, 20));
        return "admin/messages/list";
    }

    @GetMapping("/admin/messages/{id}")
    public String message(@PathVariable long id, Model model) {
        model.addAttribute("message", contact.open(id));
        return "admin/messages/view";
    }

    @PostMapping("/admin/messages/{id}/delete")
    public String deleteMessage(@PathVariable long id, RedirectAttributes redirect) {
        contact.delete(id);
        redirect.addFlashAttribute("successMessage", "Message deleted.");
        return "redirect:/admin/messages";
    }
}
