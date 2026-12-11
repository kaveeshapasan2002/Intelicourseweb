package com.university.aiteacher.rag;

import jakarta.annotation.PostConstruct;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.xslf.usermodel.*;
import org.springframework.ai.document.Document;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PptxDocumentExtractor {

    @PostConstruct
    void configureZipLimits() {
        // Vector drawings/equations (.emf/.wmf) in PowerPoint slides often compress below POI's 0.01 default ratio
        ZipSecureFile.setMinInflateRatio(0.001);
        ZipSecureFile.setMaxEntrySize(100L * 1024 * 1024);
    }

    public List<Document> extractSlides(Resource pptxResource) throws IOException {
        List<Document> slideDocs = new ArrayList<>();
        try (InputStream in = pptxResource.getInputStream();
             XMLSlideShow slideShow = new XMLSlideShow(in)) {

            List<XSLFSlide> slides = slideShow.getSlides();
            for (int i = 0; i < slides.size(); i++) {
                XSLFSlide slide = slides.get(i);
                int slideNumber = slide.getSlideNumber() > 0 ? slide.getSlideNumber() : (i + 1);

                StringBuilder text = new StringBuilder();
                extractShapesText(slide.getShapes(), text);

                // Include lecturer speaker notes when present
                XSLFNotes notes = slide.getNotes();
                if (notes != null) {
                    StringBuilder notesText = new StringBuilder();
                    extractShapesText(notes.getShapes(), notesText);
                    String cleanedNotes = notesText.toString().trim();
                    if (!cleanedNotes.isEmpty()) {
                        text.append("\n[Speaker Notes]\n").append(cleanedNotes).append("\n");
                    }
                }

                String slideContent = text.toString().trim();
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("page_number", slideNumber);
                metadata.put("source_format", "PPTX");
                slideDocs.add(new Document(slideContent, metadata));
            }
        }
        return slideDocs;
    }

    private void extractShapesText(List<XSLFShape> shapes, StringBuilder out) {
        if (shapes == null) return;
        for (XSLFShape shape : shapes) {
            if (shape instanceof XSLFTextShape textShape) {
                String content = textShape.getText();
                if (content != null && !content.isBlank()) {
                    out.append(content.trim()).append("\n");
                }
            } else if (shape instanceof XSLFTable table) {
                for (XSLFTableRow row : table.getRows()) {
                    List<String> cells = new ArrayList<>();
                    for (XSLFTableCell cell : row.getCells()) {
                        String cellText = cell.getText();
                        cells.add(cellText != null ? cellText.trim() : "");
                    }
                    String rowLine = String.join(" | ", cells).trim();
                    if (!rowLine.isEmpty()) {
                        out.append(rowLine).append("\n");
                    }
                }
            } else if (shape instanceof XSLFGroupShape group) {
                extractShapesText(group.getShapes(), out);
            }
        }
    }
}
