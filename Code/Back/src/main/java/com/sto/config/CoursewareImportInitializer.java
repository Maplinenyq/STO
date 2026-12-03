package com.sto.config;

import com.sto.module.courseware.dto.CoursewareImportResult;
import com.sto.module.courseware.service.CoursewareImportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/**
 * 启动时提示课件导入目录；若开启自动导入，则延迟几秒后扫描一次（异步，不阻塞启动）。
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class CoursewareImportInitializer {

    private final CoursewareImportService importService;

    @Value("${sto.courseware.auto-import:true}")
    private boolean autoImport;

    @Bean
    public ApplicationRunner autoImportCoursewares() {
        return args -> {
            Path dir = importService.importDirectory();
            log.info("课件导入目录：{}（把 PPT/PDF 放入此目录，启动时自动导入或调用 /api/coursewares/import 手动导入）", dir);
            if (!autoImport) {
                return;
            }
            CompletableFuture.runAsync(() -> {
                try {
                    Thread.sleep(5000);
                    CoursewareImportResult result = importService.importFromDirectory(null, null);
                    log.info("启动自动导入课件：导入 {}，跳过 {}，明细 {}",
                            result.imported(), result.skipped(), result.messages());
                } catch (Exception e) {
                    log.warn("启动自动导入课件失败：{}", e.getMessage());
                }
            });
        };
    }
}
