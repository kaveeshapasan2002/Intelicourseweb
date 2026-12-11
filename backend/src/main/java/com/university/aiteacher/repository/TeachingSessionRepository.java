package com.university.aiteacher.repository;

import com.university.aiteacher.entity.SessionStatus;
import com.university.aiteacher.entity.TeachingSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeachingSessionRepository extends JpaRepository<TeachingSession, UUID> {

    @EntityGraph(attributePaths = {"subject", "lecture", "student", "student.degreeProgramme"})
    Optional<TeachingSession> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"subject", "lecture"})
    List<TeachingSession> findByStudentIdOrderByLastActiveAtDesc(UUID studentId);

    @EntityGraph(attributePaths = {"subject", "lecture"})
    List<TeachingSession> findByStudentIdAndSubjectIdOrderByLastActiveAtDesc(UUID studentId, UUID subjectId);

    long countByStudentId(UUID studentId);

    long countByStudentIdAndStatus(UUID studentId, SessionStatus status);
}
