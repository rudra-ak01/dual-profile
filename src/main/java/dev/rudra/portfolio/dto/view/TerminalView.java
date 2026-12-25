package dev.rudra.portfolio.dto.view;


/** Presentation settings for the hero terminal. */
public record TerminalView(String promptUser, String promptHost, String welcomeMessage, boolean animateWelcome) {
}
