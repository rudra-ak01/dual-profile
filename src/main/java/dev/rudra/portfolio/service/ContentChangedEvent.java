package dev.rudra.portfolio.service;

/** Published by administrative services whenever public-facing data changes. */
public record ContentChangedEvent(String area) {
}
