package dev.rudra.portfolio.entity;

public enum PublicationAction {
    PUBLISH("Published identity"),
    RESTORE("Restored identity"),
    DESIGN_PUBLISH("Published design"),
    DESIGN_ROLLBACK("Rolled back design");

    private final String label;

    PublicationAction(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
