package com.university.aiteacher.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.aiteacher.entity.LearningMode;
import com.university.aiteacher.entity.Lecture;
import com.university.aiteacher.entity.QuestionType;
import com.university.aiteacher.entity.Subject;
import com.university.aiteacher.rag.RagOrchestrationService;
import com.university.aiteacher.rag.RetrievedContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class QuizGenerationService {

    private final RagOrchestrationService ragOrchestrationService;
    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    public record GeneratedQuestionSpec(
            QuestionType questionType,
            String questionText,
            List<String> options,
            String correctAnswer,
            String markingRubric,
            String topicTag,
            double maxScore
    ) {}

    public List<GeneratedQuestionSpec> generateQuestions(
            Subject subject,
            Lecture lecture,
            LearningMode mode,
            String topic,
            int mcqCount,
            int structuredCount
    ) {
        String focusTopic = (topic != null && !topic.isBlank())
                ? topic.trim()
                : (lecture != null ? lecture.getTitle() : subject.getName());

        String query = subject.getName() + " " + focusTopic
                + (lecture != null && lecture.getDescription() != null ? " " + lecture.getDescription() : "");

        RetrievedContext context;
        try {
            context = ragOrchestrationService.retrieveAcademicContext(
                    query, subject.getId(), lecture != null ? lecture.getId() : null, 8, 0.45
            );
        } catch (Exception ex) {
            log.warn("RAG retrieval unavailable during quiz generation: {}", ex.getMessage());
            context = RetrievedContext.empty();
        }

        String systemPrompt = """
                You are a University Examiner designing rigorous academic assessments.
                Return ONLY a valid JSON array (no markdown fences, no commentary) of question objects.
                Each JSON object MUST have:
                - "questionType": "MCQ" or "STRUCTURED"
                - "questionText": string
                - "options": array of 4 clear answer strings for MCQ, or [] for STRUCTURED
                - "correctAnswer": exact matching option string for MCQ, or comprehensive model answer for STRUCTURED
                - "markingRubric": concise explanation for MCQ, or step-by-step marking criteria for STRUCTURED
                - "topicTag": short topic label (3-6 words)
                - "maxScore": 1 for MCQ, 5 for STRUCTURED

                Ground every question strictly in the provided university learning materials when available.
                """;

        String userPrompt = String.format("""
                Subject: %s - %s
                Lecture: %s
                Assessment Mode: %s
                Topic Focus: %s
                Required counts: %d MCQ questions and %d STRUCTURED questions.

                Retrieved University Course Materials:
                %s
                """,
                subject.getCode(),
                subject.getName(),
                lecture != null ? "Lecture " + lecture.getLectureNumber() + ": " + lecture.getTitle() : "All Lectures",
                mode != null ? mode.name() : LearningMode.QUIZ.name(),
                focusTopic,
                mcqCount,
                structuredCount,
                context.groundedInMaterials() ? context.formattedContext() : "[No uploaded PDF excerpts available — use standard university curriculum for this topic.]"
        );

        try {
            String raw = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .content();

            List<GeneratedQuestionSpec> parsed = parseQuestionsJson(raw, focusTopic);
            if (!parsed.isEmpty()) {
                return parsed;
            }
        } catch (Exception ex) {
            log.warn("LLM quiz generation failed ({}); generating fallback conceptual template", ex.getMessage());
        }

        return buildFallbackQuestions(subject, focusTopic, mcqCount, structuredCount);
    }

    private List<GeneratedQuestionSpec> parseQuestionsJson(String raw, String defaultTopic) throws Exception {
        if (raw == null || raw.isBlank()) return List.of();
        String cleaned = stripCodeFences(raw.trim());
        int start = cleaned.indexOf('[');
        int end = cleaned.lastIndexOf(']');
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1);
        }

        JsonNode array = objectMapper.readTree(cleaned);
        if (!array.isArray()) return List.of();

        List<GeneratedQuestionSpec> specs = new ArrayList<>();
        for (JsonNode node : array) {
            String typeStr = node.path("questionType").asText("MCQ").toUpperCase();
            QuestionType type = "STRUCTURED".equals(typeStr) ? QuestionType.STRUCTURED : QuestionType.MCQ;
            String qText = node.path("questionText").asText("").trim();
            if (qText.isEmpty()) continue;

            List<String> options = new ArrayList<>();
            JsonNode optsNode = node.path("options");
            if (optsNode.isArray()) {
                for (JsonNode o : optsNode) {
                    options.add(o.asText());
                }
            }
            String correct = node.path("correctAnswer").asText("").trim();
            String rubric = node.path("markingRubric").asText("").trim();
            String topicTag = node.path("topicTag").asText(defaultTopic).trim();
            double maxScore = node.path("maxScore").asDouble(type == QuestionType.MCQ ? 1.0 : 5.0);

            specs.add(new GeneratedQuestionSpec(type, qText, options, correct, rubric, topicTag, maxScore));
        }
        return specs;
    }

    private String stripCodeFences(String text) {
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            if (firstNewline > 0) text = text.substring(firstNewline + 1);
            if (text.endsWith("```")) text = text.substring(0, text.length() - 3);
        }
        return text.trim();
    }

    private List<GeneratedQuestionSpec> buildFallbackQuestions(
            Subject subject,
            String focusTopic,
            int mcqCount,
            int structuredCount
    ) {
        List<GeneratedQuestionSpec> fallback = new ArrayList<>();
        for (int i = 1; i <= mcqCount; i++) {
            fallback.add(new GeneratedQuestionSpec(
                    QuestionType.MCQ,
                    "[Offline Fallback Q" + i + "] Which study strategy best demonstrates conceptual mastery of \"" + focusTopic + "\" in " + subject.getCode() + "?",
                    List.of(
                            "Explaining the underlying mechanism, assumptions, and applying it to a novel problem",
                            "Memorizing definitions without understanding trade-offs",
                            "Skipping foundational prerequisites",
                            "Ignoring edge cases and constraints"
                    ),
                    "Explaining the underlying mechanism, assumptions, and applying it to a novel problem",
                    "Configure OPENAI_API_KEY and upload lecture PDFs to generate course-specific questions.",
                    focusTopic,
                    1.0
            ));
        }
        for (int i = 1; i <= structuredCount; i++) {
            fallback.add(new GeneratedQuestionSpec(
                    QuestionType.STRUCTURED,
                    "[Offline Fallback Structured Q" + i + "] Explain the core principles of \"" + focusTopic + "\" in " + subject.getName() + " and provide one practical example.",
                    List.of(),
                    "A complete answer defines the concept accurately, explains why it works step-by-step, and illustrates it with a concrete example.",
                    "2 marks: accurate definition; 2 marks: step-by-step reasoning; 1 mark: relevant example.",
                    focusTopic,
                    5.0
            ));
        }
        return fallback;
    }
}
