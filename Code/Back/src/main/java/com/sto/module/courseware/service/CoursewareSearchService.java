package com.sto.module.courseware.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.courseware.document.CoursewareSearchDoc;
import com.sto.module.courseware.dto.CoursewareSearchResult;
import com.sto.module.courseware.entity.Courseware;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * 课件元数据搜索索引：写入、删除与检索。
 * 索引失败不影响主业务（MySQL 已提交），只记录告警。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoursewareSearchService {

    private static final String FIELD_FILE_NAME = "fileName";
    private static final String FIELD_FILE_NAME_NGRAM = "fileName.ngram";

    private final ElasticsearchClient elasticsearchClient;
    private final CoursewareTitleService titleService;

    @Value("${sto.search.index:courseware}")
    private String indexName;

    public void index(Courseware courseware) {
        if (courseware == null || courseware.getId() == null) {
            return;
        }
        try {
            elasticsearchClient.index(i -> i
                    .index(indexName)
                    .id(String.valueOf(courseware.getId()))
                    .document(toDocument(courseware)));
        } catch (Exception e) {
            log.warn("课件 {} 写入搜索索引失败: {}", courseware.getId(), e.getMessage());
        }
    }

    public void delete(Long coursewareId) {
        if (coursewareId == null) {
            return;
        }
        try {
            elasticsearchClient.delete(d -> d.index(indexName).id(String.valueOf(coursewareId)));
        } catch (Exception e) {
            log.warn("课件 {} 删除搜索索引失败: {}", coursewareId, e.getMessage());
        }
    }

    public CoursewareSearchResult search(String keyword, Long courseId, Long folderId,
                                         long current, long size) {
        int from = (int) Math.max(0, (current - 1) * size);
        int pageSize = (int) Math.max(1, size);
        String q = keyword == null ? "" : keyword.trim();
        boolean hasKeyword = !q.isEmpty();

        BoolQuery.Builder bool = new BoolQuery.Builder();
        if (courseId != null) {
            bool.filter(f -> f.term(t -> t.field("courseId").value(courseId)));
        }
        if (folderId != null) {
            bool.filter(f -> f.term(t -> t.field("folderId").value(folderId)));
        }
        if (hasKeyword) {
            // cjk 分词负责中文词，ngram 子字段兜底单字/中缀匹配；AND 保证所有词元都命中
            bool.must(m -> m.multiMatch(mm -> mm
                    .query(q)
                    .operator(Operator.And)
                    .fields(FIELD_FILE_NAME, FIELD_FILE_NAME_NGRAM)));
        }

        var builder = new co.elastic.clients.elasticsearch.core.SearchRequest.Builder()
                .index(indexName)
                .from(from)
                .size(pageSize)
                .query(qb -> qb.bool(bool.build()));
        if (!hasKeyword) {
            // 无关键词时置顶优先，再按导入时间倒序，与列表页保持一致
            builder.sort(s -> s.field(f -> f.field("pinned").order(SortOrder.Desc)))
                    .sort(s -> s.field(f -> f.field("createdAt").order(SortOrder.Desc)));
        }

        try {
            SearchResponse<CoursewareSearchDoc> response =
                    elasticsearchClient.search(builder.build(), CoursewareSearchDoc.class);
            List<CoursewareSearchDoc> records = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(Objects::nonNull)
                    .toList();
            records.forEach(record -> {
                CoursewareTitleService.DeckMeta meta = titleService.read(record.getId());
                if (meta != null) {
                    record.setAiTitle(meta.title());
                    record.setAiSubtitle(meta.subtitle());
                }
            });
            long total = response.hits().total() == null
                    ? records.size()
                    : response.hits().total().value();
            return new CoursewareSearchResult(records, total);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.RETRIEVAL_FAILED, "课件搜索失败", e);
        }
    }

    private CoursewareSearchDoc toDocument(Courseware courseware) {
        return new CoursewareSearchDoc(
                courseware.getId(),
                courseware.getFileName(),
                courseware.getFileType(),
                courseware.getCourseId(),
                courseware.getFolderId(),
                courseware.getSlideCount() == null ? 0 : courseware.getSlideCount(),
                courseware.getViewCount() == null ? 0 : courseware.getViewCount(),
                Boolean.TRUE.equals(courseware.getPinned()) ? 1 : 0,
                courseware.getStatus(),
                courseware.getCreatedAt() == null ? null : courseware.getCreatedAt().toString(),
                null,
                null);
    }
}
