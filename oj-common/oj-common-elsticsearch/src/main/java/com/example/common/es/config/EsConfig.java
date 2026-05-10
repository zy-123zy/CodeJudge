package com.example.common.es.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import jakarta.annotation.PreDestroy;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

/**
 * Elasticsearch 客户端配置
 */
@Configuration
public class EsConfig {

    private static final Logger log = LoggerFactory.getLogger(EsConfig.class);

    @Value("${spring.elasticsearch.uris:http://localhost:9200}")
    private String esUri;

    @Value("${spring.elasticsearch.username:}")
    private String username;

    @Value("${spring.elasticsearch.password:}")
    private String password;

    /** 持有 transport 引用，供 @PreDestroy 关闭 */
    private ElasticsearchTransport transport;

    /**
     * 创建 ElasticsearchClient Bean
     */
    @Bean
    public ElasticsearchClient elasticsearchClient() {
        HttpHost host = HttpHost.create(esUri);

        RestClientBuilder restClientBuilder = RestClient.builder(host);

        if (username != null && !username.isEmpty() && password != null && !password.isEmpty()) {
            CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
            credentialsProvider.setCredentials(
                    AuthScope.ANY,
                    new UsernamePasswordCredentials(username, password));
            restClientBuilder.setHttpClientConfigCallback(httpClientBuilder ->
                    httpClientBuilder.setDefaultCredentialsProvider(credentialsProvider));
        }

        RestClient restClient = restClientBuilder.build();
        this.transport = new RestClientTransport(restClient, new JacksonJsonpMapper());
        ElasticsearchClient client = new ElasticsearchClient(transport);

        log.info("ElasticsearchClient created, uri={}", esUri);
        return client;
    }

    /**
     * 应用关闭时释放 Elasticsearch 连接
     */
    @PreDestroy
    public void destroy() {
        if (transport != null) {
            try {
                transport.close();
                log.info("ElasticsearchTransport closed");
            } catch (IOException e) {
                log.error("ElasticsearchTransport close error", e);
            }
        }
    }
}
