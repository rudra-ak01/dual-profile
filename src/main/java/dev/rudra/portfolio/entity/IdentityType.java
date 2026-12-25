package dev.rudra.portfolio.entity;

import java.util.Locale;
import java.util.Optional;

/**
 * The two administrator-controlled professional identities.
 * Template directories and asset keys are fixed here in code and are never
 * read from the database, so no stored value can point the renderer at an
 * arbitrary template.
 */
public enum IdentityType {

    JAVA_BACKEND("Java Backend Developer", "design-java", "java"),
    CYBERSECURITY("Cybersecurity Enthusiast", "design-cybersecurity", "cybersecurity");

    private final String label;
    private final String templateDirectory;
    private final String assetKey;

    IdentityType(String label, String templateDirectory, String assetKey) {
        this.label = label;
        this.templateDirectory = templateDirectory;
        this.assetKey = assetKey;
    }

    public String getLabel() {
        return label;
    }

    public String getAssetKey() {
        return assetKey;
    }

    /** Resolves a page of this identity's design, e.g. {@code design-java/home}. */
    public String view(String page) {
        return templateDirectory + "/" + page;
    }

    public static Optional<IdentityType> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(IdentityType.valueOf(value.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
