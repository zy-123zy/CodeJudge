package com.example.job.handler;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.HitsMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * ES 对账修复 Handler 单元测试
 * <p>
 * 覆盖场景：MySQL 多 ES 少（补索引）、MySQL 少 ES 多（删文档）、
 * 两者一致、ES 客户端未配置跳过、ES 查询异常、MySQL 查询异常。
 */
@ExtendWith(MockitoExtension.class)
class EsReconciliationHandlerTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private ElasticsearchClient esClient;

    @InjectMocks
    private EsReconciliationHandler handler;

    @BeforeEach
    void setUp() {
        // 手动注入 esClient（因为是 @Autowired(required = false)）
        ReflectionTestUtils.setField(handler, "esClient", esClient);
    }

    // ==================== MySQL 多 ES 少（补索引）====================

    @Test
    @SuppressWarnings("unchecked")
    void testReindexMissing() throws Exception {
        // MySQL 有 3 条
        List<String> mysqlIds = List.of("P001", "P002", "P003");
        when(jdbcTemplate.queryForList("SELECT id FROM problem WHERE is_deleted = 0", String.class))
                .thenReturn(mysqlIds);

        // ES 只有 2 条（P003 缺失）
        SearchResponse<Map> mockResponse = mock(SearchResponse.class);
        HitsMetadata<Map> hits = mock(HitsMetadata.class);
        when(hits.hits()).thenReturn(List.of(
                hit("P001"), hit("P002")
        ));
        when(mockResponse.hits()).thenReturn(hits);
        when(mockResponse.scrollId()).thenReturn("scroll1");

        // scroll 继续返回空
        SearchResponse<Map> scrollResponse = mock(SearchResponse.class);
        HitsMetadata<Map> scrollHits = mock(HitsMetadata.class);
        when(scrollHits.hits()).thenReturn(List.of());
        when(scrollResponse.hits()).thenReturn(scrollHits);
        when(scrollResponse.scrollId()).thenReturn("scroll2");

        when(esClient.search(any(SearchRequest.class), eq(Map.class)))
                .thenReturn(mockResponse);
        when(esClient.scroll(any(), eq(Map.class)))
                .thenReturn(scrollResponse);

        // P003 题目详情
        Map<String, Object> problemMap = new HashMap<>();
        problemMap.put("id", "P003");
        problemMap.put("title", "Test Problem");
        problemMap.put("description", "desc");
        problemMap.put("difficulty", "medium");
        problemMap.put("pass_count", 0);
        problemMap.put("submit_count", 0);
        when(jdbcTemplate.queryForMap(anyString(), eq("P003"))).thenReturn(problemMap);
        when(jdbcTemplate.queryForList(anyString(), eq(String.class), eq("P003")))
                .thenReturn(List.of("DP", "Array"));

        handler.execute();

        // 验证补索引
        verify(esClient).index(any());
        verify(esClient).clearScroll(any());
    }

    // ==================== MySQL 少 ES 多（删文档）====================

    @Test
    @SuppressWarnings("unchecked")
    void testDeleteExtra() throws Exception {
        // MySQL 有 1 条
        when(jdbcTemplate.queryForList("SELECT id FROM problem WHERE is_deleted = 0", String.class))
                .thenReturn(List.of("P001"));

        // ES 有 2 条（P002 多余）
        SearchResponse<Map> mockResponse = mock(SearchResponse.class);
        HitsMetadata<Map> hits = mock(HitsMetadata.class);
        when(hits.hits()).thenReturn(List.of(
                hit("P001"), hit("P002")
        ));
        when(mockResponse.hits()).thenReturn(hits);
        when(mockResponse.scrollId()).thenReturn("scroll1");

        SearchResponse<Map> scrollResponse = mock(SearchResponse.class);
        HitsMetadata<Map> scrollHits = mock(HitsMetadata.class);
        when(scrollHits.hits()).thenReturn(List.of());
        when(scrollResponse.hits()).thenReturn(scrollHits);
        when(scrollResponse.scrollId()).thenReturn("scroll2");

        when(esClient.search(any(SearchRequest.class), eq(Map.class)))
                .thenReturn(mockResponse);
        when(esClient.scroll(any(), eq(Map.class)))
                .thenReturn(scrollResponse);

        handler.execute();

        // 验证删除 P002
        ArgumentCaptor<co.elastic.clients.elasticsearch.core.DeleteRequest> captor =
                ArgumentCaptor.forClass(co.elastic.clients.elasticsearch.core.DeleteRequest.class);
        verify(esClient).delete(any());
    }

    // ==================== 两者一致 ====================

    @Test
    @SuppressWarnings("unchecked")
    void testReconciliationConsistent() throws Exception {
        when(jdbcTemplate.queryForList("SELECT id FROM problem WHERE is_deleted = 0", String.class))
                .thenReturn(List.of("P001", "P002"));

        SearchResponse<Map> mockResponse = mock(SearchResponse.class);
        HitsMetadata<Map> hits = mock(HitsMetadata.class);
        when(hits.hits()).thenReturn(List.of(
                hit("P001"), hit("P002")
        ));
        when(mockResponse.hits()).thenReturn(hits);
        when(mockResponse.scrollId()).thenReturn("scroll1");

        SearchResponse<Map> scrollResponse = mock(SearchResponse.class);
        HitsMetadata<Map> scrollHits = mock(HitsMetadata.class);
        when(scrollHits.hits()).thenReturn(List.of());
        when(scrollResponse.hits()).thenReturn(scrollHits);
        when(scrollResponse.scrollId()).thenReturn("scroll2");

        when(esClient.search(any(SearchRequest.class), eq(Map.class)))
                .thenReturn(mockResponse);
        when(esClient.scroll(any(), eq(Map.class)))
                .thenReturn(scrollResponse);

        handler.execute();

        // 无补索引、无删除
        verify(esClient, never()).index(any());
        verify(esClient, never()).delete(any());
    }

    // ==================== ES 客户端未配置 ====================

    @Test
    void testEsClientNotConfigured() {
        // 模拟 ES 客户端未配置
        ReflectionTestUtils.setField(handler, "esClient", null);
        assertDoesNotThrow(() -> handler.execute());
        verify(jdbcTemplate, never()).queryForList(anyString(), eq(String.class));
    }

    // ==================== ES 查询异常 ====================

    @Test
    void testEsQueryException() throws Exception {
        when(jdbcTemplate.queryForList("SELECT id FROM problem WHERE is_deleted = 0", String.class))
                .thenReturn(List.of("P001", "P002"));

        when(esClient.search(any(SearchRequest.class), eq(Map.class)))
                .thenThrow(new RuntimeException("ES connection refused"));

        // 异常应被捕获，任务标记失败
        handler.execute();

        // 验证未执行删除/补索引
        verify(esClient, never()).index(any());
        verify(esClient, never()).delete(any());
    }

    // ==================== MySQL 查询异常 ====================

    @Test
    void testMysqlQueryException() {
        when(jdbcTemplate.queryForList("SELECT id FROM problem WHERE is_deleted = 0", String.class))
                .thenThrow(new RuntimeException("MySQL connection lost"));

        // 异常应被捕获
        handler.execute();
    }

    // ==================== Scroll 多页遍历 ====================

    @Test
    @SuppressWarnings("unchecked")
    void testScrollMultiplePages() throws Exception {
        when(jdbcTemplate.queryForList("SELECT id FROM problem WHERE is_deleted = 0", String.class))
                .thenReturn(List.of("P001"));

        // 第一页返回 1 条
        SearchResponse<Map> page1 = mock(SearchResponse.class);
        HitsMetadata<Map> hits1 = mock(HitsMetadata.class);
        when(hits1.hits()).thenReturn(List.of(hit("P001")));
        when(page1.hits()).thenReturn(hits1);
        when(page1.scrollId()).thenReturn("scroll1");

        // 第二页（scroll）返回空
        SearchResponse<Map> page2 = mock(SearchResponse.class);
        HitsMetadata<Map> hits2 = mock(HitsMetadata.class);
        when(hits2.hits()).thenReturn(List.of());
        when(page2.hits()).thenReturn(hits2);
        when(page2.scrollId()).thenReturn("scroll2");

        when(esClient.search(any(SearchRequest.class), eq(Map.class)))
                .thenReturn(page1);
        when(esClient.scroll(any(), eq(Map.class)))
                .thenReturn(page2);

        handler.execute();

        // 验证 scroll 被调用
        verify(esClient).scroll(any(), eq(Map.class));
        verify(esClient).clearScroll(any());
    }

    // ==================== Helper ====================

    @SuppressWarnings("unchecked")
    private co.elastic.clients.elasticsearch.core.search.Hit<Map> hit(String id) {
        co.elastic.clients.elasticsearch.core.search.Hit<Map> h = mock(co.elastic.clients.elasticsearch.core.search.Hit.class);
        when(h.id()).thenReturn(id);
        return h;
    }
}
