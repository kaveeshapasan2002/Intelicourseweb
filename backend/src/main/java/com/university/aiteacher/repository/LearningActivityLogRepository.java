package com.university.aiteacher.repository;

import com.university.aiteacher.entity.LearningActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LearningActivityLogRepository extends JpaRepository<LearningActivityLog, UUID> {
    long countByStudentId(UUID studentId);
}
