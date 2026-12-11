package com.university.aiteacher.rag;

import com.university.aiteacher.dto.TeachingDtos.CitationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class RagOrchestrationService {

    private final VectorRetrievalService vectorRetrievalService;

    public RetrievedContext retrieveAcademicContext(String query, UUID subjectId, UUID lectureId) {
        List<Document> docs = vectorRetrievalService.retrieve(query, subjectId, lectureId);
        return buildContext(docs);
    }

    public RetrievedContext retrieveAcademicContext(String query, UUID subjectId, UUID lectureId, int topK, double threshold) {
        List<Document> docs = vectorRetrievalService.retrieve(query, subjectId, lectureId, topK, threshold);
        return buildContext(docs);
    }

    private RetrievedContext buildContext(List<Document> docs) {
        if (docs == null || docs.isEmpty()) {
            return RetrievedContext.empty();
        }

        StringBuilder contextBuilder = new StringBuilder();
        List<CitationDto> citations = new ArrayList<>();
        Set<String> seenCitations = new HashSet<>();

        for (int i = 0; i < docs.size(); i++) {
            Document doc = docs.get(i);
            Map<String, Object> meta = doc.getMetadata();

            UUID materialId = parseUuid(meta.get("materialId"));
            String docName = stringMeta(meta, "documentName", "Course Material");
            String title = stringMeta(meta, "title", docName);
            Integer lectureNumber = intMeta(meta, "lectureNumber");
            Integer pageNumber = intMeta(meta, "pageNumber");
            Double score = extractScore(doc);
            String text = doc.getText() != null ? doc.getText().trim() : "";

            contextBuilder.append("[Source ").append(i + 1).append(": ")
                    .append(docName);
            if (lectureNumber != null && lectureNumber > 0) {
                contextBuilder.append(" | Lecture ").append(lectureNumber);
            }
            if (pageNumber != null && pageNumber > 0) {
                contextBuilder.append(" | Page ").append(pageNumber);
            }
            contextBuilder.append("]\n")
                    .append(text)
                    .append("\n\n");

            String dedupKey = materialId + ":" + pageNumber;
            if (seenCitations.add(dedupKey)) {
                String excerpt = text.length() > 220 ? text.substring(0, 220).trim() + "..." : text;
                citations.add(new CitationDto(
                        materialId,
                        docName,
                        title,
                        (lectureNumber != null && lectureNumber > 0) ? lectureNumber : null,
                        (pageNumber != null && pageNumber > 0) ? pageNumber : null,
                        excerpt,
                        score
                ));
            }
        }

        return new RetrievedContext(contextBuilder.toString().trim(), citations, true, docs);
    }

    private UUID parseUuid(Object raw) {
        if (raw == null) return null;
        try {
            return UUID.fromString(raw.toString());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String stringMeta(Map<String, Object> meta, String key, String fallback) {
        Object val = meta.get(key);
        return val != null && !val.toString().isBlank() ? val.toString() : fallback;
    }

    private Integer intMeta(Map<String, Object> meta, String key) {
        Object val = meta.get(key);
        if (val instanceof Number n) return n.intValue();
        if (val != null) {
            try {
                return Integer.parseInt(val.toString());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Double extractScore(Document doc) {
        if (doc.getScore() != null) {
            return Math.round(doc.getScore() * 1000.0) / 1000.0;
        }
        Object dist = doc.getMetadata().get("distance");
        if (dist instanceof Number n) {
            double sim = Math.max(0.0, 1.0 - n.doubleValue());
            return Math.round(sim * 1000.0) / 1000.0;
        }
        return null;
    }
}
