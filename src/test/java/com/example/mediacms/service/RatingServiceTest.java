package com.example.mediacms.service;

import com.example.mediacms.content.ContentType;
import com.example.mediacms.dto.PopularEntry;
import com.example.mediacms.dto.ViewResponse;
import com.example.mediacms.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.DefaultTypedTuple;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private ZSetOperations<String, String> zSetOperations;

    @Mock
    private ContentExistenceService contentExistenceService;

    private RatingService ratingService;

    @BeforeEach
    void setUp() {
        ratingService = new RatingService(redisTemplate, contentExistenceService);
    }

    @Test
    void registerViewIncrementsTotalCounterAndHourlySortedSet() {
        doReturn(hashOperations).when(redisTemplate).opsForHash();
        doReturn(zSetOperations).when(redisTemplate).opsForZSet();
        when(hashOperations.increment(anyString(), any(), eq(1L))).thenReturn(5L);
        when(zSetOperations.incrementScore(anyString(), eq("ARTICLE:7"), eq(1.0))).thenReturn(3.0);

        ViewResponse response = ratingService.registerView(ContentType.ARTICLE, 7L);

        assertThat(response.totalViews()).isEqualTo(5L);
        assertThat(response.hourViews()).isEqualTo(3L);
        verify(redisTemplate).expire(anyString(), eq(Duration.ofHours(2)));
        verify(contentExistenceService).checkExists(ContentType.ARTICLE, 7L);
    }

    @Test
    void registerViewRejectsMissingContent() {
        org.mockito.Mockito.doThrow(new com.example.mediacms.exception.NotFoundException("missing"))
                .when(contentExistenceService).checkExists(ContentType.VIDEO, 1L);

        assertThatThrownBy(() -> ratingService.registerView(ContentType.VIDEO, 1L))
                .isInstanceOf(com.example.mediacms.exception.NotFoundException.class);
    }

    @Test
    void topForCurrentHourReturnsRankedEntries() {
        doReturn(zSetOperations).when(redisTemplate).opsForZSet();
        Set<ZSetOperations.TypedTuple<String>> tuples = new LinkedHashSet<>();
        tuples.add(new DefaultTypedTuple<>("ARTICLE:7", 12.0));
        tuples.add(new DefaultTypedTuple<>("VIDEO:3", 7.0));
        when(zSetOperations.reverseRangeWithScores(anyString(), eq(0L), eq(9L))).thenReturn(tuples);

        List<PopularEntry> top = ratingService.topForCurrentHour(10);

        assertThat(top).hasSize(2);
        assertThat(top.get(0).rank()).isEqualTo(1);
        assertThat(top.get(0).contentType()).isEqualTo("ARTICLE");
        assertThat(top.get(0).contentId()).isEqualTo(7L);
        assertThat(top.get(0).views()).isEqualTo(12L);
        assertThat(top.get(1).contentType()).isEqualTo("VIDEO");
        assertThat(top.get(1).views()).isEqualTo(7L);
    }

    @Test
    void topForCurrentHourReturnsEmptyListWhenNoViews() {
        doReturn(zSetOperations).when(redisTemplate).opsForZSet();
        when(zSetOperations.reverseRangeWithScores(anyString(), eq(0L), eq(9L))).thenReturn(null);

        assertThat(ratingService.topForCurrentHour(10)).isEmpty();
    }

    @Test
    void topForCurrentHourRejectsInvalidLimit() {
        assertThatThrownBy(() -> ratingService.topForCurrentHour(0))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> ratingService.topForCurrentHour(101))
                .isInstanceOf(BadRequestException.class);
    }
}
