package com.example.common.core.result;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * R 统一返回结构单元测试
 */
class RTest {

    @Test
    void testOkWithData() {
        Map<String, Object> data = new HashMap<>();
        data.put("id", 1);
        data.put("name", "test");

        R<Map<String, Object>> result = R.ok(data);

        assertEquals(200, result.getCode());
        assertEquals("success", result.getMessage());
        assertNotNull(result.getData());
        assertEquals(1, result.getData().get("id"));
        assertEquals("test", result.getData().get("name"));
        assertTrue(result.getTimestamp() > 0);
    }

    @Test
    void testOkWithoutData() {
        R<Object> result = R.ok();

        assertEquals(200, result.getCode());
        assertEquals("success", result.getMessage());
        assertNull(result.getData());
        assertTrue(result.getTimestamp() > 0);
    }

    @Test
    void testOkWithStringData() {
        R<String> result = R.ok("hello");

        assertEquals(200, result.getCode());
        assertEquals("success", result.getMessage());
        assertEquals("hello", result.getData());
    }

    @Test
    void testOkWithNullData() {
        R<Object> result = R.ok(null);

        assertEquals(200, result.getCode());
        assertEquals("success", result.getMessage());
        assertNull(result.getData());
    }

    @Test
    void testFailWithCodeAndMessage() {
        R<Object> result = R.fail(404, "资源未找到");

        assertEquals(404, result.getCode());
        assertEquals("资源未找到", result.getMessage());
        assertNull(result.getData());
        assertTrue(result.getTimestamp() > 0);
    }

    @Test
    void testFailWithMessageOnly() {
        R<Object> result = R.fail("操作失败");

        assertEquals(500, result.getCode());
        assertEquals("操作失败", result.getMessage());
        assertNull(result.getData());
    }

    @Test
    void testTimestampAutoSet() {
        long before = Instant.now().toEpochMilli();
        R<String> result = R.ok("data");
        long after = Instant.now().toEpochMilli();

        assertTrue(result.getTimestamp() >= before);
        assertTrue(result.getTimestamp() <= after);
    }

    @Test
    void testFailEmptyMessage() {
        R<Object> result = R.fail(400, "");

        assertEquals(400, result.getCode());
        assertEquals("", result.getMessage());
    }

    @Test
    void testGenericTypeWorksWithDifferentTypes() {
        // Integer
        R<Integer> intResult = R.ok(42);
        assertEquals(42, intResult.getData());

        // String
        R<String> strResult = R.ok("test");
        assertEquals("test", strResult.getData());

        // Boolean
        R<Boolean> boolResult = R.ok(true);
        assertTrue(boolResult.getData());
    }

    @Test
    void testSetterMethods() {
        R<String> result = new R<>();
        result.setCode(201);
        result.setMessage("created");
        result.setData("new resource");
        result.setTimestamp(1234567890L);

        assertEquals(201, result.getCode());
        assertEquals("created", result.getMessage());
        assertEquals("new resource", result.getData());
        assertEquals(1234567890L, result.getTimestamp());
    }
}
