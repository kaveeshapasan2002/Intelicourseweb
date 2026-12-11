package com.university.aiteacher.repository;

import com.university.aiteacher.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    List<Subject> findByDegreeProgrammeIdOrderBySemesterAscCodeAsc(UUID degreeProgrammeId);
    Optional<Subject> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
