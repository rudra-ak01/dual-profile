package dev.rudra.portfolio.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "skill_categories")
public class SkillCategory extends AuditableEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_type", nullable = false, length = 32, updatable = false)
    private IdentityType identityType;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 400)
    private String description;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @OneToMany(mappedBy = "category", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC, name ASC")
    private List<TechnicalSkill> skills = new ArrayList<>();

    protected SkillCategory() {
    }

    public SkillCategory(IdentityType identityType) {
        this.identityType = identityType;
    }

    public IdentityType getIdentityType() { return identityType; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }

    public void setDescription(String description) { this.description = description; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }

    public List<TechnicalSkill> getSkills() { return skills; }
}
