package com.example.job.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaderboardPersistHandlerTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ZSetOperations<String, Object> zSetOperations;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private LeaderboardPersistHandler handler;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
    }

    @Test
    void testPersistWithData() {
        Set<ZSetOperations.TypedTuple<Object>> mockSet = new LinkedHashSet<>();
        mockSet.add(ZSetOperations.TypedTuple.of("USER_001", 100.0));
        mockSet.add(ZSetOperations.TypedTuple.of("USER_002", 80.0));

        when(zSetOperations.reverseRangeWithScores(anyString(), eq(0L), eq(-1L)))
                .thenReturn(mockSet);

        when(jdbcTemplate.batchUpdate(anyString(), anyList())).thenReturn(new int[]{1, 1});

        handler.execute();

        verify(jdbcTemplate, atLeastOnce()).batchUpdate(contains("ON DUPLICATE KEY"), anyList());
    }

    @Test
    void testPersistWithEmptyData() {
        when(zSetOperations.reverseRangeWithScores(anyString(), eq(0L), eq(-1L)))
                .thenReturn(null);

        handler.execute();

        verify(jdbcTemplate, never()).batchUpdate(anyString(), anyList());
    }

    @Test
    void testPersistRetryOnFailure() {
        Set<ZSetOperations.TypedTuple<Object>> mockSet = new LinkedHashSet<>();
        mockSet.add(ZSetOperations.TypedTuple.of("USER_001", 50.0));

        // 第一次失败，第二次成功
        when(zSetOperations.reverseRangeWithScores(anyString(), eq(0L), eq(-1L)))
                .thenReturn(mockSet)
                .thenReturn(mockSet);

        when(jdbcTemplate.batchUpdate(anyString(), anyList()))
                .thenThrow(new RuntimeException("DB error"))
                .thenReturn(new int[]{1});

        handler.execute();

        verify(jdbcTemplate, times(2)).batchUpdate(anyString(), anyList());
    }
}
