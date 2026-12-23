package ru.mediaportal.popularity;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class PopularityService {
    // Atomically count the view and set an absolute expiry for the hourly bucket.
    private static final DefaultRedisScript<Long> COUNT_VIEW = new DefaultRedisScript<>("""
            redis.call('ZINCRBY', KEYS[1], 1, ARGV[1])
            redis.call('EXPIREAT', KEYS[1], ARGV[2])
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;
    private final Clock clock;

    public PopularityService(StringRedisTemplate redis, Clock clock) {
        this.redis = redis;
        this.clock = clock;
    }

    public void recordView(ContentType type, long id) {
        Instant hour = currentHour();
        redis.execute(COUNT_VIEW, List.of(key(hour)), member(type, id),
                Long.toString(hour.plus(2, ChronoUnit.HOURS).getEpochSecond()));
    }

    public List<PopularContent> top10() {
        var entries = redis.opsForZSet().reverseRangeWithScores(key(currentHour()), 0, 9);
        if (entries == null) {
            return List.of();
        }
        return entries.stream().map(entry -> {
            String[] parts = entry.getValue().split(":", 2);
            return new PopularContent(ContentType.valueOf(parts[0]), Long.parseLong(parts[1]),
                    entry.getScore().longValue());
        }).toList();
    }

    public void remove(ContentType type, long id) {
        Instant hour = currentHour();
        redis.opsForZSet().remove(key(hour), member(type, id));
        redis.opsForZSet().remove(key(hour.minus(1, ChronoUnit.HOURS)), member(type, id));
    }

    private Instant currentHour() {
        return clock.instant().truncatedTo(ChronoUnit.HOURS);
    }

    private String key(Instant hour) {
        return "media:views:" + hour.getEpochSecond();
    }

    private String member(ContentType type, long id) {
        return type.name() + ":" + id;
    }
}
