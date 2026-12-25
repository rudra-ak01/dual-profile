package dev.rudra.portfolio.entity;

public enum SocialPlatform {
    GITHUB("GitHub"),
    LINKEDIN("LinkedIn"),
    WEBSITE("Website"),
    OTHER("Other");

    private final String label;

    SocialPlatform(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
