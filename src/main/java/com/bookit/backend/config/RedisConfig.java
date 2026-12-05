package com.bookit.backend.config;

import com.bookit.backend.payload.PageResponse;
import com.bookit.backend.payload.movie.MovieResponse;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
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
import java.util.Map;

@Configuration
@EnableCaching

public class RedisConfig implements CachingConfigurer {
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
        JacksonJsonRedisSerializer<PageResponse<MovieResponse>> moviesSerializer =
                new JacksonJsonRedisSerializer<>(jsonMapper, responseType);

        JacksonJsonRedisSerializer<MovieResponse> movieDetailsSerializer =
                new JacksonJsonRedisSerializer<>(jsonMapper, MovieResponse.class);

        RedisCacheConfiguration defaultConfiguration =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofMinutes(10))  // Automatically deletes cached entries after 10 minutes (Time-To-Live).
                        .disableCachingNullValues();

        // Movie listing cache configuration
        RedisCacheConfiguration moviesConfiguration =
                defaultConfiguration
                        .entryTtl(Duration.ofMinutes(5))
                        .serializeValuesWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(moviesSerializer)
                );

        // Movie details cache configuration
        RedisCacheConfiguration movieDetailsConfiguration =
                defaultConfiguration
                        .entryTtl(Duration.ofMinutes(30))
                        .serializeValuesWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(movieDetailsSerializer)
                );

        //  Create Redis cache manager
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfiguration)
                .withInitialCacheConfigurations(
                        Map.of(
                                "movies", moviesConfiguration,
                                "movieDetails", movieDetailsConfiguration
                        )
                )
                .enableStatistics()
                .build();

    }

    @Override
    @Bean
    public CacheErrorHandler errorHandler() {
        return new RedisCacheErrorHandler();
    }
}
