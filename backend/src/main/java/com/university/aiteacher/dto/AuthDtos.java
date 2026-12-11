package com.university.aiteacher.dto;

import com.university.aiteacher.entity.KnowledgeLevel;
import com.university.aiteacher.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank @Size(min = 2, max = 150) String fullName,
            UUID degreeProgrammeId,
            KnowledgeLevel knowledgeLevel
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UpdateProfileRequest(
            @NotBlank @Size(min = 2, max = 150) String fullName,
            UUID degreeProgrammeId,
            KnowledgeLevel knowledgeLevel
    ) {}

    public record UserProfileResponse(
            UUID id,
            String email,
            String fullName,
            Role role,
            UUID degreeProgrammeId,
            String degreeProgrammeName,
            KnowledgeLevel knowledgeLevel,
            Instant createdAt
    ) {}

    public record AuthResponse(
            String accessToken,
            String tokenType,
            long expiresInMs,
            UserProfileResponse user
    ) {}
}
