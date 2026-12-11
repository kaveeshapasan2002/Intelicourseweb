package com.university.aiteacher.rag;

import com.university.aiteacher.entity.LearningMaterial;
import com.university.aiteacher.entity.ProcessingStatus;
import com.university.aiteacher.repository.LearningMaterialRepository;
import com.university.aiteacher.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentIngestionService {

    private final LearningMaterialRepository materialRepository;
    private final FileStorageService fileStorageService;
    private final PptxDocumentExtractor pptxDocumentExtractor;
    private final DocumentChunkingService chunkingService;
    private final EmbeddingService embeddingService;

    @Async("ingestionTaskExecutor")
    public void ingestAsync(UUID materialId) {
        ingestSync(materialId);
    }

    public void ingestSync(UUID materialId) {
        LearningMaterial material = materialRepository.findWithDetailsById(materialId).orElse(null);
        if (material == null) {
            log.warn("Material {} no longer exists; skipping ingestion", materialId);
            return;
        }

        try {
            material.setProcessingStatus(ProcessingStatus.PROCESSING);
            material.setErrorMessage(null);
            materialRepository.save(material);

            log.info("Starting document ingestion for materialId={}, file={}", materialId, material.getFileName());
            Resource fileResource = fileStorageService.loadAsResource(material.getStoragePath());

            boolean isPptx = material.getFileName() != null && material.getFileName().toLowerCase().endsWith(".pptx");
            List<Document> pages = isPptx
                    ? pptxDocumentExtractor.extractSlides(fileResource)
                    : new PagePdfDocumentReader(fileResource).get();
            int pageCount = pages.size();

            List<Document> chunks = chunkingService.chunkAndEnrich(pages, material);
            if (chunks.isEmpty()) {
                throw new IllegalStateException("No extractable text found in uploaded document (image-only slides/PDFs require OCR)");
            }

            // Replace any prior vectors for this material cleanly
            embeddingService.deleteByMaterialId(materialId);
            embeddingService.storeChunks(chunks);

            material.setPageCount(pageCount);
            material.setChunkCount(chunks.size());
            material.setProcessingStatus(ProcessingStatus.COMPLETED);
            material.setErrorMessage(null);
            materialRepository.save(material);

            log.info("Completed RAG ingestion for materialId={}: {} pages, {} chunks", materialId, pageCount, chunks.size());
        } catch (Exception ex) {
            log.error("RAG ingestion failed for materialId={}: {}", materialId, ex.getMessage(), ex);
            material.setProcessingStatus(ProcessingStatus.FAILED);
            material.setErrorMessage(truncate(ex.getMessage(), 1000));
            materialRepository.save(material);
        }
    }

    private String truncate(String msg, int maxLen) {
        if (msg == null) return "Unknown ingestion error";
        return msg.length() <= maxLen ? msg : msg.substring(0, maxLen);
    }
}
