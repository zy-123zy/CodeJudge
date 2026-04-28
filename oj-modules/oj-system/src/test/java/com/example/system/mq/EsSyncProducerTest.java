package com.example.system.mq;

import com.example.common.core.constant.MqExchange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EsSyncProducerTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private EsSyncProducer esSyncProducer;

    // ---- Problem ----

    @Test
    void testSendProblemCreate() {
        esSyncProducer.sendProblemCreate("P001");

        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(rabbitTemplate).convertAndSend(
                eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_ES_SYNC_PROBLEM_CREATE),
                captor.capture());

        Map<String, Object> msg = captor.getValue();
        assertEquals("create", msg.get("operation"));
        assertEquals("problem", msg.get("entityType"));
        assertEquals("P001", msg.get("entityId"));
        assertNotNull(msg.get("timestamp"));
    }

    @Test
    void testSendProblemUpdate() {
        esSyncProducer.sendProblemUpdate("P001");

        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(rabbitTemplate).convertAndSend(
                eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_ES_SYNC_PROBLEM_UPDATE),
                captor.capture());

        Map<String, Object> msg = captor.getValue();
        assertEquals("update", msg.get("operation"));
        assertEquals("problem", msg.get("entityType"));
        assertEquals("P001", msg.get("entityId"));
    }

    @Test
    void testSendProblemDelete() {
        esSyncProducer.sendProblemDelete("P001");

        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(rabbitTemplate).convertAndSend(
                eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_ES_SYNC_PROBLEM_DELETE),
                captor.capture());

        Map<String, Object> msg = captor.getValue();
        assertEquals("delete", msg.get("operation"));
        assertEquals("problem", msg.get("entityType"));
        assertEquals("P001", msg.get("entityId"));
    }

    // ---- ProblemList ----

    @Test
    void testSendProblemListCreate() {
        esSyncProducer.sendProblemListCreate("PL001");

        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(rabbitTemplate).convertAndSend(
                eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_CREATE),
                captor.capture());

        Map<String, Object> msg = captor.getValue();
        assertEquals("create", msg.get("operation"));
        assertEquals("problem_list", msg.get("entityType"));
        assertEquals("PL001", msg.get("entityId"));
    }

    @Test
    void testSendProblemListUpdate() {
        esSyncProducer.sendProblemListUpdate("PL001");

        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(rabbitTemplate).convertAndSend(
                eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_UPDATE),
                captor.capture());

        Map<String, Object> msg = captor.getValue();
        assertEquals("update", msg.get("operation"));
        assertEquals("problem_list", msg.get("entityType"));
        assertEquals("PL001", msg.get("entityId"));
    }

    @Test
    void testSendProblemListDelete() {
        esSyncProducer.sendProblemListDelete("PL001");

        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(rabbitTemplate).convertAndSend(
                eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_DELETE),
                captor.capture());

        Map<String, Object> msg = captor.getValue();
        assertEquals("delete", msg.get("operation"));
        assertEquals("problem_list", msg.get("entityType"));
        assertEquals("PL001", msg.get("entityId"));
    }

    @Test
    void testMessageTimestampIsValid() {
        long before = System.currentTimeMillis();
        esSyncProducer.sendProblemCreate("P001");
        long after = System.currentTimeMillis();

        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(rabbitTemplate).convertAndSend(
                eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_ES_SYNC_PROBLEM_CREATE),
                captor.capture());

        long timestamp = ((Number) captor.getValue().get("timestamp")).longValue();
        assertTrue(timestamp >= before && timestamp <= after);
    }
}
