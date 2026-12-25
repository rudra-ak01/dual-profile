package dev.rudra.portfolio.controller.portfolio;

import dev.rudra.portfolio.entity.IdentityType;

import java.util.List;

/** Public navigation entry. Both identities share the same URLs; only labels differ. */
public record NavItem(String key, String label, String path) {

    public static List<NavItem> forIdentity(IdentityType identity) {
        String workLabel = identity == IdentityType.CYBERSECURITY ? "Security Work" : "Work";
        return List.of(
                new NavItem("home", "Home", "/"),
                new NavItem("about", "About", "/about"),
                new NavItem("experience", "Experience", "/experience"),
                new NavItem("work", workLabel, "/work"),
                new NavItem("technical-profile", "Technical Profile", "/technical-profile"),
                new NavItem("education", "Education", "/education"),
                new NavItem("contact", "Contact", "/contact"));
    }
}
