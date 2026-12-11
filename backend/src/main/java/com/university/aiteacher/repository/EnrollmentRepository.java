package com.university.aiteacher.repository;

import com.university.aiteacher.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    List<Enrollment> findByStudentId(UUID studentId);
    boolean existsByStudentIdAndSubjectId(UUID studentId, UUID subjectId);
    Optional<Enrollment> findByStudentIdAndSubjectId(UUID studentId, UUID subjectId);
    long countBySubjectId(UUID subjectId);
}
