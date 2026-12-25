package dev.rudra.portfolio.exception;

/**
 * A request that is well-formed but not allowed in the current state, e.g.
 * publishing the identity that is already live, a stale edit, or an invalid
 * upload. The message is safe to show to the administrator.
 */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
