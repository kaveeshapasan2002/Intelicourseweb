package com.university.aiteacher.rag;

import com.university.aiteacher.entity.LearningMaterial;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DocumentChunkingService {

    private final RagProperties ragProperties;

    public List<Document> chunkAndEnrich(List<Document> pageDocuments, LearningMaterial material) {
        TokenTextSplitter splitter = new TokenTextSplitter(
                ragProperties.getChunkSize(),
                ragProperties.getMinChunkSizeChars(),
                ragProperties.getMinChunkLengthToEmbed(),
                ragProperties.getMaxNumChunks(),
                true
        );

        List<Document> enrichedChunks = new ArrayList<>();
        int chunkIndex = 0;

        for (int i = 0; i < pageDocuments.size(); i++) {
            Document pageDoc = pageDocuments.get(i);
            String text = pageDoc.getText();
            if (text == null || text.isBlank()) {
                continue;
            }
            Object rawPage = pageDoc.getMetadata().getOrDefault("page_number", i + 1);
            int pageNumber = parsePageNumber(rawPage, i + 1);

            List<Document> splitDocs = splitter.split(List.of(pageDoc));
            for (Document chunk : splitDocs) {
                String chunkText = chunk.getText();
                if (chunkText == null || chunkText.isBlank()) {
                    continue;
                }
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("materialId", material.getId().toString());
                metadata.put("documentName", material.getFileName());
                metadata.put("title", material.getTitle());
                metadata.put("subjectId", material.getSubject().getId().toString());
                metadata.put("subjectCode", material.getSubject().getCode());
                metadata.put("subjectName", material.getSubject().getName());
                if (material.getLecture() != null) {
                    metadata.put("lectureId", material.getLecture().getId().toString());
                    metadata.put("lectureNumber", material.getLecture().getLectureNumber());
                    metadata.put("lectureTitle", material.getLecture().getTitle());
                } else {
                    metadata.put("lectureId", "NONE");
                    metadata.put("lectureNumber", 0);
                    metadata.put("lectureTitle", "General Subject Material");
                }
                metadata.put("pageNumber", pageNumber);
                metadata.put("materialType", material.getMaterialType().name());
                metadata.put("chunkIndex", chunkIndex++);
                metadata.put("active", material.isActive());

                enrichedChunks.add(new Document(chunkText.trim(), metadata));
            }
        }
        return enrichedChunks;
    }

    private int parsePageNumber(Object rawPage, int fallback) {
        if (rawPage instanceof Number n) {
            return n.intValue();
        }
        if (rawPage != null) {
            try {
                return Integer.parseInt(rawPage.toString());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }
}
