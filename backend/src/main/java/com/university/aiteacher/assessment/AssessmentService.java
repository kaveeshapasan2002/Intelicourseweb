package com.university.aiteacher.assessment;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.aiteacher.dto.AssessmentDtos.*;
import com.university.aiteacher.entity.*;
import com.university.aiteacher.exception.AccessDeniedDomainException;
import com.university.aiteacher.exception.BadRequestException;
import com.university.aiteacher.exception.ResourceNotFoundException;
import com.university.aiteacher.learning.ProgressTrackingService;
import com.university.aiteacher.repository.*;
import com.university.aiteacher.service.AcademicService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AssessmentService {

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final LectureRepository lectureRepository;
    private final AcademicService academicService;
    private final QuizGenerationService quizGenerationService;
    private final AnswerEvaluationService answerEvaluationService;
    private final ProgressTrackingService progressTrackingService;
    private final ObjectMapper objectMapper;

    @Transactional
    public QuizResponse generateQuiz(UUID userId, Role role, GenerateQuizRequest req) {
        if (req.mcqCount() + req.structuredCount() <= 0) {
            throw new BadRequestException("At least one MCQ or structured question is required");
        }
        academicService.assertCanAccessSubject(userId, role, req.subjectId());

        User student = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Subject subject = subjectRepository.findById(req.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found"));

        Lecture lecture = null;
        if (req.lectureId() != null) {
            lecture = lectureRepository.findById(req.lectureId())
                    .orElseThrow(() -> new ResourceNotFoundException("Lecture not found"));
            if (!lecture.getSubject().getId().equals(req.subjectId())) {
                throw new BadRequestException("Lecture does not belong to selected subject");
            }
        }

        LearningMode mode = req.mode() != null ? req.mode() : LearningMode.QUIZ;
        List<QuizGenerationService.GeneratedQuestionSpec> generated = quizGenerationService.generateQuestions(
                subject, lecture, mode, req.topic(), req.mcqCount(), req.structuredCount()
        );

        String titleTopic = (req.topic() != null && !req.topic().isBlank())
                ? req.topic().trim()
                : (lecture != null ? "Lecture " + lecture.getLectureNumber() + ": " + lecture.getTitle() : subject.getName());
        String quizTitle = (mode == LearningMode.EXAM_PREP ? "Exam Prep: " : "Quiz: ") + titleTopic;

        double maxScore = generated.stream().mapToDouble(QuizGenerationService.GeneratedQuestionSpec::maxScore).sum();

        Quiz quiz = quizRepository.save(Quiz.builder()
                .student(student)
                .subject(subject)
                .lecture(lecture)
                .title(quizTitle.length() > 240 ? quizTitle.substring(0, 240) : quizTitle)
                .mode(mode)
                .status(QuizStatus.IN_PROGRESS)
                .totalScore(0.0)
                .maxScore(maxScore)
                .build());

        List<QuizQuestion> savedQuestions = new ArrayList<>();
        int order = 1;
        for (QuizGenerationService.GeneratedQuestionSpec spec : generated) {
            QuizQuestion q = questionRepository.save(QuizQuestion.builder()
                    .quiz(quiz)
                    .questionOrder(order++)
                    .questionType(spec.questionType())
                    .questionText(spec.questionText())
                    .optionsJson(serializeOptions(spec.options()))
                    .correctAnswer(spec.correctAnswer())
                    .markingRubric(spec.markingRubric())
                    .topicTag(spec.topicTag())
                    .maxScore(spec.maxScore())
                    .build());
            savedQuestions.add(q);
        }

        return toQuizResponse(quiz, savedQuestions);
    }

    @Transactional
    public QuizResponse submitQuiz(UUID userId, UUID quizId, SubmitQuizRequest req) {
        Quiz quiz = loadOwnedQuiz(userId, quizId);
        if (quiz.getStatus() == QuizStatus.SUBMITTED) {
            throw new BadRequestException("This quiz has already been submitted");
        }

        List<QuizQuestion> questions = questionRepository.findByQuizIdOrderByQuestionOrderAsc(quizId);
        Map<UUID, String> answersByQuestion = new HashMap<>();
        for (AnswerSubmission sub : req.answers()) {
            answersByQuestion.put(sub.questionId(), sub.answer());
        }

        double totalScore = 0.0;
        for (QuizQuestion q : questions) {
            String studentAns = answersByQuestion.getOrDefault(q.getId(), "");
            AnswerEvaluationService.EvaluationResult eval = answerEvaluationService.evaluate(q, studentAns);

            q.setStudentAnswer(studentAns);
            q.setScore(eval.score());
            q.setIsCorrect(eval.isCorrect());
            q.setAiFeedback(eval.feedback());
            questionRepository.save(q);

            totalScore += eval.score();

            progressTrackingService.recordQuestionOutcome(
                    quiz.getStudent(),
                    quiz.getSubject(),
                    quiz.getLecture(),
                    q.getTopicTag(),
                    eval.score(),
                    q.getMaxScore()
            );
        }

        quiz.setTotalScore(Math.round(totalScore * 10.0) / 10.0);
        quiz.setStatus(QuizStatus.SUBMITTED);
        quiz.setCompletedAt(Instant.now());
        quiz = quizRepository.save(quiz);

        double pct = quiz.getMaxScore() > 0 ? (quiz.getTotalScore() / quiz.getMaxScore()) * 100.0 : 0.0;
        progressTrackingService.recordQuizCompletion(
                quiz.getStudent(), quiz.getSubject(), quiz.getLecture(), quiz.getTitle(), pct
        );

        return toQuizResponse(quiz, questions);
    }

    @Transactional(readOnly = true)
    public List<QuizResponse> listMyQuizzes(UUID userId, UUID subjectId) {
        List<Quiz> quizzes = subjectId != null
                ? quizRepository.findByStudentIdAndSubjectIdOrderByCreatedAtDesc(userId, subjectId)
                : quizRepository.findByStudentIdOrderByCreatedAtDesc(userId);
        return quizzes.stream()
                .map(q -> toQuizResponse(q, List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public QuizResponse getQuiz(UUID userId, UUID quizId) {
        Quiz quiz = loadOwnedQuiz(userId, quizId);
        List<QuizQuestion> questions = questionRepository.findByQuizIdOrderByQuestionOrderAsc(quizId);
        return toQuizResponse(quiz, questions);
    }

    private Quiz loadOwnedQuiz(UUID userId, UUID quizId) {
        Quiz quiz = quizRepository.findWithDetailsById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
        if (!quiz.getStudent().getId().equals(userId)) {
            throw new AccessDeniedDomainException("You do not have access to this quiz");
        }
        return quiz;
    }

    private QuizResponse toQuizResponse(Quiz quiz, List<QuizQuestion> questions) {
        boolean revealAnswers = quiz.getStatus() == QuizStatus.SUBMITTED;
        double pct = quiz.getMaxScore() > 0
                ? Math.round((quiz.getTotalScore() / quiz.getMaxScore()) * 1000.0) / 10.0
                : 0.0;

        List<QuizQuestionResponse> qResponses = questions.stream()
                .map(q -> new QuizQuestionResponse(
                        q.getId(),
                        q.getQuestionOrder(),
                        q.getQuestionType(),
                        q.getQuestionText(),
                        deserializeOptions(q.getOptionsJson()),
                        q.getTopicTag(),
                        q.getMaxScore(),
                        q.getStudentAnswer(),
                        revealAnswers ? q.getCorrectAnswer() : null,
                        revealAnswers ? q.getScore() : null,
                        revealAnswers ? q.getIsCorrect() : null,
                        revealAnswers ? q.getAiFeedback() : null
                ))
                .toList();

        return new QuizResponse(
                quiz.getId(),
                quiz.getSubject().getId(),
                quiz.getSubject().getCode(),
                quiz.getSubject().getName(),
                quiz.getLecture() != null ? quiz.getLecture().getId() : null,
                quiz.getLecture() != null ? quiz.getLecture().getTitle() : null,
                quiz.getTitle(),
                quiz.getMode(),
                quiz.getStatus(),
                quiz.getTotalScore(),
                quiz.getMaxScore(),
                pct,
                quiz.getCreatedAt(),
                quiz.getCompletedAt(),
                qResponses
        );
    }

    private String serializeOptions(List<String> options) {
        if (options == null || options.isEmpty()) return "[]";
        try {
            return objectMapper.writeValueAsString(options);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private List<String> deserializeOptions(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }
}
