package dev.rudra.portfolio.service;

import dev.rudra.portfolio.entity.IdentityType;
import dev.rudra.portfolio.security.CurrentAdmin;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Administrator-only preview state, kept in the administrator's own HTTP
 * session. It never touches the database, so previewing cannot change what
 * anyone else sees. Preview is honoured only while the session holds an
 * authenticated ROLE_ADMIN principal.
 */
@Service
public class PreviewService {

    static final String IDENTITY_ATTRIBUTE = "portfolio.preview.identity";
    static final String DRAFT_DESIGN_ATTRIBUTE = "portfolio.preview.draftDesign";

    public record PreviewState(IdentityType identity, boolean draftDesign) {
    }

    public void start(HttpSession session, IdentityType identity, boolean draftDesign) {
        session.setAttribute(IDENTITY_ATTRIBUTE, identity.name());
        session.setAttribute(DRAFT_DESIGN_ATTRIBUTE, draftDesign);
    }

    public void cancel(HttpSession session) {
        session.removeAttribute(IDENTITY_ATTRIBUTE);
        session.removeAttribute(DRAFT_DESIGN_ATTRIBUTE);
    }

    public Optional<PreviewState> current(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !CurrentAdmin.isAdmin()) {
            return Optional.empty();
        }
        Object identity = session.getAttribute(IDENTITY_ATTRIBUTE);
        if (!(identity instanceof String name)) {
            return Optional.empty();
        }
        boolean draft = Boolean.TRUE.equals(session.getAttribute(DRAFT_DESIGN_ATTRIBUTE));
        return IdentityType.parse(name).map(type -> new PreviewState(type, draft));
    }
}
