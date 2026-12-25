package dev.rudra.portfolio.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Rejects sign-in attempts from addresses that exceeded the failure budget. */
@Component
public class LoginThrottleFilter extends OncePerRequestFilter {

    private final LoginAttemptService loginAttempts;

    public LoginThrottleFilter(LoginAttemptService loginAttempts) {
        this.loginAttempts = loginAttempts;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !("POST".equals(request.getMethod()) && "/admin/login".equals(path));
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
            @NonNull FilterChain chain)
            throws ServletException, IOException {
        if (loginAttempts.isAddressBlocked(request.getRemoteAddr())) {
            response.sendRedirect(request.getContextPath() + "/admin/login?blocked");
            return;
        }
        chain.doFilter(request, response);
    }
}
