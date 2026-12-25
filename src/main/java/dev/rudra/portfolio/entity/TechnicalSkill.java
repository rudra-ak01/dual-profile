package dev.rudra.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "technical_skills")
public class TechnicalSkill extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private SkillCategory category;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "context_note", length = 300)
    private String contextNote;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_level", nullable = false, length = 20)
    private EvidenceLevel evidenceLevel;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected TechnicalSkill() {
    }

    public TechnicalSkill(SkillCategory category) {
        this.category = category;
    }

    public SkillCategory getCategory() { return category; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getContextNote() { return contextNote; }

    public void setContextNote(String contextNote) { this.contextNote = contextNote; }

    public EvidenceLevel getEvidenceLevel() { return evidenceLevel; }

    public void setEvidenceLevel(EvidenceLevel evidenceLevel) { this.evidenceLevel = evidenceLevel; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
