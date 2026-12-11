package com.university.aiteacher.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AcademicDtos {
    private AcademicDtos() {}

    public record FacultyRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 150) String name
    ) {}

    public record FacultyResponse(UUID id, String code, String name, Instant createdAt) {}

    public record DegreeProgrammeRequest(
            @NotNull UUID facultyId,
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 150) String name
    ) {}

    public record DegreeProgrammeResponse(
            UUID id,
            UUID facultyId,
            String facultyName,
            String code,
            String name,
            Instant createdAt
    ) {}

    public record SubjectRequest(
            @NotNull UUID degreeProgrammeId,
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 180) String name,
            @Min(1) int semester,
            @NotBlank @Size(max = 20) String academicYear,
            String description
    ) {}

    public record SubjectResponse(
            UUID id,
            UUID degreeProgrammeId,
            String degreeProgrammeName,
            String facultyName,
            String code,
            String name,
            int semester,
            String academicYear,
            String description,
            boolean enrolled,
            long lectureCount,
            Instant createdAt
    ) {}

    public record LectureRequest(
            @NotNull UUID subjectId,
            @Min(1) int lectureNumber,
            @NotBlank @Size(max = 200) String title,
            String description
    ) {}

    public record LectureResponse(
            UUID id,
            UUID subjectId,
            String subjectCode,
            String subjectName,
            int lectureNumber,
            String title,
            String description,
            Instant createdAt
    ) {}

    public record EnrollmentResponse(
            UUID id,
            UUID studentId,
            UUID subjectId,
            String subjectCode,
            String subjectName,
            Instant enrolledAt
    ) {}
}
