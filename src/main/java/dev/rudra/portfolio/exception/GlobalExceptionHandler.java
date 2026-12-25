package dev.rudra.portfolio.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

import java.net.URI;
import java.util.Map;

/**
 * Global handling for errors raised outside any controller (e.g. an oversize
 * multipart body rejected before a handler is selected).
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object uploadTooLarge(HttpServletRequest request, RedirectAttributes redirect) {
        if (request.getRequestURI().startsWith(request.getContextPath() + "/admin")) {
            redirect.addFlashAttribute("errorMessage", "That file is larger than the 5 MB upload limit.");
            return new RedirectView(AdminRedirects.backTo(request), true);
        }
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of("error", "payload too large"));
    }

    /** Builds a same-site admin redirect from the Referer, never an external URL. */
    public static final class AdminRedirects {
        private AdminRedirects() {
        }

        public static String backTo(HttpServletRequest request) {
            String referer = request.getHeader("Referer");
            if (referer != null) {
                try {
                    URI uri = URI.create(referer);
                    String path = uri.getRawPath();
                    String sameHost = request.getServerName();
                    if (path != null && path.startsWith("/admin") && !path.startsWith("//")
                            && (uri.getHost() == null || uri.getHost().equalsIgnoreCase(sameHost))) {
                        return path + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
                    }
                } catch (IllegalArgumentException ignored) {
                    // fall through
                }
            }
            return "/admin";
        }
    }
}
