package com.desafio.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Cache em memoria com Caffeine para reduzir consultas repetidas ao banco.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CACHE_DEPARTAMENTOS = "departamentos";
    public static final String CACHE_DEPARTAMENTOS_QUANTIDADE = "departamentosComQuantidade";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(
                CACHE_DEPARTAMENTOS,
                CACHE_DEPARTAMENTOS_QUANTIDADE);
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(5, TimeUnit.MINUTES)
                .maximumSize(500));
        return manager;
    }
}
