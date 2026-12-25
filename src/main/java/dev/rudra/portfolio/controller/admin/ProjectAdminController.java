package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.dto.admin.ProjectForm;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.entity.Project;
import dev.rudra.portfolio.security.CurrentAdmin;
import dev.rudra.portfolio.service.ProjectService;
import dev.rudra.portfolio.service.SiteSettingsService;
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

@Controller
@RequestMapping("/admin/projects")
public class ProjectAdminController {

    private final ProjectService projects;
    private final SiteSettingsService siteSettings;

    public ProjectAdminController(ProjectService projects, SiteSettingsService siteSettings) {
        this.projects = projects;
        this.siteSettings = siteSettings;
    }

    @GetMapping
    public String index() {
        return "redirect:/admin/projects/" + siteSettings.activeIdentity().getAssetKey();
    }

    @GetMapping("/{identity}")
    public String list(@PathVariable IdentityType identity, Model model) {
        model.addAttribute("identity", identity);
        model.addAttribute("identities", IdentityType.values());
        model.addAttribute("projects", projects.list(identity));
        return "admin/projects/list";
    }

    @GetMapping("/{identity}/new")
    public String newForm(@PathVariable IdentityType identity, Model model) {
        if (!model.containsAttribute("projectForm")) {
            model.addAttribute("projectForm", new ProjectForm());
        }
        model.addAttribute("identity", identity);
        return "admin/projects/form";
    }

    @PostMapping("/{identity}/new")
    public String create(@PathVariable IdentityType identity, @Valid @ModelAttribute("projectForm") ProjectForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("identity", identity);
            return "admin/projects/form";
        }
        Project project = projects.create(identity, form);
        redirect.addFlashAttribute("successMessage", "Project created. Add images below, and publish it when it is ready.");
        return "redirect:/admin/projects/" + identity.getAssetKey() + "/" + project.getId();
    }

    @GetMapping("/{identity}/{id}")
    public String edit(@PathVariable IdentityType identity, @PathVariable long id, Model model) {
        Project project = projects.get(identity, id);
        if (!model.containsAttribute("projectForm")) {
            model.addAttribute("projectForm", ProjectForm.from(project));
        }
        model.addAttribute("identity", identity);
        model.addAttribute("project", project);
        return "admin/projects/form";
    }

    @PostMapping("/{identity}/{id}")
    public String update(@PathVariable IdentityType identity, @PathVariable long id,
                         @Valid @ModelAttribute("projectForm") ProjectForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("identity", identity);
            model.addAttribute("project", projects.get(identity, id));
            return "admin/projects/form";
        }
        projects.update(identity, id, form);
        redirect.addFlashAttribute("successMessage", "Project saved.");
        return "redirect:/admin/projects/" + identity.getAssetKey() + "/" + id;
    }

    @PostMapping("/{identity}/{id}/delete")
    public String delete(@PathVariable IdentityType identity, @PathVariable long id, RedirectAttributes redirect) {
        projects.delete(identity, id);
        redirect.addFlashAttribute("successMessage", "Project and its images deleted.");
        return "redirect:/admin/projects/" + identity.getAssetKey();
    }

    @PostMapping("/{identity}/{id}/images")
    public String addImage(@PathVariable IdentityType identity, @PathVariable long id,
                           @RequestParam("file") MultipartFile file, @RequestParam("altText") String altText,
                           @RequestParam(value = "caption", required = false) String caption,
                           RedirectAttributes redirect) {
        projects.addImage(identity, id, file, altText, caption, CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage", "Image added.");
        return "redirect:/admin/projects/" + identity.getAssetKey() + "/" + id + "#images";
    }

    @PostMapping("/{identity}/{id}/images/{imageId}/replace")
    public String replaceImage(@PathVariable IdentityType identity, @PathVariable long id, @PathVariable long imageId,
                               @RequestParam("file") MultipartFile file, RedirectAttributes redirect) {
        projects.replaceImage(identity, id, imageId, file, CurrentAdmin.username());
        redirect.addFlashAttribute("successMessage", "Image replaced.");
        return "redirect:/admin/projects/" + identity.getAssetKey() + "/" + id + "#images";
    }

    @PostMapping("/{identity}/{id}/images/{imageId}")
    public String updateImage(@PathVariable IdentityType identity, @PathVariable long id, @PathVariable long imageId,
                              @RequestParam("altText") String altText,
                              @RequestParam(value = "caption", required = false) String caption,
                              @RequestParam(value = "displayOrder", defaultValue = "0") int displayOrder,
                              RedirectAttributes redirect) {
        projects.updateImageText(identity, id, imageId, altText, caption, displayOrder);
        redirect.addFlashAttribute("successMessage", "Image details saved.");
        return "redirect:/admin/projects/" + identity.getAssetKey() + "/" + id + "#images";
    }

    @PostMapping("/{identity}/{id}/images/{imageId}/delete")
    public String deleteImage(@PathVariable IdentityType identity, @PathVariable long id, @PathVariable long imageId,
                              RedirectAttributes redirect) {
        projects.deleteImage(identity, id, imageId);
        redirect.addFlashAttribute("successMessage", "Image deleted.");
        return "redirect:/admin/projects/" + identity.getAssetKey() + "/" + id + "#images";
    }
}
