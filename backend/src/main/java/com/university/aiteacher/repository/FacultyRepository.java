package com.university.aiteacher.repository;

import com.university.aiteacher.entity.Faculty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FacultyRepository extends JpaRepository<Faculty, UUID> {
    Optional<Faculty> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
