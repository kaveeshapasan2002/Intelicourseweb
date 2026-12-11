package com.university.aiteacher.ai;

import com.university.aiteacher.dto.TeachingDtos.CitationDto;
import com.university.aiteacher.entity.*;
import com.university.aiteacher.rag.RetrievedContext;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PromptManagementServiceTest {

    private final PromptManagementService service = new PromptManagementService();

    @Test
    void shouldIncludeCourseMaterialsAndModeInstructions() {
        TeachingSession session = sampleSession(LearningMode.EXAM_PREP, KnowledgeLevel.ADVANCED);
        RetrievedContext ctx = new RetrievedContext(
                "[Source 1: lecture1.pdf | Lecture 1 | Page 4]\nBig-O notation describes upper bounds.",
                List.of(new CitationDto(UUID.randomUUID(), "lecture1.pdf", "Lecture 1", 1, 4, "Big-O", 0.91)),
                true,
                List.of()
        );

        String prompt = service.buildTeachingSystemPrompt(session, ctx);

        assertThat(prompt).contains("EXAM PREPARATION MODE");
        assertThat(prompt).contains("ADVANCED");
        assertThat(prompt).contains("Big-O notation describes upper bounds.");
        assertThat(prompt).contains("CS201 - Data Structures");
    }

    @Test
    void shouldWarnWhenNoMaterialsRetrieved() {
        TeachingSession session = sampleSession(LearningMode.LEARN, KnowledgeLevel.BEGINNER);
        String prompt = service.buildTeachingSystemPrompt(session, RetrievedContext.empty());

        assertThat(prompt).contains("LEARN MODE");
        assertThat(prompt).contains("BEGINNER");
        assertThat(prompt).contains("No matching chunks were retrieved");
        assertThat(prompt).contains("Supplementary Explanation");
    }

    private TeachingSession sampleSession(LearningMode mode, KnowledgeLevel level) {
        DegreeProgramme dp = DegreeProgramme.builder().code("BSC-CS").name("BSc Computer Science").build();
        User student = User.builder().fullName("Alex").role(Role.STUDENT).degreeProgramme(dp).knowledgeLevel(level).build();
        Subject subject = Subject.builder().code("CS201").name("Data Structures").semester(3).academicYear("2025/2026").build();
        Lecture lecture = Lecture.builder().subject(subject).lectureNumber(1).title("Asymptotic Analysis").build();
        return TeachingSession.builder()
                .student(student)
                .subject(subject)
                .lecture(lecture)
                .learningMode(mode)
                .topic("Big-O Notation")
                .build();
    }
}
