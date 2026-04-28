package com.example.system.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.*;
import co.elastic.clients.elasticsearch.indices.IndicesClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceImplTest {

    @Mock
    private ElasticsearchClient esClient;

    @InjectMocks
    private SearchServiceImpl searchService;

    // ---- Search Problems ----

    @Test
    @SuppressWarnings("unchecked")
    void testSearchProblemsSuccess() throws Exception {
        SearchResponse<Map> mockResponse = mock(SearchResponse.class);
        HitsMetadata<Map> hitsMetadata = mock(HitsMetadata.class);
        TotalHits totalHits = mock(TotalHits.class);

        when(totalHits.value()).thenReturn(2L);
        when(hitsMetadata.total()).thenReturn(totalHits);

        Map<String, Object> source1 = new LinkedHashMap<>();
        source1.put("title", "Two Sum");
        source1.put("difficulty", "easy");
        Map<String, Object> source2 = new LinkedHashMap<>();
        source2.put("title", "Three Sum");
        source2.put("difficulty", "medium");

        Hit<Map> hit1 = Hit.of(h -> h.index("problem").id("P001").source(source1));
        Hit<Map> hit2 = Hit.of(h -> h.index("problem").id("P002").source(source2));

        when(hitsMetadata.hits()).thenReturn(Arrays.asList(hit1, hit2));
        when(mockResponse.hits()).thenReturn(hitsMetadata);

        when(esClient.search(any(SearchRequest.class), eq(Map.class))).thenReturn(mockResponse);

        Map<String, Object> result = searchService.searchProblems("sum", null, null, 1, 10, "score");

        assertNotNull(result);
        assertEquals(2L, result.get("total"));
        List<Map<String, Object>> list = (List<Map<String, Object>>) result.get("list");
        assertEquals(2, list.size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSearchProblemsWithDifficultyFilter() throws Exception {
        SearchResponse<Map> mockResponse = mock(SearchResponse.class);
        HitsMetadata<Map> hitsMetadata = mock(HitsMetadata.class);
        TotalHits totalHits = mock(TotalHits.class);

        when(totalHits.value()).thenReturn(1L);
        when(hitsMetadata.total()).thenReturn(totalHits);

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("title", "Two Sum");
        source.put("difficulty", "easy");
        Hit<Map> hit = Hit.of(h -> h.index("problem").id("P001").source(source));
        when(hitsMetadata.hits()).thenReturn(Collections.singletonList(hit));
        when(mockResponse.hits()).thenReturn(hitsMetadata);

        when(esClient.search(any(SearchRequest.class), eq(Map.class))).thenReturn(mockResponse);

        Map<String, Object> result = searchService.searchProblems("sum", "easy", null, 1, 10, "score");

        assertNotNull(result);
        assertEquals(1L, result.get("total"));
    }

    @Test
    void testSearchProblemsEsException() throws Exception {
        when(esClient.search(any(SearchRequest.class), eq(Map.class)))
                .thenThrow(new RuntimeException("ES unavailable"));

        Map<String, Object> result = searchService.searchProblems("sum", null, null, 1, 10, "score");

        assertNotNull(result);
        assertEquals(0L, result.get("total"));
    }

    @Test
    void testSearchProblemsWithInvalidPageParams() {
        // Default to valid values
        Map<String, Object> result = searchService.searchProblems(null, null, null, -1, 200, "invalidSort");
        // Should still return empty/normalized result
        assertNotNull(result);
        assertTrue(result.containsKey("pageNum"));
        assertTrue(result.containsKey("pageSize"));
    }

    // ---- Suggest ----

    @Test
    void testSearchSuggestEmptyPrefix() {
        List<String> result = searchService.searchSuggest("");
        assertTrue(result.isEmpty());
    }

    @Test
    void testSearchSuggestNullPrefix() {
        List<String> result = searchService.searchSuggest(null);
        assertTrue(result.isEmpty());
    }

    // ---- Search Problem Lists ----

    @Test
    @SuppressWarnings("unchecked")
    void testSearchProblemListsSuccess() throws Exception {
        SearchResponse<Map> mockResponse = mock(SearchResponse.class);
        HitsMetadata<Map> hitsMetadata = mock(HitsMetadata.class);
        TotalHits totalHits = mock(TotalHits.class);

        when(totalHits.value()).thenReturn(1L);
        when(hitsMetadata.total()).thenReturn(totalHits);

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("name", "算法入门");
        source.put("type", "topic");
        Hit<Map> hit = Hit.of(h -> h.index("problem_list").id("PL001").source(source));
        when(hitsMetadata.hits()).thenReturn(Collections.singletonList(hit));
        when(mockResponse.hits()).thenReturn(hitsMetadata);

        when(esClient.search(any(SearchRequest.class), eq(Map.class))).thenReturn(mockResponse);

        Map<String, Object> result = searchService.searchProblemLists("算法", "topic", 1, 10);

        assertNotNull(result);
        assertEquals(1L, result.get("total"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSearchProblemListsNoKeyword() throws Exception {
        SearchResponse<Map> mockResponse = mock(SearchResponse.class);
        HitsMetadata<Map> hitsMetadata = mock(HitsMetadata.class);
        TotalHits totalHits = mock(TotalHits.class);

        when(totalHits.value()).thenReturn(3L);
        when(hitsMetadata.total()).thenReturn(totalHits);

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("name", "面试高频");
        source.put("type", "interview");
        Hit<Map> hit = Hit.of(h -> h.index("problem_list").id("PL001").source(source));
        when(hitsMetadata.hits()).thenReturn(Collections.singletonList(hit));
        when(mockResponse.hits()).thenReturn(hitsMetadata);

        when(esClient.search(any(SearchRequest.class), eq(Map.class))).thenReturn(mockResponse);

        Map<String, Object> result = searchService.searchProblemLists(null, "interview", 1, 10);

        assertNotNull(result);
        assertEquals(3L, result.get("total"));
    }
}
