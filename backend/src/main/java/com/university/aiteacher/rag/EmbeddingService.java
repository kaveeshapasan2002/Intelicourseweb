package com.university.aiteacher.rag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmbeddingService {

    private static final int BATCH_SIZE = 50;

    private final VectorStore vectorStore;

    public void storeChunks(List<Document> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return;
        }
        for (int i = 0; i < chunks.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, chunks.size());
            List<Document> batch = chunks.subList(i, end);
            vectorStore.add(batch);
            log.debug("Stored embedding batch {}-{} of {}", i + 1, end, chunks.size());
        }
    }

    public void deleteByMaterialId(UUID materialId) {
        Filter.Expression expr = new FilterExpressionBuilder()
                .eq("materialId", materialId.toString())
                .build();
        vectorStore.delete(expr);
        log.info("Removed existing vector embeddings for materialId={}", materialId);
    }
}
