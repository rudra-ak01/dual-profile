package dev.rudra.portfolio.design;

/**
 * The single visual choice an administrator makes. A theme fixes the whole
 * design system — palette, typography, surfaces, glow — so colours and fonts
 * are never edited one by one. Three palettes are combined:
 * <ul>
 *   <li>Midnight Violet — the portfolio's own voice (hero, about, experience, navigation);</li>
 *   <li>Deep Navy &amp; Electric Blue — software engineering and backend content;</li>
 *   <li>Obsidian &amp; Emerald — cybersecurity content only, never the whole site.</li>
 * </ul>
 */
public enum SiteTheme implements DesignToken {
    SIGNATURE("signature",
            "Signature — Midnight Violet, with Electric Blue for engineering and Emerald for security (recommended)"),
    ENGINEERING("engineering",
            "Engineering — Deep Navy & Electric Blue leads, Emerald kept for security"),
    VIOLET("violet",
            "Midnight Violet only — one palette throughout");

    private final String key;
    private final String label;

    SiteTheme(String key, String label) {
        this.key = key;
        this.label = label;
    }

    @Override
    public String getKey() {
        return key;
    }

    @Override
    public String getLabel() {
        return label;
    }
}
