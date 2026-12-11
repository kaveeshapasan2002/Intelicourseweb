package com.university.aiteacher.assessment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.aiteacher.entity.QuestionType;
import com.university.aiteacher.entity.QuizQuestion;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ai.chat.client.ChatClient;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerEvaluationServiceTest {

    @Test
    void shouldGradeCorrectMcqDeterministically() {
        ChatClient chatClient = Mockito.mock(ChatClient.class);
        AnswerEvaluationService evaluator = new AnswerEvaluationService(chatClient, new ObjectMapper());

        QuizQuestion q = QuizQuestion.builder()
                .questionType(QuestionType.MCQ)
                .questionText("What is the worst-case time complexity of binary search?")
                .correctAnswer("O(log n)")
                .markingRubric("Binary search halves the search space each iteration.")
                .maxScore(1.0)
                .build();

        AnswerEvaluationService.EvaluationResult correct = evaluator.evaluate(q, "O(log n)");
        assertThat(correct.isCorrect()).isTrue();
        assertThat(correct.score()).isEqualTo(1.0);
        assertThat(correct.feedback()).contains("Correct!");

        AnswerEvaluationService.EvaluationResult wrong = evaluator.evaluate(q, "O(n)");
        assertThat(wrong.isCorrect()).isFalse();
        assertThat(wrong.score()).isEqualTo(0.0);
        assertThat(wrong.feedback()).contains("Not quite");
    }

    @Test
    void shouldReturnZeroForBlankAnswer() {
        ChatClient chatClient = Mockito.mock(ChatClient.class);
        AnswerEvaluationService evaluator = new AnswerEvaluationService(chatClient, new ObjectMapper());

        QuizQuestion q = QuizQuestion.builder()
                .questionType(QuestionType.STRUCTURED)
                .questionText("Explain deadlock prevention.")
                .correctAnswer("Break one of the four Coffman conditions.")
                .maxScore(5.0)
                .build();

        AnswerEvaluationService.EvaluationResult res = evaluator.evaluate(q, "   ");
        assertThat(res.isCorrect()).isFalse();
        assertThat(res.score()).isEqualTo(0.0);
    }
}
