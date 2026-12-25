package dev.rudra.portfolio.design;

/** How portrait and project images are presented. */
public enum ImageTreatment implements DesignToken {
    NATURAL("natural", "Natural colour"),
    MONOCHROME("monochrome", "Monochrome"),
    WARM("warm", "Warm tint");

    private final String key;
    private final String label;

    ImageTreatment(String key, String label) {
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
