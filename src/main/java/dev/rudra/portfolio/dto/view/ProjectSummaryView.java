package dev.rudra.portfolio.dto.view;

import java.util.List;

/** A published project as listed on the work page. */
public record ProjectSummaryView(String slug, String title, String summary, List<String> technologies, String repositoryUrl, String liveUrl, boolean featured, String path, ImageView cover) {
}
