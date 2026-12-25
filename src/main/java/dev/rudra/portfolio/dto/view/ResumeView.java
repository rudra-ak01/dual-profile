package dev.rudra.portfolio.dto.view;

import java.util.List;

/**
 * Everything the résumé template prints, already cleaned for the PDF: one
 * identity's published content in reverse-chronological, ATS-friendly order.
 */
public record ResumeView(String fullName, String headline, List<Contact> contacts, String summary,
                         List<SkillLine> skills, List<Role> experience, List<ProjectItem> projects,
                         List<EducationItem> education, String documentTitle, String keywords) {

    /** A contact detail; {@code href} is null for plain text such as the location. */
    public record Contact(String kind, String text, String href) {
    }

    /** "Category: skill, skill, skill". */
    public record SkillLine(String category, String skills) {
    }

    /** {@code place} is "Location · Employment type"; {@code period} is printed right-aligned. */
    public record Role(String position, String organization, String period, String place, List<String> bullets) {
    }

    public record ProjectItem(String title, String linkText, String linkHref, String technologies,
                              List<String> bullets) {
    }

    public record EducationItem(String qualification, String institution, String period, List<String> details) {
    }
}
