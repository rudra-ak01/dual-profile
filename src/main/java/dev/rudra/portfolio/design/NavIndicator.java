package dev.rudra.portfolio.design;

/** Active page indicator in the navigation. */
public enum NavIndicator implements DesignToken {
    UNDERLINE("underline", "Underline"),
    DOT("dot", "Dot"),
    BAR("bar", "Side bar");

    private final String key;
    private final String label;

    NavIndicator(String key, String label) {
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
