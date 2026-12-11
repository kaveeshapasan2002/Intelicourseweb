package com.university.aiteacher.dto;

import com.university.aiteacher.entity.LearningMode;
import com.university.aiteacher.entity.QuestionType;
import com.university.aiteacher.entity.QuizStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AssessmentDtos {
    private AssessmentDtos() {}

    public record GenerateQuizRequest(
            @NotNull UUID subjectId,
            UUID lectureId,
            LearningMode mode,
            String topic,
            @Min(0) @Max(10) int mcqCount,
            @Min(0) @Max(5) int structuredCount
    ) {}

    public record AnswerSubmission(
            @NotNull UUID questionId,
            String answer
    ) {}

    public record SubmitQuizRequest(
            @NotEmpty @Valid List<AnswerSubmission> answers
    ) {}

    public record QuizQuestionResponse(
            UUID id,
            int questionOrder,
            QuestionType questionType,
            String questionText,
            List<String> options,
            String topicTag,
            double maxScore,
            String studentAnswer,
            String correctAnswer,
            Double score,
            Boolean isCorrect,
            String aiFeedback
    ) {}

    public record QuizResponse(
            UUID id,
            UUID subjectId,
            String subjectCode,
            String subjectName,
            UUID lectureId,
            String lectureTitle,
            String title,
            LearningMode mode,
            QuizStatus status,
            double totalScore,
            double maxScore,
            double percentage,
            Instant createdAt,
            Instant completedAt,
            List<QuizQuestionResponse> questions
    ) {}
}
