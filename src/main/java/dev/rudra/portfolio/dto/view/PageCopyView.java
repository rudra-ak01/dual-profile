package dev.rudra.portfolio.dto.view;

import java.util.List;

/** Identity-specific page introductions and SEO copy. */
public record PageCopyView(List<String> experienceIntro, List<String> workIntro, List<String> technicalProfileIntro, List<String> educationIntro, List<String> contactIntro, String seoTitle, String seoDescription) {
}
