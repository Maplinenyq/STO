package com.sto.module.knowledge.dto;

public record RetrievedChunk(String chunkId, String content, int pageNo, String chapter,
                             Long coursewareId, double score) {
}
