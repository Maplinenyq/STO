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

/**
 * 启动时确保两个索引存在：
 * - 切片索引：正文 BM25 检索 + dense_vector 向量近邻（HNSW）
 * - 课件索引：课件名称/元数据的模糊搜索
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ElasticsearchIndexInitializer implements ApplicationRunner {

    private static final String CHUNK_MAPPING = """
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
                  "content":      { "type": "text", "analyzer": "cjk" },
                  "embedding":    {
                    "type": "dense_vector",
                    "dims": %d,
                    "index": true,
                    "similarity": "cosine",
                    "index_options": { "type": "hnsw", "m": 16, "ef_construction": 100 }
                  }
                }
              }
            }
            """;

    /** 已存在的旧索引补上向量字段：PUT mapping 可新增字段，重复执行幂等。 */
    private static final String CHUNK_VECTOR_MAPPING = """
            {
              "properties": {
                "embedding": {
                  "type": "dense_vector",
                  "dims": %d,
                  "index": true,
                  "similarity": "cosine",
                  "index_options": { "type": "hnsw", "m": 16, "ef_construction": 100 }
                }
              }
            }
            """;

    private static final String COURSEWARE_MAPPING = """
            {
              "settings": {
                "number_of_shards": 1,
                "number_of_replicas": 0,
                "analysis": {
                  "tokenizer": {
                    "ngram_tokenizer": {
                      "type": "ngram",
                      "min_gram": 1,
                      "max_gram": 2,
                      "token_chars": ["letter", "digit"]
                    }
                  },
                  "analyzer": {
                    "ngram_analyzer": {
                      "tokenizer": "ngram_tokenizer",
                      "filter": ["lowercase"]
                    }
                  }
                }
              },
              "mappings": {
                "properties": {
                  "id":         { "type": "long" },
                  "fileName":   {
                    "type": "text",
                    "analyzer": "cjk",
                    "fields": {
                      "ngram":   { "type": "text", "analyzer": "ngram_analyzer" },
                      "keyword": { "type": "keyword", "ignore_above": 256 }
                    }
                  },
                  "fileType":   { "type": "keyword" },
                  "courseId":   { "type": "long" },
                  "folderId":   { "type": "long" },
                  "slideCount": { "type": "integer" },
                  "viewCount":  { "type": "integer" },
                  "pinned":     { "type": "integer" },
                  "status":     { "type": "keyword" },
                  "createdAt":  { "type": "date", "format": "strict_date_optional_time||epoch_millis" }
                }
              }
            }
            """;

    private final ElasticsearchClient elasticsearchClient;

    @Value("${sto.vector.embedding-dims:1024}")
    private int dimensions;

    @Value("${sto.retrieval.index:courseware_chunk}")
    private String chunkIndexName;

    @Value("${sto.search.index:courseware}")
    private String coursewareIndexName;

    @Override
    public void run(ApplicationArguments args) {
        ensureIndices();
    }

    /** 幂等创建索引，供启动初始化与搜索索引回填前调用。 */
    public void ensureIndices() {
        createIfAbsent(chunkIndexName, CHUNK_MAPPING.formatted(dimensions));
        ensureChunkVectorMapping();
        createIfAbsent(coursewareIndexName, COURSEWARE_MAPPING);
    }

    /** 旧索引没有 dense_vector 字段时补齐，避免必须手动删索引重建。 */
    private void ensureChunkVectorMapping() {
        try {
            elasticsearchClient.indices().putMapping(mapping -> mapping
                    .index(chunkIndexName)
                    .withJson(new StringReader(CHUNK_VECTOR_MAPPING.formatted(dimensions))));
        } catch (Exception e) {
            log.warn("切片索引向量字段补齐失败: {}", e.getMessage());
        }
    }

    private void createIfAbsent(String indexName, String mapping) {
        try {
            boolean exists = elasticsearchClient.indices().exists(e -> e.index(indexName)).value();
            if (exists) {
                return;
            }
            CreateIndexRequest.Builder builder = new CreateIndexRequest.Builder().index(indexName);
            builder.withJson(new StringReader(mapping));
            elasticsearchClient.indices().create(builder.build());
            log.info("已创建 Elasticsearch 索引 {}", indexName);
        } catch (Exception e) {
            log.warn("Elasticsearch 索引 {} 初始化失败: {}", indexName, e.getMessage());
        }
    }
}
