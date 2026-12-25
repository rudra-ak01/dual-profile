package dev.rudra.portfolio.dto.view;


/** One competency with how it is supported (practical, academic, learning). */
public record SkillView(String name, String evidence, String evidenceKey, String note) {
}
