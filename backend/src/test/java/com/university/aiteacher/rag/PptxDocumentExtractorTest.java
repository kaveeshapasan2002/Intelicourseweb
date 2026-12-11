package com.university.aiteacher.rag;

import org.apache.poi.xslf.usermodel.*;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.core.io.ByteArrayResource;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PptxDocumentExtractorTest {

    private final PptxDocumentExtractor extractor = new PptxDocumentExtractor();

    @Test
    void shouldExtractSlideTextTablesAndSlideNumbers() throws Exception {
        byte[] pptxBytes;
        try (XMLSlideShow ppt = new XMLSlideShow();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            XSLFSlide slide1 = ppt.createSlide();
            XSLFTextBox box1 = slide1.createTextBox();
            box1.setText("Anomaly Detection uses Gaussian distributions to detect outliers.");

            XSLFSlide slide2 = ppt.createSlide();
            XSLFTextBox box2 = slide2.createTextBox();
            box2.setText("Collaborative Filtering predicts user ratings.");
            XSLFTable table = slide2.createTable(1, 2);
            table.getCell(0, 0).setText("Method");
            table.getCell(0, 1).setText("Use Case");

            ppt.write(out);
            pptxBytes = out.toByteArray();
        }

        List<Document> docs = extractor.extractSlides(new ByteArrayResource(pptxBytes));

        assertThat(docs).hasSize(2);
        assertThat(docs.get(0).getText()).contains("Anomaly Detection");
        assertThat(docs.get(0).getMetadata().get("page_number")).isEqualTo(1);
        assertThat(docs.get(1).getText()).contains("Collaborative Filtering");
        assertThat(docs.get(1).getText()).contains("Method | Use Case");
        assertThat(docs.get(1).getMetadata().get("page_number")).isEqualTo(2);
    }
}
