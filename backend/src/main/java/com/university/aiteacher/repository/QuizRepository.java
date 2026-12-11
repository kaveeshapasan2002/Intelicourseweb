package com.university.aiteacher.repository;

import com.university.aiteacher.entity.Quiz;
import com.university.aiteacher.entity.QuizStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuizRepository extends JpaRepository<Quiz, UUID> {

    @EntityGraph(attributePaths = {"subject", "lecture", "student"})
    Optional<Quiz> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"subject", "lecture"})
    List<Quiz> findByStudentIdOrderByCreatedAtDesc(UUID studentId);

    @EntityGraph(attributePaths = {"subject", "lecture"})
    List<Quiz> findByStudentIdAndSubjectIdOrderByCreatedAtDesc(UUID studentId, UUID subjectId);

    List<Quiz> findByStudentIdAndStatus(UUID studentId, QuizStatus status);

    long countByStatus(QuizStatus status);
}
