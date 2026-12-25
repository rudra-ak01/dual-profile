package dev.rudra.portfolio.dto.view;

import java.util.List;

/** Administrator-approved public contact information. */
public record ContactView(String publicEmail, String location, List<String> note, List<String> intro, boolean formEnabled, List<SocialProfileView> profiles) {
}
