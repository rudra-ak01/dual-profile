package dev.rudra.portfolio.design;

/**
 * A predefined, validated design option. The {@link #getKey()} value is
 * written into a {@code data-*} attribute and matched by CSS selectors; no
 * free-form CSS or HTML ever flows from configuration into the page.
 */
public interface DesignToken {
    String getKey();

    String getLabel();
}
