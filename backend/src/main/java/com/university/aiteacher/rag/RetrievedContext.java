package com.university.aiteacher.rag;

import com.university.aiteacher.dto.TeachingDtos.CitationDto;
import org.springframework.ai.document.Document;

import java.util.List;

public record RetrievedContext(
        String formattedContext,
        List<CitationDto> citations,
        boolean groundedInMaterials,
        List<Document> documents
) {
    public static RetrievedContext empty() {
        return new RetrievedContext("", List.of(), false, List.of());
    }
}
