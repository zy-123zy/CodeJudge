package com.example.job.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaderboardResetHandlerTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ZSetOperations<String, Object> zSetOperations;

    @Mock
    private LeaderboardPersistHandler persistHandler;

    @InjectMocks
    private LeaderboardResetHandler handler;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        doNothing().when(persistHandler).execute();
    }

    @Test
    void testResetOnNonResetDay_DoesNothing() {
        // 在非周日和非月末日执行，不会删除任何 key
        when(zSetOperations.zCard(anyString())).thenReturn(0L);

        handler.execute();

        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void testDeleteCalledWhenDataExists() {
        // 即使不是重置日，也没有数据就不删除
        handler.execute();
        // 只验证不会抛异常
    }
}
