package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.dto.admin.SkillCategoryForm;
import dev.rudra.portfolio.dto.admin.SkillForm;
import dev.rudra.portfolio.entity.EvidenceLevel;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.service.SiteSettingsService;
import dev.rudra.portfolio.service.SkillService;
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

@Controller
@RequestMapping("/admin/skills")
public class SkillAdminController {

    private final SkillService skills;
    private final SiteSettingsService siteSettings;

    public SkillAdminController(SkillService skills, SiteSettingsService siteSettings) {
        this.skills = skills;
        this.siteSettings = siteSettings;
    }

    @GetMapping
    public String index() {
        return "redirect:/admin/skills/" + siteSettings.activeIdentity().getAssetKey();
    }

    @GetMapping("/{identity}")
    public String page(@PathVariable IdentityType identity, Model model) {
        model.addAttribute("identity", identity);
        model.addAttribute("identities", IdentityType.values());
        model.addAttribute("categories", skills.categories(identity));
        model.addAttribute("evidenceLevels", EvidenceLevel.values());
        if (!model.containsAttribute("categoryForm")) {
            model.addAttribute("categoryForm", new SkillCategoryForm());
        }
        return "admin/skills";
    }

    @PostMapping("/{identity}/categories")
    public String createCategory(@PathVariable IdentityType identity,
                                 @Valid @ModelAttribute("categoryForm") SkillCategoryForm form, BindingResult binding,
                                 RedirectAttributes redirect) {
        requireValid(binding);
        skills.createCategory(identity, form);
        redirect.addFlashAttribute("successMessage", "Category added.");
        return back(identity);
    }

    @PostMapping("/{identity}/categories/{id}")
    public String updateCategory(@PathVariable IdentityType identity, @PathVariable long id,
                                 @Valid @ModelAttribute SkillCategoryForm form, BindingResult binding,
                                 RedirectAttributes redirect) {
        requireValid(binding);
        skills.updateCategory(identity, id, form);
        redirect.addFlashAttribute("successMessage", "Category saved.");
        return back(identity);
    }

    @PostMapping("/{identity}/categories/{id}/delete")
    public String deleteCategory(@PathVariable IdentityType identity, @PathVariable long id,
                                 RedirectAttributes redirect) {
        skills.deleteCategory(identity, id);
        redirect.addFlashAttribute("successMessage", "Category and its competencies deleted.");
        return back(identity);
    }

    @PostMapping("/{identity}/categories/{id}/skills")
    public String addSkill(@PathVariable IdentityType identity, @PathVariable long id,
                           @Valid @ModelAttribute SkillForm form, BindingResult binding, RedirectAttributes redirect) {
        requireValid(binding);
        skills.addSkill(identity, id, form);
        redirect.addFlashAttribute("successMessage", "Competency added.");
        return back(identity);
    }

    @PostMapping("/{identity}/categories/{id}/skills/{skillId}")
    public String updateSkill(@PathVariable IdentityType identity, @PathVariable long id, @PathVariable long skillId,
                              @Valid @ModelAttribute SkillForm form, BindingResult binding, RedirectAttributes redirect) {
        requireValid(binding);
        skills.updateSkill(identity, id, skillId, form);
        redirect.addFlashAttribute("successMessage", "Competency saved.");
        return back(identity);
    }

    @PostMapping("/{identity}/categories/{id}/skills/{skillId}/delete")
    public String deleteSkill(@PathVariable IdentityType identity, @PathVariable long id, @PathVariable long skillId,
                              RedirectAttributes redirect) {
        skills.deleteSkill(identity, id, skillId);
        redirect.addFlashAttribute("successMessage", "Competency deleted.");
        return back(identity);
    }

    private static void requireValid(BindingResult binding) {
        if (binding.hasErrors()) {
            var error = binding.getFieldError();
            String detail = error == null ? "Check the values entered."
                    : error.getField() + ": " + error.getDefaultMessage();
            throw new BusinessRuleException("Not saved. " + detail);
        }
    }

    private static String back(IdentityType identity) {
        return "redirect:/admin/skills/" + identity.getAssetKey();
    }
}
