package dev.rudra.portfolio.controller.portfolio;

import dev.rudra.portfolio.dto.view.ProjectDetailView;
import dev.rudra.portfolio.entity.IdentityType;

import java.util.ArrayList;
import java.util.List;

/**
 * One populated section of a case study. Headings differ per identity (the
 * security design frames the same fields as context, approach and findings);
 * empty sections are dropped so nothing is padded out.
 */
public record CaseSection(String anchor, String title, List<String> paragraphs) {

    public static List<CaseSection> of(ProjectDetailView p, IdentityType identity) {
        boolean java = identity == IdentityType.JAVA_BACKEND;
        List<CaseSection> sections = new ArrayList<>();
        add(sections, "problem", java ? "The problem" : "Context", p.problemStatement());
        add(sections, "motivation", java ? "Why I built it" : "Motivation", p.motivation());
        add(sections, "architecture", java ? "Architecture" : "Approach & architecture", p.architecture());
        add(sections, "implementation", java ? "Implementation" : "Implementation notes", p.implementationDetails());
        add(sections, "challenges", java ? "Challenges" : "Challenges & risks", p.challenges());
        add(sections, "decisions", java ? "Engineering decisions" : "Design decisions", p.engineeringDecisions());
        add(sections, "outcomes", java ? "Outcomes" : "Outcome", p.outcomes());
        return sections;
    }

    private static void add(List<CaseSection> list, String anchor, String title, List<String> paragraphs) {
        if (paragraphs != null && !paragraphs.isEmpty()) {
            list.add(new CaseSection(anchor, title, paragraphs));
        }
    }
}
