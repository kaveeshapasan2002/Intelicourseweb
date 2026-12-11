package com.university.aiteacher.rag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VectorRetrievalService {

    private final VectorStore vectorStore;
    private final RagProperties ragProperties;

    public List<Document> retrieve(String query, UUID subjectId, UUID lectureId) {
        return retrieve(query, subjectId, lectureId, ragProperties.getTopK(), ragProperties.getSimilarityThreshold());
    }

    public List<Document> retrieve(String query, UUID subjectId, UUID lectureId, int topK, double similarityThreshold) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        // First attempt lecture-scoped retrieval when a lecture is selected
        if (lectureId != null) {
            Filter.Expression lectureFilter = buildFilter(subjectId, lectureId);
            List<Document> lectureHits = executeSearch(query, topK, similarityThreshold, lectureFilter);
            if (!lectureHits.isEmpty()) {
                log.debug("Retrieved {} chunks scoped to subjectId={}, lectureId={}", lectureHits.size(), subjectId, lectureId);
                return lectureHits;
            }
            log.debug("No chunks matched lectureId={}; falling back to subject-wide active materials", lectureId);
        }

        Filter.Expression subjectFilter = buildFilter(subjectId, null);
        List<Document> subjectHits = executeSearch(query, topK, similarityThreshold, subjectFilter);
        log.debug("Retrieved {} chunks scoped to subjectId={}", subjectHits.size(), subjectId);
        return subjectHits;
    }

    private Filter.Expression buildFilter(UUID subjectId, UUID lectureId) {
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        FilterExpressionBuilder.Op base = b.and(
                b.eq("subjectId", subjectId.toString()),
                b.eq("active", true)
        );
        if (lectureId != null) {
            return b.and(base, b.eq("lectureId", lectureId.toString())).build();
        }
        return base.build();
    }

    private List<Document> executeSearch(String query, int topK, double threshold, Filter.Expression filter) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(threshold)
                .filterExpression(filter)
                .build();
        List<Document> results = vectorStore.similaritySearch(request);
        return results != null ? results : List.of();
    }
}
