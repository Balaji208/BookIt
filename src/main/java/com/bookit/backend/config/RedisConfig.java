package com.bookit.backend.config;

import com.bookit.backend.payload.PageResponse;
import com.bookit.backend.payload.movie.MovieResponse;
import com.bookit.backend.payload.theatre.TheatreResponse;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Configuration
@EnableCaching

public class RedisConfig implements CachingConfigurer {
    @Bean
    public RedisCacheManager cacheManager(
            RedisConnectionFactory connectionFactory,
            JsonMapper jsonMapper) {

        JavaType moviePageType = jsonMapper.getTypeFactory()
                .constructParametricType(PageResponse.class, MovieResponse.class);

        JavaType theatrePageType = jsonMapper.getTypeFactory()
                .constructParametricType(PageResponse.class, TheatreResponse.class);

        // 2. Converts PageResponse<MovieResponse> Java objects into readable JSON strings when saving to Redis,
        // and parses that JSON back into PageResponse<MovieResponse> objects on cache hits.
        JacksonJsonRedisSerializer<PageResponse<MovieResponse>> moviesSerializer =
                new JacksonJsonRedisSerializer<>(jsonMapper, moviePageType);

        JacksonJsonRedisSerializer<MovieResponse> movieDetailsSerializer =
                new JacksonJsonRedisSerializer<>(jsonMapper, MovieResponse.class);

        JacksonJsonRedisSerializer<PageResponse<TheatreResponse>> theatresSerializer =
                new JacksonJsonRedisSerializer<>(jsonMapper, theatrePageType);

        JacksonJsonRedisSerializer<TheatreResponse> theatreDetailsSerializer =
                new JacksonJsonRedisSerializer<>(jsonMapper, TheatreResponse.class);


        RedisCacheConfiguration defaultConfiguration =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofMinutes(10))  // Automatically deletes cached entries after 10 minutes (Time-To-Live).
                        .disableCachingNullValues();

        // Movie listing cache configuration
        RedisCacheConfiguration moviesConfiguration =
                defaultConfiguration
                        .entryTtl(ttlWithJitter(Duration.ofMinutes(30)))
                        .serializeValuesWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(moviesSerializer)
                );

        // Movie details cache configuration
        RedisCacheConfiguration movieDetailsConfiguration =
                defaultConfiguration
                        .entryTtl(ttlWithJitter(Duration.ofMinutes(30)))
                        .serializeValuesWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(movieDetailsSerializer)
                );


        // Theatre listing cache configuration
        RedisCacheConfiguration theatresConfiguration =
                defaultConfiguration
                        .entryTtl(ttlWithJitter(Duration.ofMinutes(5)))
                        .serializeValuesWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(theatresSerializer)
                        );

        // Theatre details cache configuration
        RedisCacheConfiguration theatreDetailsConfiguration =
                defaultConfiguration
                        .entryTtl(ttlWithJitter(Duration.ofMinutes(30)))
                        .serializeValuesWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(theatreDetailsSerializer)
                        );

        RedisCacheWriter cacheWriter =
                RedisCacheWriter.lockingRedisCacheWriter(connectionFactory);

        //  Create Redis cache manager
        return RedisCacheManager.builder(cacheWriter)
                .cacheDefaults(defaultConfiguration)
                .withInitialCacheConfigurations(
                        Map.of(
                                "movies", moviesConfiguration,
                                "movieDetails", movieDetailsConfiguration,
                                "theatres", theatresConfiguration,
                                "theatreDetails", theatreDetailsConfiguration
                        )
                )
                .enableStatistics()
                .build();

    }

    // Dynamic Time-To-Live (TTL) generator method that adds ±10% randomness
    private RedisCacheWriter.TtlFunction ttlWithJitter(Duration baseTtl) {
        return (key, value) -> {
            long baseMillis = baseTtl.toMillis();

            long jitterMillis = (long) (baseMillis * 0.10);

            long minTtl = baseMillis - jitterMillis;
            long maxTtl = baseMillis + jitterMillis;
            // ThreadLocalRandom is used instead of Math.random() because it avoids thread contention
            // under high concurrent traffic.
            long actualTtl = ThreadLocalRandom.current()
                    .nextLong(minTtl, maxTtl + 1);

            return Duration.ofMillis(actualTtl);
        };
    }
    @Override
    @Bean
    public CacheErrorHandler errorHandler() {
        return new RedisCacheErrorHandler();
    }
}
