package tech.selwyn.sysc4806project.config;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

public class TwoLevelCacheManager implements CacheManager {
    private final CacheManager l1;
    private final CacheManager l2; // null when the redis is off
    private final Map<String, Cache> caches = new ConcurrentHashMap<>();

    public TwoLevelCacheManager(CacheManager l1, CacheManager l2) {
        this.l1 = l1;
        this.l2 = l2;
    }

    @Override
    public Cache getCache(String name) {
        return caches.computeIfAbsent(name, n -> {
            Cache first = l1.getCache(n);
            if (first == null) return null;
            Cache second = (l2 == null) ? null : l2.getCache(n);
            return new TwoLevelCache(first, second);
        });
    }

    @Override
    public Collection<String> getCacheNames() {
        return l1.getCacheNames();
    }
}