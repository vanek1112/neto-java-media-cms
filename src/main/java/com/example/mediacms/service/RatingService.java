package com.example.mediacms.service;

import com.example.mediacms.content.ContentType;
import com.example.mediacms.dto.PopularEntry;
import com.example.mediacms.dto.ViewResponse;
import com.example.mediacms.exception.BadRequestException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

@Service
public class RatingService {

    static final String TOTAL_VIEWS_KEY = "cms:views:total";
    static final String POPULAR_KEY_PREFIX = "cms:popular:";
    private static final Duration HOUR_KEY_TTL = Duration.ofHours(2);
    private static final DateTimeFormatter HOUR_BUCKET_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHH").withZone(ZoneOffset.UTC);

    private final StringRedisTemplate redisTemplate;
    private final ContentExistenceService contentExistenceService;

    public RatingService(StringRedisTemplate redisTemplate, ContentExistenceService contentExistenceService) {
        this.redisTemplate = redisTemplate;
        this.contentExistenceService = contentExistenceService;
    }

    public ViewResponse registerView(ContentType contentType, Long contentId) {
        contentExistenceService.checkExists(contentType, contentId);

        String member = memberKey(contentType, contentId);
        String hourKey = currentHourKey();

        Long totalViews = redisTemplate.opsForHash().increment(TOTAL_VIEWS_KEY, member, 1L);
        Double hourViews = redisTemplate.opsForZSet().incrementScore(hourKey, member, 1.0);
        redisTemplate.expire(hourKey, HOUR_KEY_TTL);

        return new ViewResponse(contentType.name(), contentId,
                totalViews == null ? 1L : totalViews,
                hourViews == null ? 1L : Math.round(hourViews));
    }

    public List<PopularEntry> topForCurrentHour(int limit) {
        if (limit < 1 || limit > 100) {
            throw new BadRequestException("Limit must be between 1 and 100");
        }
        Set<ZSetOperations.TypedTuple<String>> tuples =
                redisTemplate.opsForZSet().reverseRangeWithScores(currentHourKey(), 0, limit - 1L);
        if (tuples == null || tuples.isEmpty()) {
            return List.of();
        }
        List<ZSetOperations.TypedTuple<String>> ranked = List.copyOf(tuples);
        return IntStream.range(0, ranked.size())
                .mapToObj(index -> toPopularEntry(index + 1, ranked.get(index)))
                .toList();
    }

    private PopularEntry toPopularEntry(int rank, ZSetOperations.TypedTuple<String> tuple) {
        String[] parts = tuple.getValue().split(":", 2);
        long views = tuple.getScore() == null ? 0L : Math.round(tuple.getScore());
        return new PopularEntry(rank, parts[0], Long.valueOf(parts[1]), views);
    }

    private String currentHourKey() {
        return POPULAR_KEY_PREFIX + HOUR_BUCKET_FORMATTER.format(OffsetDateTime.now(ZoneOffset.UTC));
    }

    private String memberKey(ContentType contentType, Long contentId) {
        return contentType.name() + ":" + contentId;
    }
}
