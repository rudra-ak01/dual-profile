package dev.rudra.portfolio.dto.view;


/** Entry point for the terminal: who this portfolio belongs to. */
public record PortfolioSummaryView(String name, String role, String introduction, TerminalView terminal) {
}
