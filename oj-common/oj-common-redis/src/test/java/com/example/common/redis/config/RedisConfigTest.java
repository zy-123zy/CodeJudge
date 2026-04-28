package com.example.common.redis.config;

import com.alibaba.fastjson2.support.spring6.data.redis.FastJson2RedisSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Redis 配置单元测试
 */
class RedisConfigTest {

    @Test
    void testRedisTemplateBeanCreated() {
        RedisConfig config = new RedisConfig();
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        RedisTemplate<String, Object> template = config.redisTemplate(connectionFactory);

        assertNotNull(template);
        assertEquals(connectionFactory, template.getConnectionFactory());
    }

    @Test
    void testKeySerializerIsStringRedisSerializer() {
        RedisConfig config = new RedisConfig();
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        RedisTemplate<String, Object> template = config.redisTemplate(connectionFactory);

        assertTrue(template.getKeySerializer() instanceof StringRedisSerializer);
    }

    @Test
    void testHashKeySerializerIsStringRedisSerializer() {
        RedisConfig config = new RedisConfig();
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        RedisTemplate<String, Object> template = config.redisTemplate(connectionFactory);

        assertTrue(template.getHashKeySerializer() instanceof StringRedisSerializer);
    }

    @Test
    void testValueSerializerIsFastJson2RedisSerializer() {
        RedisConfig config = new RedisConfig();
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        RedisTemplate<String, Object> template = config.redisTemplate(connectionFactory);

        assertTrue(template.getValueSerializer() instanceof FastJson2RedisSerializer);
    }

    @Test
    void testHashValueSerializerIsFastJson2RedisSerializer() {
        RedisConfig config = new RedisConfig();
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        RedisTemplate<String, Object> template = config.redisTemplate(connectionFactory);

        assertTrue(template.getHashValueSerializer() instanceof FastJson2RedisSerializer);
    }

    @Test
    void testAllSerializersAreSet() {
        RedisConfig config = new RedisConfig();
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);

        RedisTemplate<String, Object> template = config.redisTemplate(connectionFactory);

        assertNotNull(template.getKeySerializer());
        assertNotNull(template.getValueSerializer());
        assertNotNull(template.getHashKeySerializer());
        assertNotNull(template.getHashValueSerializer());
    }
}
