package com.example.common.rabbitmq.config;

import com.example.common.core.constant.MqExchange;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RabbitMQ 配置单元测试
 */
class RabbitMqConfigTest {

    private final RabbitMqConfig config = new RabbitMqConfig();

    @Test
    void testOjExchangeCreated() {
        TopicExchange exchange = config.ojExchange();
        assertNotNull(exchange);
        assertEquals(MqExchange.TOPIC_EXCHANGE, exchange.getName());
        assertTrue(exchange.isDurable());
    }

    @Test
    void testDlxExchangeCreated() {
        TopicExchange exchange = config.dlxExchange();
        assertNotNull(exchange);
        assertEquals(MqExchange.DLX_EXCHANGE, exchange.getName());
        assertTrue(exchange.isDurable());
    }

    @Test
    void testJudgeQueueCreated() {
        Queue queue = config.judgeQueue();
        assertNotNull(queue);
        assertEquals(MqExchange.JUDGE_QUEUE, queue.getName());
        assertTrue(queue.isDurable());
        assertFalse(queue.isAutoDelete());
    }

    @Test
    void testJudgeQueueHasDlxArg() {
        Queue queue = config.judgeQueue();
        assertNotNull(queue.getArguments());
        assertEquals(MqExchange.DLX_EXCHANGE, queue.getArguments().get("x-dead-letter-exchange"));
        assertEquals("judge.dlx", queue.getArguments().get("x-dead-letter-routing-key"));
    }

    @Test
    void testEsSyncQueueCreated() {
        Queue queue = config.esSyncQueue();
        assertNotNull(queue);
        assertEquals(MqExchange.ES_SYNC_QUEUE, queue.getName());
        assertTrue(queue.isDurable());
    }

    @Test
    void testWsNotifyQueueCreated() {
        Queue queue = config.wsNotifyQueue();
        assertNotNull(queue);
        assertEquals(MqExchange.WS_NOTIFY_QUEUE, queue.getName());
        assertTrue(queue.isDurable());
    }

    @Test
    void testJudgeDlxQueueCreated() {
        Queue queue = config.judgeDlxQueue();
        assertNotNull(queue);
        assertEquals(MqExchange.JUDGE_DLX_QUEUE, queue.getName());
    }

    @Test
    void testEsSyncDlxQueueCreated() {
        Queue queue = config.esSyncDlxQueue();
        assertNotNull(queue);
        assertEquals(MqExchange.ES_SYNC_DLX_QUEUE, queue.getName());
    }

    @Test
    void testBindingsExist() {
        assertNotNull(config.judgeSubmitBinding());
        assertNotNull(config.judgeResultNotifyBinding());
        assertNotNull(config.esSyncProblemCreateBinding());
        assertNotNull(config.esSyncProblemUpdateBinding());
        assertNotNull(config.esSyncProblemDeleteBinding());
        assertNotNull(config.judgeDlxBinding());
        assertNotNull(config.esSyncDlxBinding());
    }

    @Test
    void testJudgeSubmitBindingRoutingKey() {
        Binding binding = config.judgeSubmitBinding();
        assertEquals(MqExchange.ROUTING_JUDGE_SUBMIT, binding.getRoutingKey());
    }

    @Test
    void testEsSyncBindingsUseCorrectQueue() {
        Binding binding = config.esSyncProblemCreateBinding();
        assertEquals(MqExchange.ES_SYNC_QUEUE, binding.getDestination());
    }

    @Test
    void testMessageConverterIsJackson() {
        MessageConverter converter = config.messageConverter();
        assertNotNull(converter);
        assertTrue(converter instanceof Jackson2JsonMessageConverter);
    }

    @Test
    void testAllQueuesAreDurable() {
        assertTrue(config.judgeQueue().isDurable());
        assertTrue(config.judgeDlxQueue().isDurable());
        assertTrue(config.esSyncQueue().isDurable());
        assertTrue(config.esSyncDlxQueue().isDurable());
        assertTrue(config.wsNotifyQueue().isDurable());
    }
}
