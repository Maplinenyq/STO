package com.sto.module.knowledge.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Conflicts;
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

    /** 清掉该课件在切片索引里的旧文档：单页改动后页数变化，避免已删页的切片仍被召回。 */
    public void deleteByCoursewareId(Long coursewareId) {
        try {
            elasticsearchClient.deleteByQuery(delete -> delete
                    .index(indexName)
                    .query(query -> query.term(term -> term
                            .field("coursewareId")
                            .value(coursewareId)))
                    .conflicts(Conflicts.Proceed)
                    .refresh(true));
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.RETRIEVAL_FAILED, "清理 Elasticsearch 旧切片失败", e);
        }
    }

    public void bulkIndex(List<ChunkDocument> chunks) {
        if (chunks.isEmpty()) {
            return;
        }
        BulkRequest.Builder builder = new BulkRequest.Builder();
        for (ChunkDocument chunk : chunks) {
            EsChunkDoc document = new EsChunkDoc(chunk.getChunkId(), chunk.getCourseId(),
                    chunk.getCoursewareId(), chunk.getPageNo(), chunk.getChapter(),
                    chunk.getContent(), chunk.getEmbedding());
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
