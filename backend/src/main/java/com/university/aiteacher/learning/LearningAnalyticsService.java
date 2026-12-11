package com.university.aiteacher.learning;

import com.university.aiteacher.dto.AnalyticsDtos.*;
import com.university.aiteacher.entity.*;
import com.university.aiteacher.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class LearningAnalyticsService {

    private final EnrollmentRepository enrollmentRepository;
    private final TeachingSessionRepository sessionRepository;
    private final QuizRepository quizRepository;
    private final StudentTopicMasteryRepository masteryRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final LearningMaterialRepository materialRepository;

    @Transactional(readOnly = true)
    public StudentProgressDashboardResponse getStudentProgress(UUID studentId) {
        List<Enrollment> enrollments = enrollmentRepository.findByStudentId(studentId);
        long totalSessions = sessionRepository.countByStudentId(studentId);
        long completedSessions = sessionRepository.countByStudentIdAndStatus(studentId, SessionStatus.COMPLETED);

        List<Quiz> submittedQuizzes = quizRepository.findByStudentIdAndStatus(studentId, QuizStatus.SUBMITTED);
        double avgQuizPct = submittedQuizzes.stream()
                .filter(q -> q.getMaxScore() > 0)
                .mapToDouble(q -> (q.getTotalScore() / q.getMaxScore()) * 100.0)
                .average()
                .orElse(0.0);

        List<TopicMasteryResponse> masteries = masteryRepository
                .findByStudentIdOrderByMasteryScoreAsc(studentId)
                .stream()
                .map(this::toMasteryResponse)
                .toList();

        List<TopicMasteryResponse> weakTopics = masteries.stream()
                .filter(m -> "WEAK".equals(m.strengthLevel()))
                .toList();

        List<TopicMasteryResponse> strongTopics = masteries.stream()
                .filter(m -> "STRONG".equals(m.strengthLevel()))
                .sorted(Comparator.comparingDouble(TopicMasteryResponse::masteryScore).reversed())
                .toList();

        List<StudyRecommendationResponse> recommendations = buildRecommendations(enrollments, masteries);

        return new StudentProgressDashboardResponse(
                enrollments.size(),
                totalSessions,
                completedSessions,
                submittedQuizzes.size(),
                Math.round(avgQuizPct * 10.0) / 10.0,
                masteries,
                weakTopics,
                strongTopics,
                recommendations
        );
    }

    @Transactional(readOnly = true)
    public AdminOverviewStatsResponse getAdminOverview() {
        long students = userRepository.countByRole(Role.STUDENT);
        long lecturers = userRepository.countByRole(Role.LECTURER);
        long subjects = subjectRepository.count();
        long totalMaterials = materialRepository.count();
        long indexed = materialRepository.countByProcessingStatus(ProcessingStatus.COMPLETED);
        long processing = materialRepository.countByProcessingStatus(ProcessingStatus.PENDING)
                + materialRepository.countByProcessingStatus(ProcessingStatus.PROCESSING);
        long failed = materialRepository.countByProcessingStatus(ProcessingStatus.FAILED);
        long sessions = sessionRepository.count();
        long quizzesCompleted = quizRepository.countByStatus(QuizStatus.SUBMITTED);

        return new AdminOverviewStatsResponse(
                students, lecturers, subjects, totalMaterials, indexed, processing, failed, sessions, quizzesCompleted
        );
    }

    private List<StudyRecommendationResponse> buildRecommendations(
            List<Enrollment> enrollments,
            List<TopicMasteryResponse> masteries
    ) {
        List<StudyRecommendationResponse> recs = new ArrayList<>();

        for (TopicMasteryResponse m : masteries) {
            if ("WEAK".equals(m.strengthLevel())) {
                recs.add(new StudyRecommendationResponse(
                        m.subjectId(),
                        m.subjectCode(),
                        m.lectureId(),
                        m.topicName(),
                        LearningMode.REVISION,
                        "Current mastery is " + Math.round(m.masteryScore()) + "%. Revisit foundational concepts before re-quizzing."
                ));
            } else if ("DEVELOPING".equals(m.strengthLevel()) && recs.size() < 4) {
                recs.add(new StudyRecommendationResponse(
                        m.subjectId(),
                        m.subjectCode(),
                        m.lectureId(),
                        m.topicName(),
                        LearningMode.PRACTICE,
                        "Good foundation (" + Math.round(m.masteryScore()) + "%). Practice applied exercises to reach mastery."
                ));
            }
            if (recs.size() >= 6) break;
        }

        // Recommend starting enrolled subjects that haven't been practiced yet
        Set<UUID> practicedSubjects = new HashSet<>();
        masteries.forEach(m -> practicedSubjects.add(m.subjectId()));

        for (Enrollment e : enrollments) {
            if (recs.size() >= 6) break;
            Subject s = e.getSubject();
            if (!practicedSubjects.contains(s.getId())) {
                recs.add(new StudyRecommendationResponse(
                        s.getId(),
                        s.getCode(),
                        null,
                        s.getName(),
                        LearningMode.LEARN,
                        "You are enrolled in " + s.getCode() + " but haven't started a guided teaching session yet."
                ));
            }
        }
        return recs;
    }

    private TopicMasteryResponse toMasteryResponse(StudentTopicMastery m) {
        String level = m.getMasteryScore() >= 75.0
                ? "STRONG"
                : m.getMasteryScore() >= 55.0
                ? "DEVELOPING"
                : "WEAK";
        return new TopicMasteryResponse(
                m.getId(),
                m.getSubject().getId(),
                m.getSubject().getCode(),
                m.getSubject().getName(),
                m.getLecture() != null ? m.getLecture().getId() : null,
                m.getTopicName(),
                m.getMasteryScore(),
                m.getSessionsCount(),
                m.getQuizAttempts(),
                m.getCorrectCount(),
                level,
                m.getLastPracticedAt()
        );
    }
}
