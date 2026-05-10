package com.example.common.rabbitmq.config;

import com.example.common.core.constant.MqExchange;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ 配置：交换机、队列、绑定、死信队列、消息序列化
 */
@Configuration
public class RabbitMqConfig {

    // ==================== 主交换机 ====================

    @Bean
    public TopicExchange ojExchange() {
        return new TopicExchange(MqExchange.TOPIC_EXCHANGE, true, false);
    }

    // ==================== 死信交换机 ====================

    @Bean
    public TopicExchange dlxExchange() {
        return new TopicExchange(MqExchange.DLX_EXCHANGE, true, false);
    }

    // ==================== 队列定义 ====================

    @Bean
    public Queue judgeQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", MqExchange.DLX_EXCHANGE);
        args.put("x-dead-letter-routing-key", "judge.dlx");
        // 不设置 x-message-ttl：TTL 策略由 JudgeConsumer 手动重试（最多 3 次）统一管理，
        // 避免队列级 TTL 与手动重试机制冲突导致判题任务静默丢失。
        return new Queue(MqExchange.JUDGE_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue judgeDlxQueue() {
        return new Queue(MqExchange.JUDGE_DLX_QUEUE, true, false, false);
    }

    @Bean
    public Queue esSyncQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", MqExchange.DLX_EXCHANGE);
        args.put("x-dead-letter-routing-key", "es.sync.dlx");
        return new Queue(MqExchange.ES_SYNC_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue esSyncDlxQueue() {
        return new Queue(MqExchange.ES_SYNC_DLX_QUEUE, true, false, false);
    }

    @Bean
    public Queue wsNotifyQueue() {
        return new Queue(MqExchange.WS_NOTIFY_QUEUE, true, false, false);
    }

    // ==================== 绑定关系 ====================

    @Bean
    public Binding judgeSubmitBinding() {
        return BindingBuilder.bind(judgeQueue()).to(ojExchange()).with(MqExchange.ROUTING_JUDGE_SUBMIT);
    }

    @Bean
    public Binding judgeResultNotifyBinding() {
        return BindingBuilder.bind(wsNotifyQueue()).to(ojExchange()).with(MqExchange.ROUTING_JUDGE_RESULT_NOTIFY);
    }

    @Bean
    public Binding esSyncProblemCreateBinding() {
        return BindingBuilder.bind(esSyncQueue()).to(ojExchange()).with(MqExchange.ROUTING_ES_SYNC_PROBLEM_CREATE);
    }

    @Bean
    public Binding esSyncProblemUpdateBinding() {
        return BindingBuilder.bind(esSyncQueue()).to(ojExchange()).with(MqExchange.ROUTING_ES_SYNC_PROBLEM_UPDATE);
    }

    @Bean
    public Binding esSyncProblemDeleteBinding() {
        return BindingBuilder.bind(esSyncQueue()).to(ojExchange()).with(MqExchange.ROUTING_ES_SYNC_PROBLEM_DELETE);
    }

    @Bean
    public Binding esSyncProblemListCreateBinding() {
        return BindingBuilder.bind(esSyncQueue()).to(ojExchange()).with(MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_CREATE);
    }

    @Bean
    public Binding esSyncProblemListUpdateBinding() {
        return BindingBuilder.bind(esSyncQueue()).to(ojExchange()).with(MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_UPDATE);
    }

    @Bean
    public Binding esSyncProblemListDeleteBinding() {
        return BindingBuilder.bind(esSyncQueue()).to(ojExchange()).with(MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_DELETE);
    }

    @Bean
    public Binding judgeDlxBinding() {
        return BindingBuilder.bind(judgeDlxQueue()).to(dlxExchange()).with("judge.dlx");
    }

    @Bean
    public Binding esSyncDlxBinding() {
        return BindingBuilder.bind(esSyncDlxQueue()).to(dlxExchange()).with("es.sync.dlx");
    }

    // ==================== 消息序列化 ====================

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * RabbitTemplate 显式声明并绑定 JSON MessageConverter
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }
}
