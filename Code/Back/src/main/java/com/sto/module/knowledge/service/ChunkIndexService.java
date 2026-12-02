package com.sto.module.knowledge.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.knowledge.document.ChunkDocument;
import com.sto.module.knowledge.document.EsChunkDoc;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChunkIndexService {

    private final ElasticsearchClient elasticsearchClient;

    @Value("${sto.retrieval.index:courseware_chunk}")
    private String indexName;

    public void bulkIndex(List<ChunkDocument> chunks) {
        if (chunks.isEmpty()) {
            return;
        }
        BulkRequest.Builder builder = new BulkRequest.Builder();
        for (ChunkDocument chunk : chunks) {
            EsChunkDoc document = new EsChunkDoc(chunk.getChunkId(), chunk.getCourseId(),
                    chunk.getCoursewareId(), chunk.getPageNo(), chunk.getChapter(), chunk.getContent());
            builder.operations(operation -> operation.index(index -> index
                    .index(indexName)
                    .id(chunk.getChunkId())
                    .document(document)));
        }
        try {
            BulkResponse response = elasticsearchClient.bulk(builder.build());
            if (response.errors()) {
                long failed = response.items().stream()
                        .filter(item -> item.error() != null)
                        .count();
                throw new BusinessException(ErrorCode.RETRIEVAL_FAILED,
                        "有 " + failed + " 个切片写入 Elasticsearch 失败");
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.RETRIEVAL_FAILED, "写入 Elasticsearch 失败", e);
        }
    }
}
