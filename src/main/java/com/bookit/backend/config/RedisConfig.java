package com.bookit.backend.config;

import com.bookit.backend.payload.PageResponse;
import com.bookit.backend.payload.movie.MovieResponse;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

@Configuration
@EnableCaching

public class RedisConfig {
    @Bean
    public RedisCacheManager cacheManager(
            RedisConnectionFactory connectionFactory,
            JsonMapper jsonMapper) {

        JavaType responseType = jsonMapper.getTypeFactory()
                .constructParametricType(
                        PageResponse.class,
                        MovieResponse.class
                );

        // 2. Converts PageResponse<MovieResponse> Java objects into readable JSON strings when saving to Redis,
        // and parses that JSON back into PageResponse<MovieResponse> objects on cache hits.
        JacksonJsonRedisSerializer<PageResponse<MovieResponse>> serializer =
                new JacksonJsonRedisSerializer<>(jsonMapper, responseType);

        RedisCacheConfiguration cacheConfiguration =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofMinutes(10))  // Automatically deletes cached entries after 10 minutes (Time-To-Live).
                        .serializeValuesWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(serializer)
                        ) // Applies your JSON serializer to cache values (keys still use plain strings by default).
                        .disableCachingNullValues();  // Prevents null return values from being stored in Redis.


        return RedisCacheManager.builder(connectionFactory) // RedisCacheManager uses builder pattern
                .cacheDefaults(cacheConfiguration)
                .build();
    }
}
