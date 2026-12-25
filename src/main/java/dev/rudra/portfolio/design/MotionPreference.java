package dev.rudra.portfolio.design;

/** Animation level. Visitors' prefers-reduced-motion always wins. */
public enum MotionPreference implements DesignToken {
    FULL("full", "Full (still restrained)"),
    SUBTLE("subtle", "Subtle"),
    NONE("none", "No animation");

    private final String key;
    private final String label;

    MotionPreference(String key, String label) {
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
