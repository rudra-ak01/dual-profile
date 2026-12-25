package dev.rudra.portfolio.dto.view;

import java.time.Instant;
import java.util.List;

/** Full case study of a published project. */
public record ProjectDetailView(String slug, String title, String summary, List<String> problemStatement, List<String> motivation, List<String> architecture, List<String> implementationDetails, List<String> challenges, List<String> engineeringDecisions, List<String> outcomes, List<String> technologies, String repositoryUrl, String liveUrl, List<ImageView> images, Instant updatedAt) {
}
