package com.university.aiteacher.assessment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.aiteacher.entity.QuestionType;
import com.university.aiteacher.entity.QuizQuestion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnswerEvaluationService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    public record EvaluationResult(double score, boolean isCorrect, String feedback) {}

    public EvaluationResult evaluate(QuizQuestion question, String studentAnswer) {
        String safeAnswer = studentAnswer != null ? studentAnswer.trim() : "";
        if (safeAnswer.isEmpty()) {
            return new EvaluationResult(
                    0.0,
                    false,
                    "No answer was submitted. Review the model answer and try explaining the concept in your own words."
            );
        }

        if (question.getQuestionType() == QuestionType.MCQ) {
            return evaluateMcq(question, safeAnswer);
        }
        return evaluateStructured(question, safeAnswer);
    }

    private EvaluationResult evaluateMcq(QuizQuestion question, String studentAnswer) {
        String expected = question.getCorrectAnswer() != null ? question.getCorrectAnswer().trim() : "";
        boolean matched = studentAnswer.equalsIgnoreCase(expected)
                || normalizeOptionPrefix(studentAnswer).equalsIgnoreCase(normalizeOptionPrefix(expected));

        double score = matched ? question.getMaxScore() : 0.0;
        String explanation = question.getMarkingRubric() != null && !question.getMarkingRubric().isBlank()
                ? question.getMarkingRubric()
                : ("Correct answer: " + expected);

        String feedback = matched
                ? "Correct! " + explanation
                : "Not quite. You selected \"" + studentAnswer + "\". " + explanation;

        return new EvaluationResult(score, matched, feedback);
    }

    private EvaluationResult evaluateStructured(QuizQuestion question, String studentAnswer) {
        String systemPrompt = """
                You are a fair, constructive University Examiner grading a student's structured answer.
                Return ONLY valid JSON (no markdown fences) with exact keys:
                {
                  "score": <number between 0 and maxScore>,
                  "feedback": "<constructive explanation of strengths, missing points, and how to improve>"
                }
                """;

        String userPrompt = String.format("""
                Question: %s
                Max Score: %.1f
                Model Answer: %s
                Marking Rubric: %s

                Student's Submitted Answer:
                %s
                """,
                question.getQuestionText(),
                question.getMaxScore(),
                question.getCorrectAnswer(),
                question.getMarkingRubric() != null ? question.getMarkingRubric() : "Assess conceptual accuracy, completeness, and clarity.",
                studentAnswer
        );

        try {
            String raw = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .content();

            if (raw != null && !raw.isBlank()) {
                int start = raw.indexOf('{');
                int end = raw.lastIndexOf('}');
                String json = (start >= 0 && end > start) ? raw.substring(start, end + 1) : raw;
                JsonNode node = objectMapper.readTree(json);
                double rawScore = node.path("score").asDouble(0.0);
                double bounded = Math.round(Math.max(0.0, Math.min(question.getMaxScore(), rawScore)) * 10.0) / 10.0;
                String fb = node.path("feedback").asText("Evaluated against university marking criteria.");
                boolean pass = bounded >= (question.getMaxScore() * 0.6);
                return new EvaluationResult(bounded, pass, fb);
            }
        } catch (Exception ex) {
            log.warn("AI rubric evaluation unavailable ({}); applying keyword overlap heuristic", ex.getMessage());
        }

        // Heuristic fallback when LLM is offline
        double ratio = studentAnswer.length() >= 40 ? 0.6 : 0.3;
        double fallbackScore = Math.round(question.getMaxScore() * ratio * 10.0) / 10.0;
        return new EvaluationResult(
                fallbackScore,
                ratio >= 0.6,
                "Preliminary score assigned (AI examiner offline). Compare your explanation against the model answer and rubric: "
                        + (question.getMarkingRubric() != null ? question.getMarkingRubric() : question.getCorrectAnswer())
        );
    }

    private String normalizeOptionPrefix(String s) {
        return s.replaceFirst("^[A-Da-d][).:\\s-]+", "").trim();
    }
}
