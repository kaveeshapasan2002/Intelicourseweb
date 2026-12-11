package com.university.aiteacher.dto;

import com.university.aiteacher.entity.MaterialType;
import com.university.aiteacher.entity.ProcessingStatus;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class MaterialDtos {
    private MaterialDtos() {}

    public record MaterialResponse(
            UUID id,
            UUID subjectId,
            String subjectCode,
            String subjectName,
            UUID lectureId,
            Integer lectureNumber,
            String lectureTitle,
            String uploadedByName,
            String title,
            String fileName,
            long fileSizeBytes,
            MaterialType materialType,
            ProcessingStatus processingStatus,
            String errorMessage,
            int pageCount,
            int chunkCount,
            boolean active,
            boolean deduplicated,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record MaterialStatusResponse(
            UUID id,
            ProcessingStatus processingStatus,
            int pageCount,
            int chunkCount,
            String errorMessage,
            Instant updatedAt
    ) {}

    public record MaterialUpdateRequest(
            @Size(max = 220) String title,
            MaterialType materialType,
            Boolean active
    ) {}
}
