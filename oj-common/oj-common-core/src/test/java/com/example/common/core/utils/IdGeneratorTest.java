package com.example.common.core.utils;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ID 生成器单元测试
 */
class IdGeneratorTest {

    @Test
    void testNextIdReturnsPositiveValue() {
        long id = IdGenerator.nextId();
        assertTrue(id > 0, "雪花 ID 应为正数");
    }

    @Test
    void testNextIdStrReturnsNonEmpty() {
        String idStr = IdGenerator.nextIdStr();
        assertNotNull(idStr);
        assertFalse(idStr.isEmpty());
    }

    @Test
    void testNextIdStrIsNumeric() {
        String idStr = IdGenerator.nextIdStr();
        assertTrue(idStr.matches("\\d+"), "雪花 ID 字符串应为纯数字");
    }

    @Test
    void testFastUUIDReturnsNonEmpty() {
        String uuid = IdGenerator.fastUUID();
        assertNotNull(uuid);
        assertFalse(uuid.isEmpty());
    }

    @Test
    void testFastUUIDNoHyphen() {
        String uuid = IdGenerator.fastUUID();
        assertFalse(uuid.contains("-"), "fastSimpleUUID 不应包含横线");
    }

    @Test
    void testFastUUIDLength() {
        String uuid = IdGenerator.fastUUID();
        assertEquals(32, uuid.length(), "fastSimpleUUID 长度应为 32");
    }

    @Test
    void testNextIdUniqueness() {
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            long id = IdGenerator.nextId();
            assertFalse(ids.contains(id), "雪花 ID 应唯一");
            ids.add(id);
        }
    }

    @Test
    void testNextIdStrUniqueness() {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String id = IdGenerator.nextIdStr();
            assertFalse(ids.contains(id), "雪花 ID 字符串应唯一");
            ids.add(id);
        }
    }

    @Test
    void testFastUUIDUniqueness() {
        Set<String> uuids = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            String uuid = IdGenerator.fastUUID();
            assertFalse(uuids.contains(uuid), "UUID 应唯一");
            uuids.add(uuid);
        }
    }
}
