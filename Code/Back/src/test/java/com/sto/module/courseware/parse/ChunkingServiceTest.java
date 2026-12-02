package com.sto.module.courseware.parse;

import com.sto.module.courseware.entity.Courseware;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChunkingServiceTest {

    private final ChunkingService chunkingService = new ChunkingService();

    @Test
    void shouldSplitPageIntoOverlappingChunks() {
        Courseware courseware = new Courseware();
        courseware.setId(1L);
        String text = "知".repeat(1200);

        List<TextChunk> chunks = chunkingService.split(courseware,
                List.of(new ParsedPage(1, "第一章", text)));

        assertThat(chunks).hasSize(3);
        assertThat(chunks.get(0).chunkId()).isEqualTo("1-1-0");
        assertThat(chunks.get(0).content()).hasSize(500);
        assertThat(chunks.get(0).chapter()).isEqualTo("第一章");
        assertThat(chunks.get(2).content()).hasSize(300);
    }

    @Test
    void shouldSkipBlankPages() {
        Courseware courseware = new Courseware();
        courseware.setId(2L);

        List<TextChunk> chunks = chunkingService.split(courseware,
                List.of(new ParsedPage(1, "", "   "), new ParsedPage(2, "", "内容")));

        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).pageNo()).isEqualTo(2);
    }
}
