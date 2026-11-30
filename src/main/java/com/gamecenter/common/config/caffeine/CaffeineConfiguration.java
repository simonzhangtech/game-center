package com.gamecenter.common.config.caffeine;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.cache.autoconfigure.CacheProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableCaching
@EnableConfigurationProperties(CacheProperties.class)
@ConditionalOnProperty(prefix = "spring.cache", name = "type", havingValue = "caffeine", matchIfMissing = true)
public class CaffeineConfiguration {

    @Bean
    public Ticker caffeineTicker() {
        return Ticker.systemTicker();
    }

    /** Shares Caffeine settings and defers cache writes and evictions until transaction commit. */
    @Bean
    public CacheManager cacheManager(CacheProperties properties, Ticker caffeineTicker) {
        String specification = properties.getCaffeine().getSpec();
        if (specification == null || specification.isBlank()) {
            specification = "maximumSize=1000,expireAfterWrite=10h";
        }
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.setAllowNullValues(false);
        manager.setCaffeine(Caffeine.from(specification).ticker(caffeineTicker));
        manager.setCacheNames(properties.getCacheNames().isEmpty()
                ? List.of("games", "gameLists") : properties.getCacheNames());
        return new TransactionAwareCacheManagerProxy(manager);
    }
}
