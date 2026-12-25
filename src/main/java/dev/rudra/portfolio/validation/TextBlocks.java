package dev.rudra.portfolio.validation;

import java.util.Arrays;
import java.util.List;

/**
 * Turns administrator-entered plain text into paragraphs or list items.
 * Content is stored and rendered as text only (never as HTML), so templates
 * escape it and no markup can be injected.
 */
public final class TextBlocks {

    private TextBlocks() {
    }

    /** Splits on blank lines. */
    public static List<String> paragraphs(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.strip().split("\\R\\s*\\R"))
                .map(p -> p.strip().replaceAll("\\s*\\R\\s*", " "))
                .filter(p -> !p.isEmpty())
                .toList();
    }

    /** One item per line; leading bullet characters are removed. */
    public static List<String> lines(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split("\\R"))
                .map(line -> line.strip().replaceFirst("^[-*•]\\s*", ""))
                .filter(line -> !line.isEmpty())
                .toList();
    }

    /** Trims and converts blank input to {@code null} so empty fields stay "awaiting input". */
    public static String clean(String text) {
        if (text == null) {
            return null;
        }
        String stripped = text.strip().replace("\r\n", "\n");
        return stripped.isEmpty() ? null : stripped;
    }

    public static String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        int cut = text.lastIndexOf(' ', max - 1);
        return text.substring(0, cut > max / 2 ? cut : max - 1).strip() + "…";
    }
}
