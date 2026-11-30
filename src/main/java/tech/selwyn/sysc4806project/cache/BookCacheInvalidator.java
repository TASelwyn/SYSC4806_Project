package tech.selwyn.sysc4806project.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

/**
 * Removes a book from the cache after its stock change is committed.
 * It evicts the book's own entry and clears the catalogue list, which also holds the book.
 *
 * BookRepository.decrementStock already evicts the same entries with @CacheEvict, but
 * that runs before the checkout transaction commits. In that gap another request can
 * read the old, still-committed stock and put it back into the cache. This second
 * eviction runs after the commit and removes anything cached in that gap.
 * If the transaction rolls back, nothing changed in the database, so nothing is evicted.
 *
 * Evictions go through the main cache manager, so they reach every cache layer it has.
 */
@Component
public class BookCacheInvalidator {
    private static final Logger log = LoggerFactory.getLogger(BookCacheInvalidator.class);

    private final CacheManager cacheManager;

    public BookCacheInvalidator(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    public void evictBook(UUID bookId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evictNow(bookId);
                }
            });
        } else {
            evictNow(bookId);
        }
    }

    private void evictNow(UUID bookId) {
        try {
            Cache details = cacheManager.getCache(CacheNames.BOOK_DETAILS);
            if (details != null) {
                details.evict(bookId);
            }
            Cache catalogue = cacheManager.getCache(CacheNames.BOOKS);
            if (catalogue != null) {
                catalogue.clear();
            }
        } catch (RuntimeException e) {
            // The order is already committed, so don't fail the request .
            // Stale entries expire on their own when their TTL runs out.
            log.warn("Could not evict book {} from the cache", bookId, e);
        }
    }
}
