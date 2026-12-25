package dev.rudra.portfolio.dto.view;


/** A publicly servable image. */
public record ImageView(String url, String alt, Integer width, Integer height, String caption) {
}
