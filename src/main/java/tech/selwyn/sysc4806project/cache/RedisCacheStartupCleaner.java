package tech.selwyn.sysc4806project.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cache.Cache;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.stereotype.Component;

/**
 * Clears the book caches in Redis when the app starts.
 *
 * H2 is in-memory, so every restart re-seeds the books with their original stock.
 * Redis keeps its entries across restarts, and seed books now have fixed ids.
 */
@Component
@Profile("redis")
public class RedisCacheStartupCleaner {
    private static final Logger log = LoggerFactory.getLogger(RedisCacheStartupCleaner.class);

    private final RedisCacheManager redisCacheManager;

    public RedisCacheStartupCleaner(RedisCacheManager redisCacheManager) {
        this.redisCacheManager = redisCacheManager;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void clearBookCaches() {
        try {
            clear(CacheNames.BOOK_DETAILS);
            clear(CacheNames.BOOKS);
            log.info("[CACHE] Cleared Redis caches '{}' and '{}' on startup",
                    CacheNames.BOOK_DETAILS, CacheNames.BOOKS);
        } catch (RuntimeException e) {

            log.warn("Could not clear Redis caches on startup", e);
        }
    }

    private void clear(String name) {
        Cache cache = redisCacheManager.getCache(name);
        if (cache != null) {
            cache.clear();
        }
    }
}
