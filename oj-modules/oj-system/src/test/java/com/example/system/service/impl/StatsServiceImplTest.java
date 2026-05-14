package com.example.system.service.impl;

import com.example.system.dto.UserStatsResp;
import com.example.system.entity.User;
import com.example.system.mapper.SubmissionMapper;
import com.example.system.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StatsServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private SubmissionMapper submissionMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @InjectMocks
    private StatsServiceImpl statsService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
    }

    @Test
    void testGetUserStatsFromCache() {
        Map<Object, Object> cached = new HashMap<>();
        cached.put("passCount", "15");
        cached.put("submitCount", "50");
        cached.put("acRate", "30.0");
        cached.put("diffEasy", "10");
        cached.put("diffMedium", "4");
        cached.put("diffHard", "1");

        when(hashOperations.entries("user:stats:USER_001")).thenReturn(cached);

        UserStatsResp stats = statsService.getUserStats("USER_001");

        assertNotNull(stats);
        assertEquals(15, stats.getPassCount());
        assertEquals(50, stats.getSubmitCount());
        assertEquals(30.0, stats.getAcRate());
        assertEquals(10, stats.getDifficultyDistribution().get("easy"));
        assertEquals(4, stats.getDifficultyDistribution().get("medium"));
        assertEquals(1, stats.getDifficultyDistribution().get("hard"));

        // 命中缓存时不应查询 MySQL
        verify(userMapper, never()).selectById(anyString());
    }

    @Test
    void testGetUserStatsFromDbAndFillCache() {
        // 缓存未命中
        when(hashOperations.entries("user:stats:USER_002")).thenReturn(new HashMap<>());

        User user = User.builder()
                .id("USER_002")
                .passCount(20)
                .submitCount(60)
                .build();
        when(userMapper.selectById("USER_002")).thenReturn(user);
        when(submissionMapper.countDistinctAcceptedProblemsByUserId("USER_002")).thenReturn(20);
        when(submissionMapper.countByUserId("USER_002")).thenReturn(60L);
        when(submissionMapper.countAcceptedProblemsByDifficulty("USER_002")).thenReturn(List.of(
                Map.of("difficulty", "easy", "cnt", 10),
                Map.of("difficulty", "medium", "cnt", 4),
                Map.of("difficulty", "hard", "cnt", 1)
        ));

        when(redisTemplate.expire(anyString(), any())).thenReturn(true);

        UserStatsResp stats = statsService.getUserStats("USER_002");

        assertNotNull(stats);
        assertEquals(20, stats.getPassCount());
        assertEquals(60, stats.getSubmitCount());
        // acRate = 20/60 * 100 = 33.3
        assertEquals(33.3, stats.getAcRate(), 0.1);
        assertEquals(10, stats.getDifficultyDistribution().get("easy"));
        assertEquals(4, stats.getDifficultyDistribution().get("medium"));
        assertEquals(1, stats.getDifficultyDistribution().get("hard"));

        // 验证回填了 Redis 缓存
        verify(hashOperations).putAll(eq("user:stats:USER_002"), anyMap());
        verify(redisTemplate).expire(eq("user:stats:USER_002"), any());
    }

    @Test
    void testGetUserStatsPrefersSubmissionTableOverUserCounters() {
        when(hashOperations.entries("user:stats:USER_004")).thenReturn(new HashMap<>());

        User user = User.builder()
                .id("USER_004")
                .passCount(2)
                .submitCount(68)
                .build();
        when(userMapper.selectById("USER_004")).thenReturn(user);
        when(submissionMapper.countDistinctAcceptedProblemsByUserId("USER_004")).thenReturn(5);
        when(submissionMapper.countByUserId("USER_004")).thenReturn(69L);
        when(submissionMapper.countAcceptedProblemsByDifficulty("USER_004")).thenReturn(List.of(
                Map.of("difficulty", "easy", "cnt", 1),
                Map.of("difficulty", "medium", "cnt", 1),
                Map.of("difficulty", "hard", "cnt", 3)
        ));
        when(redisTemplate.expire(anyString(), any())).thenReturn(true);

        UserStatsResp stats = statsService.getUserStats("USER_004");

        assertEquals(5, stats.getPassCount());
        assertEquals(69, stats.getSubmitCount());
        assertEquals(5, stats.getDifficultyDistribution().values().stream()
                .mapToInt(Integer::intValue).sum());
    }

    @Test
    void testGetUserStatsUserNotFound() {
        when(hashOperations.entries("user:stats:USER_999")).thenReturn(new HashMap<>());
        when(userMapper.selectById("USER_999")).thenReturn(null);

        UserStatsResp stats = statsService.getUserStats("USER_999");

        assertNotNull(stats);
        assertEquals(0, stats.getPassCount());
        assertEquals(0, stats.getSubmitCount());
        assertEquals(0.0, stats.getAcRate());
    }

    @Test
    void testGetUserStatsZeroSubmissionsAcRate() {
        when(hashOperations.entries("user:stats:USER_003")).thenReturn(new HashMap<>());

        User user = User.builder()
                .id("USER_003")
                .passCount(0)
                .submitCount(0)
                .build();
        when(userMapper.selectById("USER_003")).thenReturn(user);
        when(submissionMapper.countAcceptedProblemsByDifficulty("USER_003")).thenReturn(Collections.emptyList());

        when(redisTemplate.expire(anyString(), any())).thenReturn(true);

        UserStatsResp stats = statsService.getUserStats("USER_003");

        assertEquals(0.0, stats.getAcRate(), "提交数为 0 时通过率应为 0");
    }
}
