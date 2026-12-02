package br.edu.ifpb.es.daw.config;

import br.edu.ifpb.es.daw.dto.FilmeResponseDTO;
import br.edu.ifpb.es.daw.dto.FilmesPageResponseDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter.TtlFunction;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private static TtlFunction comJitter(Duration base, double pct) {
        long variacao = (long) (base.toMillis() * pct);
        return (key, value) -> base.plusMillis(
                ThreadLocalRandom.current().nextLong(-variacao, variacao));
    }

    private static RedisCacheConfiguration config(Duration ttl, Class<?> tipo) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(comJitter(ttl, 0.10))
                .disableCachingNullValues()
                .prefixCacheNameWith("badplay:")
                .serializeValuesWith(SerializationPair.fromSerializer(
                        new Jackson2JsonRedisSerializer<>(MAPPER, tipo)));
    }

    // Exposto como @Bean (sem @Override) para registrar o RedisCacheManager no contexto;
    // CachingConfigurer é usado apenas para o errorHandler().
    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        return RedisCacheManager.builder(connectionFactory)
                .withInitialCacheConfigurations(Map.of(
                        CacheNames.FILMES, config(Duration.ofMinutes(15), FilmeResponseDTO.class),
                        CacheNames.FILMES_LISTA, config(Duration.ofMinutes(5), FilmesPageResponseDTO.class)))
                .cacheDefaults(config(Duration.ofMinutes(15), FilmeResponseDTO.class))
                .transactionAware()
                .build();
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                log.warn("Falha ao LER do cache '{}' (key={}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                log.warn("Falha ao GRAVAR no cache '{}' (key={}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                log.warn("Falha ao REMOVER do cache '{}' (key={}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException e, Cache cache) {
                log.warn("Falha ao LIMPAR o cache '{}': {}", cache.getName(), e.getMessage());
            }
        };
    }
}