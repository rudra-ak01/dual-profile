package dev.rudra.portfolio.entity;

/**
 * How a competency is supported. Lets the technical profile clearly separate
 * practical experience from academic knowledge and personal learning.
 */
public enum EvidenceLevel {
    PRACTICAL("Practical experience", "practical"),
    ACADEMIC("Academic study", "academic"),
    LEARNING("Currently learning", "learning");

    private final String label;
    private final String key;

    EvidenceLevel(String label, String key) {
        this.label = label;
        this.key = key;
    }

    public String getLabel() {
        return label;
    }

    public String getKey() {
        return key;
    }
}
