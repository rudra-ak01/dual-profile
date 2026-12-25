package dev.rudra.portfolio.controller.admin;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Template helper ({@code ${@fmt.utc(x)}}) for consistent UTC timestamps in the admin UI. */
@Component("fmt")
public class AdminFormat {

    private static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", Locale.ENGLISH)
            .withZone(ZoneOffset.UTC);

    public String utc(Instant instant) {
        return instant == null ? "—" : UTC.format(instant) + " UTC";
    }
}
