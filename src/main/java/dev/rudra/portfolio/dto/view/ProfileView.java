package dev.rudra.portfolio.dto.view;

/**
 * Shared identity-neutral profile basics plus the rendered identity's role title.
 * {@code leadingName}/{@code finalName} let designs set the family name on its own line.
 */
public record ProfileView(String fullName, String shortName, String initials, String roleTitle,
                          String leadingName, String finalName) {
}
