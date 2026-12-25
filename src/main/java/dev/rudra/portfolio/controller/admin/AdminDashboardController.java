package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.repository.EducationRepository;
import dev.rudra.portfolio.repository.ExperienceRepository;
import dev.rudra.portfolio.repository.ProjectRepository;
import dev.rudra.portfolio.security.CurrentAdmin;
import dev.rudra.portfolio.service.ContactService;
import dev.rudra.portfolio.service.IdentityPublicationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.EnumMap;
import java.util.Map;

@Controller
public class AdminDashboardController {

    private final IdentityPublicationService publication;
    private final ContactService contact;
    private final ProjectRepository projects;
    private final ExperienceRepository experiences;
    private final EducationRepository education;

    public AdminDashboardController(IdentityPublicationService publication, ContactService contact,
                                    ProjectRepository projects, ExperienceRepository experiences,
                                    EducationRepository education) {
        this.publication = publication;
        this.contact = contact;
        this.projects = projects;
        this.experiences = experiences;
        this.education = education;
    }

    @GetMapping("/admin/login")
    public String login() {
        return CurrentAdmin.isAdmin() ? "redirect:/admin" : "admin/login";
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        Map<IdentityType, Long> projectCounts = new EnumMap<>(IdentityType.class);
        for (IdentityType type : IdentityType.values()) {
            projectCounts.put(type, projects.countByIdentityType(type));
        }
        model.addAttribute("cards", publication.overview());
        model.addAttribute("projectCounts", projectCounts);
        model.addAttribute("experienceCount", experiences.count());
        model.addAttribute("educationCount", education.count());
        model.addAttribute("latestMessages", contact.latest());
        model.addAttribute("recentHistory", publication.history(0, 5).getContent());
        return "admin/dashboard";
    }
}
