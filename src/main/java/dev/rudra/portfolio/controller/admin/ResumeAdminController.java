package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.controller.portfolio.ResumeController;
import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.service.ResumeAudit;
import dev.rudra.portfolio.service.ResumeService;
import dev.rudra.portfolio.service.SiteSettingsService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Arrays;

/** Résumé review: the red-flag check and a download for each identity, published or not. */
@Controller
@RequestMapping("/admin/resume")
public class ResumeAdminController {

    private final ResumeAudit audit;
    private final ResumeService resumes;
    private final SiteSettingsService siteSettings;

    public ResumeAdminController(ResumeAudit audit, ResumeService resumes, SiteSettingsService siteSettings) {
        this.audit = audit;
        this.resumes = resumes;
        this.siteSettings = siteSettings;
    }

    @GetMapping
    public String overview(Model model) {
        model.addAttribute("reports", Arrays.stream(IdentityType.values()).map(audit::review).toList());
        model.addAttribute("activeIdentity", siteSettings.activeIdentity());
        model.addAttribute("resumeEnabled", siteSettings.get().isResumeEnabled());
        model.addAttribute("fileName", resumes.fileName());
        return "admin/resume";
    }

    @GetMapping("/{identity}.pdf")
    @ResponseBody
    public ResponseEntity<byte[]> download(@PathVariable IdentityType identity) {
        String name = resumes.fileName().replace("Resume.pdf", "Resume-" + identity.getAssetKey() + ".pdf");
        return ResumeController.pdfResponse(resumes.pdf(identity), name, true);
    }
}
