package com.university.aiteacher.learning;

import com.university.aiteacher.entity.*;
import com.university.aiteacher.repository.LearningActivityLogRepository;
import com.university.aiteacher.repository.StudentTopicMasteryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ProgressTrackingService {

    private final StudentTopicMasteryRepository masteryRepository;
    private final LearningActivityLogRepository activityLogRepository;

    @Transactional
    public void recordSessionActivity(User student, Subject subject, Lecture lecture, String topic, String activityType) {
        String normalizedTopic = normalizeTopic(topic, lecture, subject);

        activityLogRepository.save(LearningActivityLog.builder()
                .student(student)
                .subject(subject)
                .lecture(lecture)
                .activityType(activityType)
                .topicName(normalizedTopic)
                .build());

        if ("SESSION_STARTED".equals(activityType) || "SESSION_COMPLETED".equals(activityType)) {
            StudentTopicMastery mastery = masteryRepository
                    .findByStudentIdAndSubjectIdAndTopicNameIgnoreCase(student.getId(), subject.getId(), normalizedTopic)
                    .orElseGet(() -> StudentTopicMastery.builder()
                            .student(student)
                            .subject(subject)
                            .lecture(lecture)
                            .topicName(normalizedTopic)
                            .masteryScore(50.0)
                            .sessionsCount(0)
                            .quizAttempts(0)
                            .correctCount(0)
                            .build());

            if ("SESSION_STARTED".equals(activityType)) {
                mastery.setSessionsCount(mastery.getSessionsCount() + 1);
            } else if ("SESSION_COMPLETED".equals(activityType)) {
                mastery.setMasteryScore(Math.min(100.0, mastery.getMasteryScore() + 5.0));
            }
            mastery.setLastPracticedAt(Instant.now());
            masteryRepository.save(mastery);
        }
    }

    @Transactional
    public void recordQuestionOutcome(
            User student,
            Subject subject,
            Lecture lecture,
            String topicTag,
            double score,
            double maxScore
    ) {
        if (maxScore <= 0) return;
        String normalizedTopic = normalizeTopic(topicTag, lecture, subject);
        double pct = Math.max(0.0, Math.min(100.0, (score / maxScore) * 100.0));

        StudentTopicMastery mastery = masteryRepository
                .findByStudentIdAndSubjectIdAndTopicNameIgnoreCase(student.getId(), subject.getId(), normalizedTopic)
                .orElseGet(() -> StudentTopicMastery.builder()
                        .student(student)
                        .subject(subject)
                        .lecture(lecture)
                        .topicName(normalizedTopic)
                        .masteryScore(pct)
                        .sessionsCount(0)
                        .quizAttempts(0)
                        .correctCount(0)
                        .build());

        int priorAttempts = mastery.getQuizAttempts();
        double updatedScore = priorAttempts == 0
                ? pct
                : (mastery.getMasteryScore() * 0.65) + (pct * 0.35);

        mastery.setQuizAttempts(priorAttempts + 1);
        if (pct >= 70.0) {
            mastery.setCorrectCount(mastery.getCorrectCount() + 1);
        }
        mastery.setMasteryScore(Math.round(updatedScore * 10.0) / 10.0);
        mastery.setLastPracticedAt(Instant.now());
        masteryRepository.save(mastery);
    }

    @Transactional
    public void recordQuizCompletion(User student, Subject subject, Lecture lecture, String title, double percentage) {
        activityLogRepository.save(LearningActivityLog.builder()
                .student(student)
                .subject(subject)
                .lecture(lecture)
                .activityType("QUIZ_SUBMITTED")
                .topicName(normalizeTopic(title, lecture, subject))
                .scorePercentage(percentage)
                .build());
    }

    private String normalizeTopic(String raw, Lecture lecture, Subject subject) {
        if (raw != null && !raw.isBlank()) {
            String trimmed = raw.trim();
            return trimmed.length() > 190 ? trimmed.substring(0, 190) : trimmed;
        }
        if (lecture != null) return lecture.getTitle();
        return subject.getName();
    }
}
