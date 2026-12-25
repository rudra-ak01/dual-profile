package dev.rudra.portfolio.design;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable, render-ready view of a design configuration. Templates use
 * {@link #getDataAttributes()} to set {@code data-*} attributes on the body;
 * every value is an enum key, so the page can never receive injected CSS.
 * Palette and typography come entirely from the {@link SiteTheme}.
 */
public record DesignTokens(
        SiteTheme theme,
        LayoutWidth layoutWidth,
        MotionPreference motion,
        NavIndicator navIndicator,
        boolean navSticky,
        boolean showPortrait,
        ImageTreatment imageTreatment,
        int versionNumber) {

    /**
     * One typographic system for every theme: Plus Jakarta Sans for display,
     * Inter for reading, JetBrains Mono for code and technical labels.
     */
    private static final String FONT_STYLESHEET_URL = "https://fonts.googleapis.com/css2?"
            + "family=Plus+Jakarta+Sans:wght@500;600;700;800"
            + "&family=Inter:wght@400;500;600"
            + "&family=JetBrains+Mono:wght@400;500;600"
            + "&display=swap";

    public Map<String, String> getDataAttributes() {
        Map<String, String> attrs = new LinkedHashMap<>();
        attrs.put("data-theme", theme.getKey());
        attrs.put("data-layout", layoutWidth.getKey());
        attrs.put("data-motion", motion.getKey());
        attrs.put("data-nav-indicator", navIndicator.getKey());
        attrs.put("data-nav-sticky", Boolean.toString(navSticky));
        attrs.put("data-image", imageTreatment.getKey());
        return attrs;
    }

    /** Google Fonts stylesheet URL — a fixed constant, never built from input. */
    public String getFontStylesheetUrl() {
        return FONT_STYLESHEET_URL;
    }
}
