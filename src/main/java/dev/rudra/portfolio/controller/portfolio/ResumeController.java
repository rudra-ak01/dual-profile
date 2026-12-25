package dev.rudra.portfolio.controller.portfolio;

import dev.rudra.portfolio.service.IdentityResolver;
import dev.rudra.portfolio.service.RenderContext;
import dev.rudra.portfolio.service.ResumeService;
import dev.rudra.portfolio.service.SiteSettingsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Public résumé download: a PDF built from the published identity's content
 * (or the previewed identity, for an administrator in preview).
 */
@RestController
public class ResumeController {

    private final IdentityResolver resolver;
    private final ResumeService resumes;
    private final SiteSettingsService siteSettings;

    public ResumeController(IdentityResolver resolver, ResumeService resumes, SiteSettingsService siteSettings) {
        this.resolver = resolver;
        this.resumes = resumes;
        this.siteSettings = siteSettings;
    }

    @GetMapping("/resume.pdf")
    public ResponseEntity<byte[]> download(HttpServletRequest request) {
        RenderContext ctx = resolver.resolve(request);
        if (!siteSettings.get().isResumeEnabled() && !ctx.preview()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return pdfResponse(resumes.pdf(ctx.identity()), resumes.fileName(), ctx.preview());
    }

    /** Shared by the admin download. The résumé carries contact details, so search engines must not index it. */
    public static ResponseEntity<byte[]> pdfResponse(byte[] pdf, String fileName, boolean noStore) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.length)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, noStore ? "no-store" : "no-cache")
                .header("X-Robots-Tag", "noindex, nofollow")
                .body(pdf);
    }
}
