package dev.rudra.portfolio.dto.view;

import java.util.List;

/** A published employment record as presented for one identity. */
public record ExperienceView(String organization, String position, String employmentType, String location, String period, String startIso, String endIso, boolean current, List<String> summary, String highlight, List<String> responsibilities, List<String> accomplishments) {
}
