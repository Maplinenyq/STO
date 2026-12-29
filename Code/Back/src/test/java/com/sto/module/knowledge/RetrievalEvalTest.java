package com.sto.module.knowledge;

import com.sto.module.knowledge.dto.RetrievedChunk;
import com.sto.module.knowledge.service.RetrievalService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * RAG 检索质量评测：用固定题库跑真实检索链路，输出 hit@5 与 MRR。
 *
 * 默认不执行（避免 mvn test 依赖外部中间件与 DashScope Key），需要时显式开启：
 * mvn -Dtest=RetrievalEvalTest -Drag.eval=true test
 *
 * 改造前后各跑一次，把 target/rag-eval-result.txt 的数字做对比即可量化收益。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {"sto.courseware.auto-import=false", "xxl.job.enabled=false"})
@EnabledIfSystemProperty(named = "rag.eval", matches = "true")
class RetrievalEvalTest {

    private static final Logger log = LoggerFactory.getLogger(RetrievalEvalTest.class);
    private static final int TOP_K = 5;
    private static final Path RESULT_FILE = Path.of("target", "rag-eval-result.txt");
    private static final List<EvalResult> RESULTS = Collections.synchronizedList(new ArrayList<>());

    @Autowired
    private RetrievalService retrievalService;

    static Stream<Arguments> cases() throws Exception {
        List<Arguments> list = new ArrayList<>();
        try (InputStream in = RetrievalEvalTest.class.getClassLoader().getResourceAsStream("rag-eval.csv")) {
            if (in == null) {
                throw new IllegalStateException("classpath 下找不到 rag-eval.csv");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                boolean header = true;
                while ((line = reader.readLine()) != null) {
                    if (header) {
                        header = false;
                        continue;
                    }
                    if (line.isBlank() || line.startsWith("#")) {
                        continue;
                    }
                    String[] parts = line.split(",", -1);
                    if (parts.length < 3) {
                        continue;
                    }
                    Set<Integer> pages = new LinkedHashSet<>();
                    for (String page : parts[2].split(";")) {
                        pages.add(Integer.parseInt(page.trim()));
                    }
                    list.add(Arguments.of(Long.parseLong(parts[0].trim()), parts[1].trim(), pages));
                }
            }
        }
        return list.stream();
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("cases")
    void evaluate(long courseId, String question, Set<Integer> expectedPages) {
        List<Integer> pages;
        try {
            pages = retrievalService.retrieve(courseId, question).stream()
                    .limit(TOP_K)
                    .map(RetrievedChunk::pageNo)
                    .toList();
        } catch (Exception e) {
            log.warn("检索异常: {} -> {}", question, e.getMessage());
            pages = List.of();
        }
        int rank = 0;
        for (int i = 0; i < pages.size(); i++) {
            if (expectedPages.contains(pages.get(i))) {
                rank = i + 1;
                break;
            }
        }
        int hit = rank > 0 ? 1 : 0;
        double reciprocalRank = hit == 1 ? 1.0 / rank : 0.0;
        RESULTS.add(new EvalResult(
                String.format("%d|%s|%s|%d|%s|%.4f", courseId, question,
                        expectedPages, hit, pages, reciprocalRank),
                hit, reciprocalRank));
        log.info("[{}] {} 期望页码={} 实际top{}={}",
                hit == 1 ? "命中" : "未中", question, expectedPages, TOP_K, pages);
    }

    @AfterAll
    static void report() throws Exception {
        int total = RESULTS.size();
        long hits = RESULTS.stream().mapToInt(EvalResult::hit).sum();
        double hitRate = total == 0 ? 0 : (double) hits / total;
        double mrr = RESULTS.stream().mapToDouble(EvalResult::reciprocalRank).average().orElse(0.0);

        StringBuilder out = new StringBuilder();
        out.append(String.format("题目=%d  hit@%d=%d (%.1f%%)  MRR=%.4f%n",
                total, TOP_K, hits, hitRate * 100, mrr));
        out.append("courseId|question|expectedPages|hit|topPages|reciprocalRank\n");
        RESULTS.forEach(result -> out.append(result.line()).append('\n'));

        Files.createDirectories(RESULT_FILE.getParent());
        Files.writeString(RESULT_FILE, out.toString(), StandardCharsets.UTF_8);
        log.info("评测汇总已写入 {}\n{}", RESULT_FILE, out);
    }

    private record EvalResult(String line, int hit, double reciprocalRank) {
    }
}
