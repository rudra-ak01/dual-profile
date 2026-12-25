package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.dto.admin.IdentityContentForm;
import dev.rudra.portfolio.dto.admin.ProfileForm;
import dev.rudra.portfolio.dto.admin.TerminalConfigForm;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.security.CurrentAdmin;
import dev.rudra.portfolio.service.IdentityContentService;
import dev.rudra.portfolio.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Shared profile plus each identity's own editorial content and terminal settings. */
@Controller
@RequestMapping("/admin/content")
public class ContentAdminController {

    private final ProfileService profiles;
    private final IdentityContentService contents;

    public ContentAdminController(ProfileService profiles, IdentityContentService contents) {
        this.profiles = profiles;
        this.contents = contents;
    }

    // ---------------- Shared profile ----------------

    @GetMapping("/profile")
    public String profile(Model model) {
        if (!model.containsAttribute("profileForm")) {
            model.addAttribute("profileForm", ProfileForm.from(profiles.get()));
        }
        model.addAttribute("profile", profiles.get());
        return "admin/content/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileForm form, BindingResult binding,
                                Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("profile", profiles.get());
            return "admin/content/profile";
        }
        profiles.update(form);
        redirect.addFlashAttribute("successMessage", "Shared profile saved. Both identities use it.");
        return "redirect:/admin/content/profile";
    }

    @PostMapping("/profile/image")
    public String uploadPortrait(@RequestParam("file") MultipartFile file,
                                 @RequestParam(value = "altText", required = false) String altText,
                                 RedirectAttributes redirect) {
        profiles.replaceProfileImage(file, altText, CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage", "Portrait updated.");
        return "redirect:/admin/content/profile";
    }

    @PostMapping("/profile/image/remove")
    public String removePortrait(RedirectAttributes redirect) {
        profiles.removeProfileImage();
        redirect.addFlashAttribute("successMessage", "Portrait removed.");
        return "redirect:/admin/content/profile";
    }

    // ---------------- Identity-specific content ----------------

    @GetMapping("/{identity}")
    public String identityContent(@PathVariable IdentityType identity, Model model) {
        if (!model.containsAttribute("contentForm")) {
            model.addAttribute("contentForm", IdentityContentForm.from(contents.content(identity)));
        }
        if (!model.containsAttribute("terminalForm")) {
            model.addAttribute("terminalForm", TerminalConfigForm.from(contents.terminal(identity)));
        }
        model.addAttribute("identity", identity);
        model.addAttribute("identities", IdentityType.values());
        return "admin/content/identity";
    }

    @PostMapping("/{identity}/text")
    public String updateText(@PathVariable IdentityType identity,
                             @Valid @ModelAttribute("contentForm") IdentityContentForm form, BindingResult binding,
                             Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("terminalForm", TerminalConfigForm.from(contents.terminal(identity)));
            model.addAttribute("identity", identity);
            model.addAttribute("identities", IdentityType.values());
            return "admin/content/identity";
        }
        contents.updateContent(identity, form);
        redirect.addFlashAttribute("successMessage", identity.getLabel() + " content saved.");
        return "redirect:/admin/content/" + identity.getAssetKey();
    }

    @PostMapping("/{identity}/terminal")
    public String updateTerminal(@PathVariable IdentityType identity,
                                 @Valid @ModelAttribute("terminalForm") TerminalConfigForm form, BindingResult binding,
                                 Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("contentForm", IdentityContentForm.from(contents.content(identity)));
            model.addAttribute("identity", identity);
            model.addAttribute("identities", IdentityType.values());
            return "admin/content/identity";
        }
        contents.updateTerminal(identity, form);
        redirect.addFlashAttribute("successMessage", identity.getLabel() + " terminal settings saved.");
        return "redirect:/admin/content/" + identity.getAssetKey() + "#terminal";
    }
}
