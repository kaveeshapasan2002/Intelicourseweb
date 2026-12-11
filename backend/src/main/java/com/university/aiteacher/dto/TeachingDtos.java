package com.university.aiteacher.dto;

import com.university.aiteacher.entity.LearningMode;
import com.university.aiteacher.entity.MessageSender;
import com.university.aiteacher.entity.SessionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TeachingDtos {
    private TeachingDtos() {}

    public record CitationDto(
            UUID materialId,
            String documentName,
            String title,
            Integer lectureNumber,
            Integer pageNumber,
            String excerpt,
            Double score
    ) {}

    public record StartSessionRequest(
            @NotNull UUID subjectId,
            UUID lectureId,
            LearningMode learningMode,
            @Size(max = 250) String topic
    ) {}

    public record ChangeModeRequest(
            @NotNull LearningMode learningMode
    ) {}

    public record SendMessageRequest(
            @NotBlank @Size(max = 4000) String message
    ) {}

    public record ChatMessageResponse(
            UUID id,
            MessageSender sender,
            String content,
            List<CitationDto> citations,
            boolean groundedInMaterials,
            Instant createdAt
    ) {}

    public record SessionResponse(
            UUID id,
            UUID subjectId,
            String subjectCode,
            String subjectName,
            UUID lectureId,
            Integer lectureNumber,
            String lectureTitle,
            LearningMode learningMode,
            String topic,
            SessionStatus status,
            int messageCount,
            Instant startedAt,
            Instant lastActiveAt
    ) {}

    public record SessionDetailResponse(
            SessionResponse session,
            List<ChatMessageResponse> messages
    ) {}

    public record TeachingTurnResponse(
            ChatMessageResponse studentMessage,
            ChatMessageResponse aiMessage
    ) {}
}
