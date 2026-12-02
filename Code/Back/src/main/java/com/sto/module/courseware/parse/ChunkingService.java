package com.sto.module.courseware.parse;

import com.sto.module.courseware.entity.Courseware;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ChunkingService {

    private static final int CHUNK_SIZE = 500;
    private static final int OVERLAP = 50;

    /**
     * 按页切分，每片约 500 字，相邻片段重叠 50 字；chunkId 由课件、页码、序号组成，便于幂等覆盖。
     */
    public List<TextChunk> split(Courseware courseware, List<ParsedPage> pages) {
        List<TextChunk> chunks = new ArrayList<>();
        for (ParsedPage page : pages) {
            String text = normalize(page.text());
            if (text.isBlank()) {
                continue;
            }
            int index = 0;
            int start = 0;
            while (start < text.length()) {
                int end = Math.min(start + CHUNK_SIZE, text.length());
                String content = text.substring(start, end);
                String chunkId = courseware.getId() + "-" + page.pageNo() + "-" + index;
                chunks.add(new TextChunk(chunkId, page.pageNo(), page.title(), content));
                index++;
                if (end == text.length()) {
                    break;
                }
                start = end - OVERLAP;
            }
        }
        return chunks;
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }
}
