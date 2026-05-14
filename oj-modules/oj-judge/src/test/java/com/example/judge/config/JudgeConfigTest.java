package com.example.judge.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class JudgeConfigTest {

    @Test
    void objectMapperSerializesLocalDateTime() throws Exception {
        JudgeConfig config = new JudgeConfig();
        ObjectMapper mapper = config.objectMapper();

        String json = mapper.writeValueAsString(
                Map.of("time", LocalDateTime.of(2026, 8, 3, 12, 0, 0)));

        assertTrue(json.contains("2026-08-03T12:00:00"));
    }
}
