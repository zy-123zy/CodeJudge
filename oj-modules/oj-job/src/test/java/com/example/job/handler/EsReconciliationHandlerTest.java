package com.example.job.handler;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import com.example.system.mq.consumer.EsSyncConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import java.util.Map;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class EsReconciliationHandlerTest {
    @Test
    void refreshesExistingAndMissingDocumentsForBothIndexes() throws Exception {
        var jdbc = mock(JdbcTemplate.class);
        var es = mock(ElasticsearchClient.class);
        var sync = mock(EsSyncConsumer.class);
        var handler = new EsReconciliationHandler();
        ReflectionTestUtils.setField(handler, "jdbcTemplate", jdbc);
        ReflectionTestUtils.setField(handler, "esClient", es);
        ReflectionTestUtils.setField(handler, "esSyncConsumer", sync);
        when(jdbc.queryForList(anyString(), eq(String.class), eq(""), eq(500)))
                .thenReturn(List.of("existing", "missing"), List.of("list"));
        SearchResponse<Map> empty = SearchResponse.of(r -> r.took(0).timedOut(false)
                .shards(s -> s.total(1).successful(1).failed(0))
                .hits(h -> h.hits(List.of(co.elastic.clients.elasticsearch.core.search.Hit.<Map>of(
                        hit -> hit.index("problem").id("orphan"))))));
        when(es.search(any(SearchRequest.class), eq(Map.class))).thenReturn(empty);
        handler.execute();
        verify(sync).handleUpdate("problem", "existing");
        verify(sync).handleUpdate("problem", "missing");
        verify(sync).handleUpdate("problem_list", "list");
        verify(sync).handleUpdate("problem", "orphan");
        verify(sync).handleUpdate("problem_list", "orphan");
        verify(es).search(argThat((SearchRequest r) -> r.index().equals(List.of("problem"))), eq(Map.class));
        verify(es).search(argThat((SearchRequest r) -> r.index().equals(List.of("problem_list"))), eq(Map.class));
    }
}
