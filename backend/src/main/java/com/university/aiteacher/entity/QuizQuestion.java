package com.university.aiteacher.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "quiz_questions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @Column(name = "question_order", nullable = false)
    private int questionOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 32)
    private QuestionType questionType;

    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT")
    private String questionText;

    @Column(name = "options_json", columnDefinition = "TEXT")
    private String optionsJson;

    @Column(name = "correct_answer", nullable = false, columnDefinition = "TEXT")
    private String correctAnswer;

    @Column(name = "marking_rubric", columnDefinition = "TEXT")
    private String markingRubric;

    @Column(name = "topic_tag", length = 200)
    private String topicTag;

    @Column(name = "max_score", nullable = false)
    @Builder.Default
    private double maxScore = 1.0;

    @Column(name = "student_answer", columnDefinition = "TEXT")
    private String studentAnswer;

    private Double score;

    @Column(name = "is_correct")
    private Boolean isCorrect;

    @Column(name = "ai_feedback", columnDefinition = "TEXT")
    private String aiFeedback;
}
