package tech.selwyn.sysc4806project.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class CaffeineConfig {

    @Bean("caffeineCacheManager")
    public CacheManager caffeineCacheManager() {

        CaffeineCacheManager manager =
                new CaffeineCacheManager(
                        "books",
                        "bookDetails"
                );

        manager.setCaffeine(
                Caffeine.newBuilder()
                        .maximumSize(500)
                        .expireAfterWrite(60, TimeUnit.SECONDS)
                        .recordStats()
        );

        return manager;
    }
}