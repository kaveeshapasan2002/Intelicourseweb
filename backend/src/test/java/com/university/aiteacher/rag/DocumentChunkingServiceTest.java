package com.university.aiteacher.rag;

import com.university.aiteacher.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentChunkingServiceTest {

    @Test
    void shouldPreserveAcademicMetadataAcrossChunks() {
        RagProperties props = new RagProperties();
        props.setChunkSize(200);
        props.setMinChunkSizeChars(20);
        props.setMinChunkLengthToEmbed(5);

        DocumentChunkingService service = new DocumentChunkingService(props);

        UUID subjectId = UUID.randomUUID();
        UUID lectureId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();

        Subject subject = Subject.builder().id(subjectId).code("CS305").name("Operating Systems").build();
        Lecture lecture = Lecture.builder().id(lectureId).subject(subject).lectureNumber(2).title("Deadlocks").build();
        LearningMaterial material = LearningMaterial.builder()
                .id(materialId)
                .subject(subject)
                .lecture(lecture)
                .title("Lecture 2 Deadlock Slides")
                .fileName("os_lec2.pdf")
                .materialType(MaterialType.LECTURE_SLIDES)
                .active(true)
                .build();

        Document page = new Document(
                "A deadlock occurs when four Coffman conditions hold simultaneously: mutual exclusion, hold and wait, no preemption, and circular wait.",
                Map.of("page_number", 7)
        );

        List<Document> chunks = service.chunkAndEnrich(List.of(page), material);

        assertThat(chunks).isNotEmpty();
        Map<String, Object> meta = chunks.getFirst().getMetadata();
        assertThat(meta.get("materialId")).isEqualTo(materialId.toString());
        assertThat(meta.get("subjectId")).isEqualTo(subjectId.toString());
        assertThat(meta.get("lectureId")).isEqualTo(lectureId.toString());
        assertThat(meta.get("lectureNumber")).isEqualTo(2);
        assertThat(meta.get("pageNumber")).isEqualTo(7);
        assertThat(meta.get("documentName")).isEqualTo("os_lec2.pdf");
        assertThat(meta.get("active")).isEqualTo(true);
    }
}
