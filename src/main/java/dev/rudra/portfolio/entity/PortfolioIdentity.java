package dev.rudra.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "portfolio_identities")
public class PortfolioIdentity extends AuditableEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_type", nullable = false, unique = true, length = 32, updatable = false)
    private IdentityType identityType;

    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;

    @Column(nullable = false, length = 500)
    private String description;

    protected PortfolioIdentity() {
    }

    public IdentityType getIdentityType() {
        return identityType;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    /** Marks the identity as touched so "last updated" reflects content edits. */
    public void touch() {
        onUpdate();
    }
}
