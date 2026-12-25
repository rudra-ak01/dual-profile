package dev.rudra.portfolio.design;

/** Maximum content width. */
public enum LayoutWidth implements DesignToken {
    NARROW("narrow", "Narrow (reading focused)"),
    STANDARD("standard", "Standard"),
    WIDE("wide", "Wide");

    private final String key;
    private final String label;

    LayoutWidth(String key, String label) {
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
