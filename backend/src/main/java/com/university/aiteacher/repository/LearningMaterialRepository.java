package com.university.aiteacher.repository;

import com.university.aiteacher.entity.LearningMaterial;
import com.university.aiteacher.entity.ProcessingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LearningMaterialRepository extends JpaRepository<LearningMaterial, UUID> {
    @EntityGraph(attributePaths = {"subject", "lecture", "uploadedBy"})
    Optional<LearningMaterial> findWithDetailsById(UUID id);
    List<LearningMaterial> findBySubjectIdOrderByCreatedAtDesc(UUID subjectId);
    List<LearningMaterial> findBySubjectIdAndActiveTrueOrderByCreatedAtDesc(UUID subjectId);
    List<LearningMaterial> findByLectureIdOrderByCreatedAtDesc(UUID lectureId);
    List<LearningMaterial> findByLectureIdAndActiveTrueOrderByCreatedAtDesc(UUID lectureId);
    Optional<LearningMaterial> findFirstBySubjectIdAndLectureIdAndSha256HashAndActiveTrue(
            UUID subjectId, UUID lectureId, String sha256Hash
    );
    Optional<LearningMaterial> findFirstBySubjectIdAndLectureIsNullAndSha256HashAndActiveTrue(
            UUID subjectId, String sha256Hash
    );
    long countByProcessingStatus(ProcessingStatus status);
}
