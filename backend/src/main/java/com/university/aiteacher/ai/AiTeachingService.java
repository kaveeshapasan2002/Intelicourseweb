package com.university.aiteacher.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.aiteacher.dto.TeachingDtos.*;
import com.university.aiteacher.entity.*;
import com.university.aiteacher.exception.AccessDeniedDomainException;
import com.university.aiteacher.exception.BadRequestException;
import com.university.aiteacher.exception.ResourceNotFoundException;
import com.university.aiteacher.learning.ProgressTrackingService;
import com.university.aiteacher.rag.RagOrchestrationService;
import com.university.aiteacher.rag.RagProperties;
import com.university.aiteacher.rag.RetrievedContext;
import com.university.aiteacher.repository.*;
import com.university.aiteacher.service.AcademicService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiTeachingService {

    private final TeachingSessionRepository sessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final LectureRepository lectureRepository;
    private final AcademicService academicService;
    private final RagOrchestrationService ragOrchestrationService;
    private final PromptManagementService promptManagementService;
    private final ProgressTrackingService progressTrackingService;
    private final RagProperties ragProperties;
    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    @Transactional
    public SessionDetailResponse startSession(UUID userId, Role role, StartSessionRequest req) {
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

        LearningMode mode = req.learningMode() != null ? req.learningMode() : LearningMode.LEARN;
        String topic = (req.topic() != null && !req.topic().isBlank())
                ? req.topic().trim()
                : (lecture != null ? lecture.getTitle() : subject.getName());

        TeachingSession session = TeachingSession.builder()
                .student(student)
                .subject(subject)
                .lecture(lecture)
                .learningMode(mode)
                .topic(topic)
                .status(SessionStatus.ACTIVE)
                .messageCount(0)
                .build();

        session = sessionRepository.save(session);

        // Retrieve initial lecture context and generate AI Teacher's opening guidance
        String seedQuery = buildSeedQuery(subject, lecture, topic);
        RetrievedContext retrieved = safeRetrieve(seedQuery, subject.getId(), lecture != null ? lecture.getId() : null);

        String systemPrompt = promptManagementService.buildTeachingSystemPrompt(session, retrieved);
        String openingPrompt = promptManagementService.buildOpeningPrompt(session);

        String aiReply = callLlmSafely(systemPrompt, List.of(), openingPrompt, session, retrieved);

        ChatMessage welcomeMsg = chatMessageRepository.save(ChatMessage.builder()
                .session(session)
                .sender(MessageSender.AI_TEACHER)
                .content(aiReply)
                .citationsJson(serializeCitations(retrieved.citations()))
                .groundedInMaterials(retrieved.groundedInMaterials())
                .build());

        session.setMessageCount(1);
        session.setLastActiveAt(Instant.now());
        sessionRepository.save(session);

        progressTrackingService.recordSessionActivity(student, subject, lecture, topic, "SESSION_STARTED");

        return new SessionDetailResponse(toSessionResponse(session), List.of(toMessageResponse(welcomeMsg)));
    }

    @Transactional
    public TeachingTurnResponse sendMessage(UUID userId, Role role, UUID sessionId, SendMessageRequest req) {
        TeachingSession session = loadOwnedSession(userId, sessionId);
        academicService.assertCanAccessSubject(userId, role, session.getSubject().getId());

        // Load recent conversation window BEFORE persisting current user message
        List<ChatMessage> recentDesc = chatMessageRepository.findBySessionIdOrderByCreatedAtDesc(
                sessionId, PageRequest.of(0, ragProperties.getConversationHistoryLimit())
        );
        List<ChatMessage> recentChronological = new ArrayList<>(recentDesc);
        Collections.reverse(recentChronological);

        ChatMessage studentMsg = chatMessageRepository.save(ChatMessage.builder()
                .session(session)
                .sender(MessageSender.STUDENT)
                .content(req.message().trim())
                .groundedInMaterials(false)
                .build());

        // Enrich retrieval query with session topic for short follow-ups ("give an example", "why?")
        String retrievalQuery = buildRetrievalQuery(session, req.message().trim());
        UUID lectureId = session.getLecture() != null ? session.getLecture().getId() : null;
        RetrievedContext retrieved = safeRetrieve(retrievalQuery, session.getSubject().getId(), lectureId);

        String systemPrompt = promptManagementService.buildTeachingSystemPrompt(session, retrieved);
        List<Message> historyMessages = recentChronological.stream()
                .map(m -> m.getSender() == MessageSender.STUDENT
                        ? (Message) new UserMessage(m.getContent())
                        : (Message) new AssistantMessage(m.getContent()))
                .toList();

        String aiContent = callLlmSafely(systemPrompt, historyMessages, req.message().trim(), session, retrieved);

        ChatMessage aiMsg = chatMessageRepository.save(ChatMessage.builder()
                .session(session)
                .sender(MessageSender.AI_TEACHER)
                .content(aiContent)
                .citationsJson(serializeCitations(retrieved.citations()))
                .groundedInMaterials(retrieved.groundedInMaterials())
                .build());

        session.setMessageCount(session.getMessageCount() + 2);
        session.setLastActiveAt(Instant.now());
        sessionRepository.save(session);

        progressTrackingService.recordSessionActivity(
                session.getStudent(), session.getSubject(), session.getLecture(), session.getTopic(), "MESSAGE_SENT"
        );

        return new TeachingTurnResponse(toMessageResponse(studentMsg), toMessageResponse(aiMsg));
    }

    @Transactional
    public SessionResponse changeMode(UUID userId, UUID sessionId, LearningMode mode) {
        TeachingSession session = loadOwnedSession(userId, sessionId);
        session.setLearningMode(mode);
        session.setLastActiveAt(Instant.now());
        return toSessionResponse(sessionRepository.save(session));
    }

    @Transactional
    public SessionResponse completeSession(UUID userId, UUID sessionId) {
        TeachingSession session = loadOwnedSession(userId, sessionId);
        session.setStatus(SessionStatus.COMPLETED);
        session.setLastActiveAt(Instant.now());
        TeachingSession saved = sessionRepository.save(session);
        progressTrackingService.recordSessionActivity(
                saved.getStudent(), saved.getSubject(), saved.getLecture(), saved.getTopic(), "SESSION_COMPLETED"
        );
        return toSessionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> listMySessions(UUID userId, UUID subjectId) {
        List<TeachingSession> sessions = subjectId != null
                ? sessionRepository.findByStudentIdAndSubjectIdOrderByLastActiveAtDesc(userId, subjectId)
                : sessionRepository.findByStudentIdOrderByLastActiveAtDesc(userId);
        return sessions.stream().map(this::toSessionResponse).toList();
    }

    @Transactional(readOnly = true)
    public SessionDetailResponse getSessionDetail(UUID userId, UUID sessionId) {
        TeachingSession session = loadOwnedSession(userId, sessionId);
        List<ChatMessageResponse> messages = chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)
                .stream()
                .map(this::toMessageResponse)
                .toList();
        return new SessionDetailResponse(toSessionResponse(session), messages);
    }

    private TeachingSession loadOwnedSession(UUID userId, UUID sessionId) {
        TeachingSession session = sessionRepository.findWithDetailsById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Teaching session not found"));
        if (!session.getStudent().getId().equals(userId)) {
            throw new AccessDeniedDomainException("You do not have access to this teaching session");
        }
        return session;
    }

    private RetrievedContext safeRetrieve(String query, UUID subjectId, UUID lectureId) {
        try {
            return ragOrchestrationService.retrieveAcademicContext(query, subjectId, lectureId);
        } catch (Exception ex) {
            log.warn("Vector retrieval skipped/failed (check OPENAI_API_KEY & pgvector): {}", ex.getMessage());
            return RetrievedContext.empty();
        }
    }

    private String callLlmSafely(
            String systemPrompt,
            List<Message> history,
            String userPrompt,
            TeachingSession session,
            RetrievedContext retrieved
    ) {
        try {
            var spec = chatClient.prompt().system(systemPrompt);
            if (!history.isEmpty()) {
                spec = spec.messages(history);
            }
            String reply = spec.user(userPrompt).call().content();
            return (reply != null && !reply.isBlank()) ? reply : "I couldn't formulate a response. Please try rephrasing your question.";
        } catch (Exception ex) {
            log.error("LLM call failed for session {}: {}", session.getId(), ex.getMessage());
            String sourceHint = retrieved.groundedInMaterials()
                    ? "\n\n*(Note: " + retrieved.citations().size() + " relevant university source chunks were retrieved.)*"
                    : "";
            return "⚠️ **AI Teacher Connection Notice:** I could not reach the configured OpenAI model (`"
                    + ex.getMessage() + "`). Please verify that a valid `OPENAI_API_KEY` is configured in your environment and restart the backend."
                    + sourceHint;
        }
    }

    private String buildSeedQuery(Subject subject, Lecture lecture, String topic) {
        StringBuilder q = new StringBuilder(subject.getName());
        if (lecture != null) {
            q.append(" ").append(lecture.getTitle());
            if (lecture.getDescription() != null) q.append(" ").append(lecture.getDescription());
        }
        if (topic != null && !topic.isBlank()) {
            q.append(" ").append(topic);
        }
        return q.toString();
    }

    private String buildRetrievalQuery(TeachingSession session, String studentMessage) {
        if (studentMessage.length() < 45 && session.getTopic() != null) {
            return session.getTopic() + " - " + studentMessage;
        }
        return studentMessage;
    }

    private String serializeCitations(List<CitationDto> citations) {
        if (citations == null || citations.isEmpty()) return "[]";
        try {
            return objectMapper.writeValueAsString(citations);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private List<CitationDto> deserializeCitations(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private SessionResponse toSessionResponse(TeachingSession s) {
        return new SessionResponse(
                s.getId(),
                s.getSubject().getId(),
                s.getSubject().getCode(),
                s.getSubject().getName(),
                s.getLecture() != null ? s.getLecture().getId() : null,
                s.getLecture() != null ? s.getLecture().getLectureNumber() : null,
                s.getLecture() != null ? s.getLecture().getTitle() : null,
                s.getLearningMode(),
                s.getTopic(),
                s.getStatus(),
                s.getMessageCount(),
                s.getStartedAt(),
                s.getLastActiveAt()
        );
    }

    private ChatMessageResponse toMessageResponse(ChatMessage m) {
        return new ChatMessageResponse(
                m.getId(),
                m.getSender(),
                m.getContent(),
                deserializeCitations(m.getCitationsJson()),
                m.isGroundedInMaterials(),
                m.getCreatedAt()
        );
    }
}
