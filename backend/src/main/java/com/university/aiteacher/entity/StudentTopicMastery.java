package com.university.aiteacher.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_topic_mastery", uniqueConstraints = {
        @UniqueConstraint(name = "uq_student_subject_topic", columnNames = {"student_id", "subject_id", "topic_name"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentTopicMastery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lecture_id")
    private Lecture lecture;

    @Column(name = "topic_name", nullable = false, length = 200)
    private String topicName;

    @Column(name = "mastery_score", nullable = false)
    @Builder.Default
    private double masteryScore = 50.0;

    @Column(name = "sessions_count", nullable = false)
    @Builder.Default
    private int sessionsCount = 0;

    @Column(name = "quiz_attempts", nullable = false)
    @Builder.Default
    private int quizAttempts = 0;

    @Column(name = "correct_count", nullable = false)
    @Builder.Default
    private int correctCount = 0;

    @Column(name = "last_practiced_at", nullable = false)
    private Instant lastPracticedAt;

    @PrePersist
    void prePersist() {
        if (lastPracticedAt == null) lastPracticedAt = Instant.now();
    }
}
