package tech.selwyn.sysc4806project.config;

import java.util.concurrent.Callable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;

public class TwoLevelCache implements Cache {
    private static final Logger log = LoggerFactory.getLogger(TwoLevelCache.class);

    private final Cache l1; // Caffeine is in process and it is the fastest
    private final Cache l2; // Redis is shared and it survives restarts

    public TwoLevelCache(Cache l1, Cache l2) {
        this.l1 = l1;
        this.l2 = l2;
    }

    @Override public String getName() { return l1.getName(); }
    @Override public Object getNativeCache() { return this; }

    @Override
    public ValueWrapper get(Object key) {
        ValueWrapper value = l1.get(key);
        if (value != null) {
            log.info("[CACHE] L1 Caffeine HIT  {}::{}", getName(), key);
            return value;
        }
        if (l2 != null) {
            value = l2.get(key);
            if (value != null) {
                log.info("[CACHE] L2 Redis HIT    {}::{} (copied into L1)", getName(), key);
                l1.put(key, value.get());
                return value;
            }
        }
        log.info("[CACHE] MISS            {}::{} -> loading from H2", getName(), key);
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Class<T> type) {
        ValueWrapper value = get(key);
        return value == null ? null : (T) value.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Callable<T> valueLoader) {
        ValueWrapper value = get(key);
        if (value != null) return (T) value.get();
        try {
            T loaded = valueLoader.call();
            put(key, loaded);
            return loaded;
        } catch (Exception e) {
            throw new ValueRetrievalException(key, valueLoader, e);
        }
    }

    @Override
    public void put(Object key, Object value) {
        l1.put(key, value);
        if (l2 != null) l2.put(key, value);
    }

    @Override
    public void evict(Object key) {
        log.info("[CACHE] EVICT           {}::{} (L1 + L2)", getName(), key);
        l1.evict(key);
        if (l2 != null) l2.evict(key);
    }

    @Override
    public void clear() {
        l1.clear();
        if (l2 != null) l2.clear();
    }
}