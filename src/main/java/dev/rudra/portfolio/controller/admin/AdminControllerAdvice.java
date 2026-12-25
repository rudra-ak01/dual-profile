package dev.rudra.portfolio.controller.admin;

import dev.rudra.portfolio.exception.BusinessRuleException;
import dev.rudra.portfolio.exception.GlobalExceptionHandler;
import dev.rudra.portfolio.exception.NotFoundException;
import dev.rudra.portfolio.security.CurrentAdmin;
import dev.rudra.portfolio.service.ContactService;
import dev.rudra.portfolio.service.SiteSettingsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

/** Shared model attributes and friendly error handling for every admin controller. */
@ControllerAdvice(basePackageClasses = AdminControllerAdvice.class)
public class AdminControllerAdvice {

    private final SiteSettingsService siteSettings;
    private final ContactService contact;

    public AdminControllerAdvice(SiteSettingsService siteSettings, ContactService contact) {
        this.siteSettings = siteSettings;
        this.contact = contact;
    }

    @ModelAttribute
    public void sharedModel(Model model, HttpServletRequest request) {
        if (CurrentAdmin.isAdmin()) {
            model.addAttribute("adminName", CurrentAdmin.username());
            model.addAttribute("activeIdentity", siteSettings.activeIdentity());
            model.addAttribute("unreadMessages", contact.unreadCount());
        }
        model.addAttribute("requestPath", request.getRequestURI());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public RedirectView businessRule(BusinessRuleException ex, HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", ex.getMessage());
        return new RedirectView(GlobalExceptionHandler.AdminRedirects.backTo(request), true);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public RedirectView optimisticLock(HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage",
                "This record was changed in another tab or session. Reload it and apply your edit again.");
        return new RedirectView(GlobalExceptionHandler.AdminRedirects.backTo(request), true);
    }

    @ExceptionHandler(NotFoundException.class)
    public RedirectView notFound(NotFoundException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", ex.getMessage());
        return new RedirectView("/admin", true);
    }
}
