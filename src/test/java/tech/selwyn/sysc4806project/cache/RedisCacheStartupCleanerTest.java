package tech.selwyn.sysc4806project.cache;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.data.redis.cache.RedisCacheManager;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

/**
 * Unit tests for RedisCacheStartupCleaner. Redis is mocked, so no server is needed.
 */
class RedisCacheStartupCleanerTest {

    private final RedisCacheManager redis = mock(RedisCacheManager.class);
    private final Cache details = mock(Cache.class);
    private final Cache catalogue = mock(Cache.class);
    private final RedisCacheStartupCleaner cleaner = new RedisCacheStartupCleaner(redis);

    @Test
    void clearsBothBookCachesOnStartup() {
        when(redis.getCache(CacheNames.BOOK_DETAILS)).thenReturn(details);
        when(redis.getCache(CacheNames.BOOKS)).thenReturn(catalogue);

        cleaner.clearBookCaches();

        verify(details).clear();
        verify(catalogue).clear();
    }

    @Test
    void redisBeingDownDoesNotStopTheApp() {
        when(redis.getCache(CacheNames.BOOK_DETAILS)).thenThrow(new RuntimeException("connection refused"));

        assertDoesNotThrow(cleaner::clearBookCaches);
    }
}
