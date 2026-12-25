package dev.rudra.portfolio.dto.view;

import java.util.List;

/** A published academic record. */
public record EducationView(String institution, String qualification, String fieldOfStudy, String location, String period, List<String> details) {
}
