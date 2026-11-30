package tech.selwyn.sysc4806project.config;

import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.RedisSerializer;

@Configuration
@EnableCaching
public class CacheConfig {

    // L2: Redis, only with the "redis" profile
    @Bean
    @Profile("redis")
    public RedisCacheManager redisCacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(SerializationPair.fromSerializer(RedisSerializer.json()));
        return RedisCacheManager.builder(connectionFactory).cacheDefaults(config).build();
    }

    // What @Cacheable/@CacheEvict actually use: Caffeine (L1) in front of Redis (L2)
    @Bean
    @Primary
    public CacheManager cacheManager(@Qualifier("caffeineCacheManager") CacheManager caffeine,
                                     ObjectProvider<RedisCacheManager> redis) {
        return new TwoLevelCacheManager(caffeine, redis.getIfAvailable());
    }
}