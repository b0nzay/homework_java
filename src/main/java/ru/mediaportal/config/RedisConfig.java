package ru.mediaportal.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import ru.mediaportal.article.ArticleDto;
import ru.mediaportal.podcast.PodcastDto;
import ru.mediaportal.video.VideoDto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;

@Configuration
public class RedisConfig {
    @Bean
    RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory, ObjectMapper mapper) {
        return RedisCacheManager.builder(connectionFactory)
                .withInitialCacheConfigurations(Map.of(
                        "articles", configurationFor(mapper, ArticleDto.Response.class),
                        "videos", configurationFor(mapper, VideoDto.Response.class),
                        "podcasts", configurationFor(mapper, PodcastDto.Response.class)))
                .disableCreateOnMissingCache()
                .transactionAware()
                .build();
    }

    private <T> RedisCacheConfiguration configurationFor(ObjectMapper mapper, Class<T> type) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .disableCachingNullValues()
                .prefixCacheNameWith("media:cache:")
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new Jackson2JsonRedisSerializer<>(mapper, type)));
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
