package dev.rudra.portfolio.exception;

public class StaleEditException extends BusinessRuleException {
    public StaleEditException() {
        super("This record was changed in another tab or session. Reload it and apply your edit again.");
    }
}
