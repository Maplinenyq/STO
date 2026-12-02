package com.sto.module.knowledge.service;

import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private static final int BATCH_SIZE = 10;

    private final EmbeddingModel embeddingModel;

    @Value("${sto.vector.embedding-dims:1024}")
    private int dimensions;

    public List<float[]> embedAll(List<String> texts) {
        List<float[]> result = new ArrayList<>(texts.size());
        for (int from = 0; from < texts.size(); from += BATCH_SIZE) {
            List<String> batch = texts.subList(from, Math.min(from + BATCH_SIZE, texts.size()));
            List<float[]> vectors;
            try {
                vectors = embeddingModel.embed(batch);
            } catch (Exception e) {
                throw new BusinessException(ErrorCode.EMBEDDING_FAILED, "课件向量化失败", e);
            }
            for (float[] vector : vectors) {
                checkDimensions(vector);
                result.add(vector);
            }
        }
        if (result.size() != texts.size()) {
            throw new BusinessException(ErrorCode.EMBEDDING_FAILED, "向量数量与文本数量不一致");
        }
        return result;
    }

    public float[] embed(String text) {
        float[] vector;
        try {
            vector = embeddingModel.embed(text);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.EMBEDDING_FAILED, "问题向量化失败", e);
        }
        checkDimensions(vector);
        return vector;
    }

    private void checkDimensions(float[] vector) {
        if (vector == null || vector.length != dimensions) {
            throw new BusinessException(ErrorCode.EMBEDDING_FAILED,
                    "Embedding 维度与配置不一致，期望 " + dimensions + " 维");
        }
    }
}
