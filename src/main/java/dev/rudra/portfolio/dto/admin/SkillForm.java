package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.EvidenceLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SkillForm {

    @NotBlank
    @Size(max = 100)
    private String name;

    @Size(max = 300)
    private String contextNote;

    @NotNull(message = "Choose how this competency is supported")
    private EvidenceLevel evidenceLevel;

    @Min(0)
    @Max(9999)
    private int displayOrder;

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getContextNote() { return contextNote; }

    public void setContextNote(String contextNote) { this.contextNote = contextNote; }

    public EvidenceLevel getEvidenceLevel() { return evidenceLevel; }

    public void setEvidenceLevel(EvidenceLevel evidenceLevel) { this.evidenceLevel = evidenceLevel; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
