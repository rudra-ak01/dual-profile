package dev.rudra.portfolio.dto.view;

import java.util.List;

/** A group of competencies in the technical profile. */
public record SkillCategoryView(String name, String description, List<SkillView> skills) {
}
