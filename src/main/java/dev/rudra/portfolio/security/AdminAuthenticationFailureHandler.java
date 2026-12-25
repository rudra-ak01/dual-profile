package dev.rudra.portfolio.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Sends every failure to the same generic error page so the response does not
 * reveal whether a username exists or is locked.
 */
@Component
public class AdminAuthenticationFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    public AdminAuthenticationFailureHandler() {
        super("/admin/login?error");
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {
        super.onAuthenticationFailure(request, response, exception);
    }
}
