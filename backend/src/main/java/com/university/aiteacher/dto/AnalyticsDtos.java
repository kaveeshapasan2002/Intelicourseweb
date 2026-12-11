package com.university.aiteacher.dto;

import com.university.aiteacher.entity.LearningMode;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record TopicMasteryResponse(
            UUID id,
            UUID subjectId,
            String subjectCode,
            String subjectName,
            UUID lectureId,
            String topicName,
            double masteryScore,
            int sessionsCount,
            int quizAttempts,
            int correctCount,
            String strengthLevel,
            Instant lastPracticedAt
    ) {}

    public record StudyRecommendationResponse(
            UUID subjectId,
            String subjectCode,
            UUID lectureId,
            String topic,
            LearningMode recommendedMode,
            String reason
    ) {}

    public record StudentProgressDashboardResponse(
            long enrolledSubjectsCount,
            long totalSessionsCount,
            long completedSessionsCount,
            long quizzesCompletedCount,
            double averageQuizPercentage,
            List<TopicMasteryResponse> topicMasteries,
            List<TopicMasteryResponse> weakTopics,
            List<TopicMasteryResponse> strongTopics,
            List<StudyRecommendationResponse> recommendations
    ) {}

    public record AdminOverviewStatsResponse(
            long totalStudents,
            long totalLecturers,
            long totalSubjects,
            long totalMaterials,
            long indexedMaterials,
            long processingMaterials,
            long failedMaterials,
            long totalTeachingSessions,
            long totalQuizzesCompleted
    ) {}
}
