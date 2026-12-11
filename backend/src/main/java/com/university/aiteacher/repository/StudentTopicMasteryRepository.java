package com.university.aiteacher.repository;

import com.university.aiteacher.entity.StudentTopicMastery;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentTopicMasteryRepository extends JpaRepository<StudentTopicMastery, UUID> {

    @EntityGraph(attributePaths = {"subject", "lecture"})
    List<StudentTopicMastery> findByStudentIdOrderByMasteryScoreAsc(UUID studentId);

    Optional<StudentTopicMastery> findByStudentIdAndSubjectIdAndTopicNameIgnoreCase(
            UUID studentId, UUID subjectId, String topicName
    );
}
