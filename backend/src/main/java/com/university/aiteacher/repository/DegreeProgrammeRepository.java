package com.university.aiteacher.repository;

import com.university.aiteacher.entity.DegreeProgramme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DegreeProgrammeRepository extends JpaRepository<DegreeProgramme, UUID> {
    List<DegreeProgramme> findByFacultyIdOrderByNameAsc(UUID facultyId);
    Optional<DegreeProgramme> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
