package dev.rudra.portfolio.dto.admin;

import dev.rudra.portfolio.entity.SkillCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SkillCategoryForm {

    @NotBlank
    @Size(max = 100)
    private String name;

    @Size(max = 400)
    private String description;

    @Min(0)
    @Max(9999)
    private int displayOrder;

    public static SkillCategoryForm from(SkillCategory c) {
        SkillCategoryForm f = new SkillCategoryForm();
        f.name = c.getName();
        f.description = c.getDescription();
        f.displayOrder = c.getDisplayOrder();
        return f;
    }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }

    public void setDescription(String description) { this.description = description; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
