package dev.rudra.portfolio.validation;

import java.util.Optional;

/** Minimum password rules for administrator accounts. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 72; // BCrypt only uses the first 72 bytes

    private PasswordPolicy() {
    }

    /** @return a human-readable problem, or empty when the password is acceptable */
    public static Optional<String> check(String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            return Optional.of("must be at least " + MIN_LENGTH + " characters");
        }
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_LENGTH) {
            return Optional.of("must be at most " + MAX_LENGTH + " bytes");
        }
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        boolean other = password.chars().anyMatch(c -> !Character.isLetterOrDigit(c));
        if (!(letter && (digit || other))) {
            return Optional.of("must mix letters with digits or symbols");
        }
        return Optional.empty();
    }
}
