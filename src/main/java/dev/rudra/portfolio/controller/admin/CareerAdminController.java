package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.dto.admin.EducationForm;
import dev.rudra.portfolio.dto.admin.ExperienceForm;
import dev.rudra.portfolio.service.CareerService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Shared, verified experience and education records. */
@Controller
public class CareerAdminController {

    private final CareerService career;

    public CareerAdminController(CareerService career) {
        this.career = career;
    }

    // ---------------- Experience ----------------

    @GetMapping("/admin/experience")
    public String experiences(Model model) {
        model.addAttribute("experiences", career.experiences());
        return "admin/experience/list";
    }

    @GetMapping("/admin/experience/new")
    public String newExperience(Model model) {
        if (!model.containsAttribute("experienceForm")) {
            model.addAttribute("experienceForm", new ExperienceForm());
        }
        return "admin/experience/form";
    }

    @PostMapping("/admin/experience/new")
    public String createExperience(@Valid @ModelAttribute("experienceForm") ExperienceForm form, BindingResult binding,
                                   RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            return "admin/experience/form";
        }
        career.createExperience(form);
        redirect.addFlashAttribute("successMessage", "Experience record added.");
        return "redirect:/admin/experience";
    }

    @GetMapping("/admin/experience/{id}")
    public String editExperience(@PathVariable long id, Model model) {
        if (!model.containsAttribute("experienceForm")) {
            model.addAttribute("experienceForm", ExperienceForm.from(career.experience(id)));
        }
        model.addAttribute("recordId", id);
        return "admin/experience/form";
    }

    @PostMapping("/admin/experience/{id}")
    public String updateExperience(@PathVariable long id, @Valid @ModelAttribute("experienceForm") ExperienceForm form,
                                   BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("recordId", id);
            return "admin/experience/form";
        }
        career.updateExperience(id, form);
        redirect.addFlashAttribute("successMessage", "Experience record saved.");
        return "redirect:/admin/experience";
    }

    @PostMapping("/admin/experience/{id}/delete")
    public String deleteExperience(@PathVariable long id, RedirectAttributes redirect) {
        career.deleteExperience(id);
        redirect.addFlashAttribute("successMessage", "Experience record deleted.");
        return "redirect:/admin/experience";
    }

    // ---------------- Education ----------------

    @GetMapping("/admin/education")
    public String education(Model model) {
        model.addAttribute("records", career.educationRecords());
        return "admin/education/list";
    }

    @GetMapping("/admin/education/new")
    public String newEducation(Model model) {
        if (!model.containsAttribute("educationForm")) {
            model.addAttribute("educationForm", new EducationForm());
        }
        return "admin/education/form";
    }

    @PostMapping("/admin/education/new")
    public String createEducation(@Valid @ModelAttribute("educationForm") EducationForm form, BindingResult binding,
                                  RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            return "admin/education/form";
        }
        career.createEducation(form);
        redirect.addFlashAttribute("successMessage", "Education record added.");
        return "redirect:/admin/education";
    }

    @GetMapping("/admin/education/{id}")
    public String editEducation(@PathVariable long id, Model model) {
        if (!model.containsAttribute("educationForm")) {
            model.addAttribute("educationForm", EducationForm.from(career.educationRecord(id)));
        }
        model.addAttribute("recordId", id);
        return "admin/education/form";
    }

    @PostMapping("/admin/education/{id}")
    public String updateEducation(@PathVariable long id, @Valid @ModelAttribute("educationForm") EducationForm form,
                                  BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("recordId", id);
            return "admin/education/form";
        }
        career.updateEducation(id, form);
        redirect.addFlashAttribute("successMessage", "Education record saved.");
        return "redirect:/admin/education";
    }

    @PostMapping("/admin/education/{id}/delete")
    public String deleteEducation(@PathVariable long id, RedirectAttributes redirect) {
        career.deleteEducation(id);
        redirect.addFlashAttribute("successMessage", "Education record deleted.");
        return "redirect:/admin/education";
    }
}
