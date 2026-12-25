package dev.rudra.portfolio.service;

import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Clears cached public portfolio data only after the change has committed, so
 * a concurrent visitor can never re-cache the pre-commit state.
 */
@Component
public class PublicCacheInvalidator {

    public static final String CACHE = "publicPortfolio";

    private final CacheManager cacheManager;

    public PublicCacheInvalidator(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onContentChanged(ContentChangedEvent event) {
        var cache = cacheManager.getCache(CACHE);
        if (cache != null) {
            cache.clear();
        }
    }
}
