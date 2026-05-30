package com.example.system.mq.consumer;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.DeleteRequest;
import co.elastic.clients.elasticsearch.core.DeleteResponse;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.IndexResponse;
import co.elastic.clients.elasticsearch.core.UpdateRequest;
import co.elastic.clients.elasticsearch.core.UpdateResponse;
import com.example.system.entity.Problem;
import com.example.system.entity.ProblemList;
import com.example.system.entity.ProblemTag;
import com.example.system.mapper.ProblemListMapper;
import com.example.system.mapper.ProblemMapper;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EsSyncConsumerTest {

    @Mock
    private ElasticsearchClient esClient;

    @Mock
    private ProblemMapper problemMapper;

    @Mock
    private ProblemListMapper problemListMapper;

    @Mock
    private Channel channel;

    @InjectMocks
    private EsSyncConsumer esSyncConsumer;

    private Problem sampleProblem;
    private ProblemList sampleProblemList;

    @BeforeEach
    void setUp() {
        sampleProblem = Problem.builder()
                .id("P001")
                .title("Two Sum")
                .description("Find two numbers")
                .inputDesc("Array input")
                .outputDesc("Indices")
                .difficulty("easy")
                .passCount(100)
                .submitCount(200)
                .isPublic(1)
                .isDeleted(0)
                .createTime(LocalDateTime.now())
                .build();

        sampleProblemList = ProblemList.builder()
                .id("PL001")
                .name("算法入门")
                .description("适合初学者的算法题单")
                .type("topic")
                .completeCount(10)
                .isDeleted(0)
                .createTime(LocalDateTime.now())
                .build();
    }

    // ======================== Create ========================

    @Test
    @SuppressWarnings("unchecked")
    void testHandleProblemCreate() throws Exception {
        Map<String, Object> messageBody = Map.of(
                "operation", "create", "entityType", "problem", "entityId", "P001", "timestamp", 0);

        when(problemMapper.selectById("P001")).thenReturn(sampleProblem);
        when(problemMapper.selectTagIdsByProblemId("P001")).thenReturn(Collections.emptyList());
        when(esClient.index(any(IndexRequest.class))).thenReturn(mock(IndexResponse.class));

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicAck(1L, false);
        verify(esClient).index(any(IndexRequest.class));
    }

    @Test
    void testHandleProblemListCreate() throws Exception {
        Map<String, Object> messageBody = Map.of(
                "operation", "create", "entityType", "problem_list", "entityId", "PL001", "timestamp", 0);

        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);
        when(esClient.index(any(IndexRequest.class))).thenReturn(mock(IndexResponse.class));

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicAck(1L, false);
        verify(esClient).index(any(IndexRequest.class));
    }

    // ======================== Update ========================

    @Test
    @SuppressWarnings("unchecked")
    void testHandleProblemUpdate() throws Exception {
        Map<String, Object> messageBody = Map.of(
                "operation", "update", "entityType", "problem", "entityId", "P001", "timestamp", 0);

        when(problemMapper.selectById("P001")).thenReturn(sampleProblem);
        when(problemMapper.selectTagIdsByProblemId("P001")).thenReturn(Collections.emptyList());
        when(esClient.update(any(UpdateRequest.class), any(Class.class))).thenReturn(mock(UpdateResponse.class));

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicAck(1L, false);
        verify(esClient).update(any(UpdateRequest.class), any(Class.class));
    }

    @Test
    void testHandleProblemListUpdate() throws Exception {
        Map<String, Object> messageBody = Map.of(
                "operation", "update", "entityType", "problem_list", "entityId", "PL001", "timestamp", 0);

        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);
        when(esClient.update(any(UpdateRequest.class), any(Class.class))).thenReturn(mock(UpdateResponse.class));

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicAck(1L, false);
        verify(esClient).update(any(UpdateRequest.class), any(Class.class));
    }

    // ======================== Delete ========================

    @Test
    void testHandleProblemDelete() throws Exception {
        Map<String, Object> messageBody = Map.of(
                "operation", "delete", "entityType", "problem", "entityId", "P001", "timestamp", 0);

        when(esClient.delete(any(DeleteRequest.class))).thenReturn(mock(DeleteResponse.class));

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicAck(1L, false);
        verify(esClient).delete(any(DeleteRequest.class));
    }

    @Test
    void testHandleProblemListDelete() throws Exception {
        Map<String, Object> messageBody = Map.of(
                "operation", "delete", "entityType", "problem_list", "entityId", "PL001", "timestamp", 0);

        when(esClient.delete(any(DeleteRequest.class))).thenReturn(mock(DeleteResponse.class));

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicAck(1L, false);
        verify(esClient).delete(any(DeleteRequest.class));
    }

    // ======================== Failure / NACK ========================

    @Test
    void testOnMessageNackOnFailure() throws Exception {
        Map<String, Object> messageBody = Map.of(
                "operation", "create", "entityType", "problem", "entityId", "P001", "timestamp", 0);

        when(problemMapper.selectById("P001")).thenThrow(new RuntimeException("DB error"));

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicNack(1L, false, true);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    @Test
    void testOnMessageMissingFieldsShouldAck() throws Exception {
        Map<String, Object> messageBody = new HashMap<>();
        messageBody.put("operation", null);
        messageBody.put("entityType", null);
        messageBody.put("entityId", null);

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicAck(1L, false);
    }

    // ======================== Soft-deleted entity on create ========================

    @Test
    void testCreateProblemSoftDeleted() throws Exception {
        Map<String, Object> messageBody = Map.of(
                "operation", "create", "entityType", "problem", "entityId", "P001", "timestamp", 0);

        sampleProblem.setIsDeleted(1);
        when(problemMapper.selectById("P001")).thenReturn(sampleProblem);

        esSyncConsumer.onMessage(messageBody, channel, 1L);

        verify(channel).basicAck(1L, false);
        verify(esClient, never()).index(any(IndexRequest.class));
    }
    @Test
    void reconciliationDeletesMissingEntities() throws Exception {
        esSyncConsumer.handleUpdate("problem", "missing-problem");
        esSyncConsumer.handleUpdate("problem_list", "missing-list");
        verify(esClient, times(2)).delete(any(DeleteRequest.class));
    }
}
