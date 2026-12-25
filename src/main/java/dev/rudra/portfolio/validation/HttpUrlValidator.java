package dev.rudra.portfolio.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

public class HttpUrlValidator implements ConstraintValidator<HttpUrl, String> {

    private boolean httpsOnly;

    @Override
    public void initialize(HttpUrl annotation) {
        this.httpsOnly = annotation.httpsOnly();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return isSafeHttpUrl(value.trim(), httpsOnly);
    }

    public static boolean isSafeHttpUrl(String value, boolean httpsOnly) {
        if (value.length() > 500 || value.chars().anyMatch(c -> c < 0x20 || c == ' ' || c == '"' || c == '<' || c == '>')) {
            return false;
        }
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            boolean schemeOk = httpsOnly ? scheme.equals("https") : (scheme.equals("http") || scheme.equals("https"));
            return schemeOk && uri.getHost() != null && !uri.getHost().isBlank() && uri.getUserInfo() == null;
        } catch (URISyntaxException ex) {
            return false;
        }
    }
}
