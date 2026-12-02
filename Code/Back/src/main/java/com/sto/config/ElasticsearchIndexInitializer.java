package com.sto.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.StringReader;

@Slf4j
@Component
@RequiredArgsConstructor
public class ElasticsearchIndexInitializer implements ApplicationRunner {

    private static final String MAPPING = """
            {
              "settings": {
                "number_of_shards": 1,
                "number_of_replicas": 0
              },
              "mappings": {
                "properties": {
                  "chunkId":      { "type": "keyword" },
                  "courseId":     { "type": "long" },
                  "coursewareId": { "type": "long" },
                  "pageNo":       { "type": "integer" },
                  "chapter":      { "type": "text", "analyzer": "cjk" },
                  "content":      { "type": "text", "analyzer": "cjk" }
                }
              }
            }
            """;

    private final ElasticsearchClient elasticsearchClient;

    @Value("${sto.retrieval.index:courseware_chunk}")
    private String indexName;

    @Override
    public void run(ApplicationArguments args) {
        try {
            boolean exists = elasticsearchClient.indices().exists(e -> e.index(indexName)).value();
            if (exists) {
                return;
            }
            CreateIndexRequest.Builder builder = new CreateIndexRequest.Builder().index(indexName);
            builder.withJson(new StringReader(MAPPING));
            elasticsearchClient.indices().create(builder.build());
            log.info("已创建 Elasticsearch 索引 {}", indexName);
        } catch (Exception e) {
            log.warn("Elasticsearch 索引初始化失败，关键词召回将不可用: {}", e.getMessage());
        }
    }
}
