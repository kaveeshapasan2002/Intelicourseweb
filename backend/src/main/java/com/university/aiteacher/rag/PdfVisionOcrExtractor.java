package com.university.aiteacher.rag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PdfVisionOcrExtractor {

    private static final int MAX_OCR_PAGES = 40;
    private static final float RENDER_DPI = 130f;

    private final ChatClient chatClient;

    private static final String OCR_PROMPT = """
            You are an expert university academic transcription engine.
            Transcribe ALL handwritten and printed text, headings, bullet points, mathematical equations (in clear LaTeX or readable math), tables, and diagram labels from this lecture note page.
            Do NOT add commentary or filler; output ONLY the accurately transcribed academic content in clean Markdown.
            If a page is genuinely blank, output an empty string.
            """;

    public List<Document> extractScannedPages(Resource pdfResource) throws IOException {
        byte[] pdfBytes;
        try (InputStream in = pdfResource.getInputStream()) {
            pdfBytes = in.readAllBytes();
        }

        List<Document> ocrDocs = new ArrayList<>();
        try (PDDocument pdDocument = Loader.loadPDF(pdfBytes)) {
            int totalPages = pdDocument.getNumberOfPages();
            int pagesToProcess = Math.min(totalPages, MAX_OCR_PAGES);
            PDFRenderer renderer = new PDFRenderer(pdDocument);

            log.info("Running multimodal Vision OCR on {} of {} scanned/handwritten PDF pages", pagesToProcess, totalPages);

            for (int pageIdx = 0; pageIdx < pagesToProcess; pageIdx++) {
                int pageNumber = pageIdx + 1;
                try {
                    BufferedImage image = renderer.renderImageWithDPI(pageIdx, RENDER_DPI, ImageType.RGB);
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    ImageIO.write(image, "jpg", baos);
                    byte[] jpegBytes = baos.toByteArray();

                    String transcribed = chatClient.prompt()
                            .user(u -> u.text(OCR_PROMPT)
                                    .media(MimeTypeUtils.IMAGE_JPEG, new ByteArrayResource(jpegBytes)))
                            .call()
                            .content();

                    String cleaned = transcribed != null ? transcribed.trim() : "";
                    Map<String, Object> metadata = new HashMap<>();
                    metadata.put("page_number", pageNumber);
                    metadata.put("source_format", "PDF_VISION_OCR");
                    ocrDocs.add(new Document(cleaned, metadata));
                    log.debug("Vision OCR transcribed page {}/{} ({} chars)", pageNumber, pagesToProcess, cleaned.length());
                } catch (Exception ex) {
                    log.warn("Vision OCR failed on page {}: {}", pageNumber, ex.getMessage());
                    Map<String, Object> metadata = new HashMap<>();
                    metadata.put("page_number", pageNumber);
                    ocrDocs.add(new Document("", metadata));
                }
            }
        }
        return ocrDocs;
    }
}
