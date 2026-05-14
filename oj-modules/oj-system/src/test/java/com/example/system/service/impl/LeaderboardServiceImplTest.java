package com.example.system.service.impl;

import com.example.system.entity.User;
import com.example.system.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceImplTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ZSetOperations<String, Object> zSetOperations;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private LeaderboardServiceImpl leaderboardService;

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
    }

    // ======================== 全站排行榜 ========================

    @Test
    void testGetAllLeaderboard_WithData() {
        Set<ZSetOperations.TypedTuple<Object>> mockSet = new LinkedHashSet<>();
        mockSet.add(createTuple("USER_001", 100.0));
        mockSet.add(createTuple("USER_002", 80.0));

        when(zSetOperations.reverseRangeWithScores(eq("leaderboard:all"), eq(0L), eq(99L)))
                .thenReturn(mockSet);

        User user1 = buildUser("USER_001", "Alice", "http://avatar1.jpg");
        User user2 = buildUser("USER_002", "Bob", "http://avatar2.jpg");
        when(userMapper.selectByIds(argThat(ids -> ids.contains("USER_001") && ids.contains("USER_002"))))
                .thenReturn(Arrays.asList(user1, user2));

        List<Map<String, Object>> result = leaderboardService.getAllLeaderboard();

        assertEquals(2, result.size());
        assertEquals(1, result.get(0).get("rank"));
        assertEquals("USER_001", result.get(0).get("userId"));
        assertEquals(100, result.get(0).get("score"));
        assertEquals("Alice", result.get(0).get("nickname"));
        assertEquals("http://avatar1.jpg", result.get(0).get("avatarUrl"));

        assertEquals(2, result.get(1).get("rank"));
        assertEquals("USER_002", result.get(1).get("userId"));
        assertEquals(80, result.get(1).get("score"));
        assertEquals("Bob", result.get(1).get("nickname"));
    }

    @Test
    void testGetAllLeaderboard_Empty() {
        when(zSetOperations.reverseRangeWithScores(eq("leaderboard:all"), eq(0L), eq(99L)))
                .thenReturn(null);

        List<Map<String, Object>> result = leaderboardService.getAllLeaderboard();
        assertTrue(result.isEmpty());
    }

    // ======================== 周期排行榜 ========================

    @Test
    void testGetPeriodLeaderboard_Week() {
        Set<ZSetOperations.TypedTuple<Object>> mockSet = new LinkedHashSet<>();
        mockSet.add(createTuple("USER_001", 50.0));
        when(zSetOperations.reverseRangeWithScores(startsWith("leaderboard:week:"), eq(0L), eq(99L)))
                .thenReturn(mockSet);

        User user1 = buildUser("USER_001", "Alice", "");
        when(userMapper.selectByIds(anyList())).thenReturn(Collections.singletonList(user1));

        List<Map<String, Object>> result = leaderboardService.getPeriodLeaderboard("week");

        assertEquals(1, result.size());
        assertEquals(50, result.get(0).get("score"));
    }

    @Test
    void testGetPeriodLeaderboard_Month() {
        Set<ZSetOperations.TypedTuple<Object>> mockSet = new LinkedHashSet<>();
        mockSet.add(createTuple("USER_003", 200.0));
        when(zSetOperations.reverseRangeWithScores(startsWith("leaderboard:month:"), eq(0L), eq(99L)))
                .thenReturn(mockSet);

        User user = buildUser("USER_003", "Charlie", "");
        when(userMapper.selectByIds(anyList())).thenReturn(Collections.singletonList(user));

        List<Map<String, Object>> result = leaderboardService.getPeriodLeaderboard("month");

        assertEquals(1, result.size());
        assertEquals(200, result.get(0).get("score"));
    }

    @Test
    void testGetPeriodLeaderboard_InvalidType() {
        List<Map<String, Object>> result = leaderboardService.getPeriodLeaderboard("invalid");
        assertTrue(result.isEmpty());
    }

    // ======================== 题单排行榜 ========================

    @Test
    void testGetProblemListLeaderboard() {
        Set<ZSetOperations.TypedTuple<Object>> mockSet = new LinkedHashSet<>();
        mockSet.add(createTuple("USER_001", 30.0));
        when(zSetOperations.reverseRangeWithScores(eq("leaderboard:problem-list:LIST_001"), eq(0L), eq(99L)))
                .thenReturn(mockSet);

        User user = buildUser("USER_001", "Alice", "");
        when(userMapper.selectByIds(anyList())).thenReturn(Collections.singletonList(user));

        List<Map<String, Object>> result = leaderboardService.getProblemListLeaderboard("LIST_001");

        assertEquals(1, result.size());
        assertEquals("USER_001", result.get(0).get("userId"));
        assertEquals(30, result.get(0).get("score"));
    }

    // ======================== 个人排名 ========================

    @Test
    void testGetSelfRank() {
        // 全站榜
        when(zSetOperations.reverseRank(eq("leaderboard:all"), eq("USER_001"))).thenReturn(4L);
        when(zSetOperations.score(eq("leaderboard:all"), eq("USER_001"))).thenReturn(85.0);
        when(zSetOperations.zCard(eq("leaderboard:all"))).thenReturn(100L);

        // 周榜
        when(zSetOperations.reverseRank(startsWith("leaderboard:week:"), eq("USER_001"))).thenReturn(2L);
        when(zSetOperations.score(startsWith("leaderboard:week:"), eq("USER_001"))).thenReturn(30.0);
        when(zSetOperations.zCard(startsWith("leaderboard:week:"))).thenReturn(50L);

        // 月榜
        when(zSetOperations.reverseRank(startsWith("leaderboard:month:"), eq("USER_001"))).thenReturn(9L);
        when(zSetOperations.score(startsWith("leaderboard:month:"), eq("USER_001"))).thenReturn(55.0);
        when(zSetOperations.zCard(startsWith("leaderboard:month:"))).thenReturn(80L);

        Map<String, Object> result = leaderboardService.getSelfRank("USER_001");

        assertEquals("USER_001", result.get("userId"));

        @SuppressWarnings("unchecked")
        Map<String, Object> allRank = (Map<String, Object>) result.get("all");
        assertEquals(5L, allRank.get("rank"));
        assertEquals(85, allRank.get("score"));
        assertEquals(96.0, allRank.get("defeatPercent"));

        @SuppressWarnings("unchecked")
        Map<String, Object> weekRank = (Map<String, Object>) result.get("week");
        assertEquals(3L, weekRank.get("rank"));
        assertEquals(30, weekRank.get("score"));
        assertEquals(96.0, weekRank.get("defeatPercent"));
    }

    @Test
    void testGetSelfRank_NotInLeaderboard() {
        when(zSetOperations.reverseRank(anyString(), eq("USER_NOT_FOUND"))).thenReturn(null);
        when(zSetOperations.score(anyString(), eq("USER_NOT_FOUND"))).thenReturn(null);

        Map<String, Object> result = leaderboardService.getSelfRank("USER_NOT_FOUND");

        @SuppressWarnings("unchecked")
        Map<String, Object> allRank = (Map<String, Object>) result.get("all");
        assertEquals(-1L, allRank.get("rank"));
        assertEquals(0, allRank.get("score"));
        assertEquals(0.0, allRank.get("defeatPercent"));
    }

    @Test
    void testGetSelfRank_OnlyOneUser() {
        when(zSetOperations.reverseRank(anyString(), eq("USER_001"))).thenReturn(0L);
        when(zSetOperations.score(anyString(), eq("USER_001"))).thenReturn(10.0);
        when(zSetOperations.zCard(anyString())).thenReturn(1L);

        Map<String, Object> result = leaderboardService.getSelfRank("USER_001");

        @SuppressWarnings("unchecked")
        Map<String, Object> allRank = (Map<String, Object>) result.get("all");
        assertEquals(1L, allRank.get("rank"));
        assertEquals(10, allRank.get("score"));
        assertEquals(100.0, allRank.get("defeatPercent"));
    }

    // ======================== Helpers ========================

    private ZSetOperations.TypedTuple<Object> createTuple(String value, Double score) {
        return ZSetOperations.TypedTuple.of(value, score);
    }

    private User buildUser(String id, String nickname, String avatarUrl) {
        return User.builder()
                .id(id)
                .nickname(nickname)
                .avatarUrl(avatarUrl)
                .build();
    }
}
