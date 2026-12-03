package com.sto.config;

import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.mapper.CoursewareMapper;
import com.sto.module.courseware.service.CoursewareSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 启动后异步把 MySQL 中的课件全量回填到搜索索引，保证 ES 丢失/重建后仍可搜索。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CoursewareSearchBackfill implements ApplicationRunner {

    private final CoursewareMapper coursewareMapper;
    private final CoursewareSearchService searchService;
    private final ElasticsearchIndexInitializer indexInitializer;

    @Override
    public void run(ApplicationArguments args) {
        CompletableFuture.runAsync(() -> {
            try {
                Thread.sleep(5000);
                indexInitializer.ensureIndices();
                List<Courseware> all = coursewareMapper.selectList(null);
                all.forEach(searchService::index);
                log.info("课件搜索索引回填完成，共 {} 条", all.size());
            } catch (Exception e) {
                log.warn("课件搜索索引回填失败: {}", e.getMessage());
            }
        });
    }
}
