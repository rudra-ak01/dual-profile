package dev.rudra.portfolio.dto.view;

import java.util.List;

/** Personal narrative for the About page and the terminal 'about' command. */
public record AboutView(String introduction, List<String> biography, List<String> interests, List<String> learningJourney, ImageView portrait) {
}
