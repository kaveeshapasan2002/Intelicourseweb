package com.university.aiteacher.repository;

import com.university.aiteacher.entity.Lecture;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LectureRepository extends JpaRepository<Lecture, UUID> {
    List<Lecture> findBySubjectIdOrderByLectureNumberAsc(UUID subjectId);
    boolean existsBySubjectIdAndLectureNumber(UUID subjectId, int lectureNumber);
    Optional<Lecture> findBySubjectIdAndLectureNumber(UUID subjectId, int lectureNumber);
}
