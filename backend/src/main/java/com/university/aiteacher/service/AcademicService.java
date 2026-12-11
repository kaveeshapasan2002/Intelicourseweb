package com.university.aiteacher.service;

import com.university.aiteacher.dto.AcademicDtos.*;
import com.university.aiteacher.entity.*;
import com.university.aiteacher.exception.AccessDeniedDomainException;
import com.university.aiteacher.exception.DuplicateResourceException;
import com.university.aiteacher.exception.ResourceNotFoundException;
import com.university.aiteacher.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AcademicService {

    private final FacultyRepository facultyRepository;
    private final DegreeProgrammeRepository programmeRepository;
    private final SubjectRepository subjectRepository;
    private final LectureRepository lectureRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    // ---- Faculties ----

    @Transactional(readOnly = true)
    public List<FacultyResponse> listFaculties() {
        return facultyRepository.findAll().stream()
                .map(f -> new FacultyResponse(f.getId(), f.getCode(), f.getName(), f.getCreatedAt()))
                .toList();
    }

    @Transactional
    public FacultyResponse createFaculty(FacultyRequest req) {
        if (facultyRepository.existsByCodeIgnoreCase(req.code().trim())) {
            throw new DuplicateResourceException("Faculty code already exists: " + req.code());
        }
        Faculty saved = facultyRepository.save(Faculty.builder()
                .code(req.code().trim().toUpperCase())
                .name(req.name().trim())
                .build());
        return new FacultyResponse(saved.getId(), saved.getCode(), saved.getName(), saved.getCreatedAt());
    }

    // ---- Degree Programmes ----

    @Transactional(readOnly = true)
    public List<DegreeProgrammeResponse> listProgrammes(UUID facultyId) {
        List<DegreeProgramme> list = facultyId != null
                ? programmeRepository.findByFacultyIdOrderByNameAsc(facultyId)
                : programmeRepository.findAll();
        return list.stream().map(this::toProgrammeResponse).toList();
    }

    @Transactional
    public DegreeProgrammeResponse createProgramme(DegreeProgrammeRequest req) {
        if (programmeRepository.existsByCodeIgnoreCase(req.code().trim())) {
            throw new DuplicateResourceException("Programme code already exists: " + req.code());
        }
        Faculty faculty = facultyRepository.findById(req.facultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));
        DegreeProgramme saved = programmeRepository.save(DegreeProgramme.builder()
                .faculty(faculty)
                .code(req.code().trim().toUpperCase())
                .name(req.name().trim())
                .build());
        return toProgrammeResponse(saved);
    }

    // ---- Subjects ----

    @Transactional(readOnly = true)
    public List<SubjectResponse> listSubjects(UUID programmeId, UUID currentUserId) {
        List<Subject> subjects = programmeId != null
                ? subjectRepository.findByDegreeProgrammeIdOrderBySemesterAscCodeAsc(programmeId)
                : subjectRepository.findAll();

        Set<UUID> enrolledIds = currentUserId != null
                ? enrollmentRepository.findByStudentId(currentUserId).stream()
                        .map(e -> e.getSubject().getId())
                        .collect(Collectors.toSet())
                : Set.of();

        return subjects.stream()
                .map(s -> toSubjectResponse(s, enrolledIds.contains(s.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> listMyEnrolledSubjects(UUID studentId) {
        return enrollmentRepository.findByStudentId(studentId).stream()
                .map(e -> toSubjectResponse(e.getSubject(), true))
                .toList();
    }

    @Transactional
    public SubjectResponse createSubject(SubjectRequest req) {
        if (subjectRepository.existsByCodeIgnoreCase(req.code().trim())) {
            throw new DuplicateResourceException("Subject code already exists: " + req.code());
        }
        DegreeProgramme programme = programmeRepository.findById(req.degreeProgrammeId())
                .orElseThrow(() -> new ResourceNotFoundException("Degree programme not found"));
        Subject saved = subjectRepository.save(Subject.builder()
                .degreeProgramme(programme)
                .code(req.code().trim().toUpperCase())
                .name(req.name().trim())
                .semester(req.semester())
                .academicYear(req.academicYear().trim())
                .description(req.description())
                .build());
        return toSubjectResponse(saved, false);
    }

    @Transactional
    public void deleteSubject(UUID subjectId) {
        if (!subjectRepository.existsById(subjectId)) {
            throw new ResourceNotFoundException("Subject not found");
        }
        subjectRepository.deleteById(subjectId);
    }

    // ---- Enrollments ----

    @Transactional
    public EnrollmentResponse enrollStudent(UUID studentId, UUID subjectId) {
        if (enrollmentRepository.existsByStudentIdAndSubjectId(studentId, subjectId)) {
            Enrollment existing = enrollmentRepository.findByStudentIdAndSubjectId(studentId, subjectId).orElseThrow();
            return toEnrollmentResponse(existing);
        }
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found"));

        Enrollment saved = enrollmentRepository.save(Enrollment.builder()
                .student(student)
                .subject(subject)
                .build());
        return toEnrollmentResponse(saved);
    }

    @Transactional
    public void unenrollStudent(UUID studentId, UUID subjectId) {
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndSubjectId(studentId, subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found"));
        enrollmentRepository.delete(enrollment);
    }

    @Transactional(readOnly = true)
    public void assertCanAccessSubject(UUID userId, Role role, UUID subjectId) {
        if (role == Role.ADMIN || role == Role.LECTURER) {
            return;
        }
        if (!enrollmentRepository.existsByStudentIdAndSubjectId(userId, subjectId)) {
            throw new AccessDeniedDomainException("You must enroll in this subject before accessing its AI teacher or materials");
        }
    }

    // ---- Lectures ----

    @Transactional(readOnly = true)
    public List<LectureResponse> listLectures(UUID subjectId) {
        if (!subjectRepository.existsById(subjectId)) {
            throw new ResourceNotFoundException("Subject not found");
        }
        return lectureRepository.findBySubjectIdOrderByLectureNumberAsc(subjectId).stream()
                .map(this::toLectureResponse)
                .toList();
    }

    @Transactional
    public LectureResponse createLecture(LectureRequest req) {
        Subject subject = subjectRepository.findById(req.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found"));
        if (lectureRepository.existsBySubjectIdAndLectureNumber(req.subjectId(), req.lectureNumber())) {
            throw new DuplicateResourceException("Lecture #" + req.lectureNumber() + " already exists for this subject");
        }
        Lecture saved = lectureRepository.save(Lecture.builder()
                .subject(subject)
                .lectureNumber(req.lectureNumber())
                .title(req.title().trim())
                .description(req.description())
                .build());
        return toLectureResponse(saved);
    }

    @Transactional
    public void deleteLecture(UUID lectureId) {
        if (!lectureRepository.existsById(lectureId)) {
            throw new ResourceNotFoundException("Lecture not found");
        }
        lectureRepository.deleteById(lectureId);
    }

    private DegreeProgrammeResponse toProgrammeResponse(DegreeProgramme dp) {
        return new DegreeProgrammeResponse(
                dp.getId(),
                dp.getFaculty().getId(),
                dp.getFaculty().getName(),
                dp.getCode(),
                dp.getName(),
                dp.getCreatedAt()
        );
    }

    private SubjectResponse toSubjectResponse(Subject s, boolean enrolled) {
        long lectureCount = lectureRepository.findBySubjectIdOrderByLectureNumberAsc(s.getId()).size();
        return new SubjectResponse(
                s.getId(),
                s.getDegreeProgramme().getId(),
                s.getDegreeProgramme().getName(),
                s.getDegreeProgramme().getFaculty().getName(),
                s.getCode(),
                s.getName(),
                s.getSemester(),
                s.getAcademicYear(),
                s.getDescription(),
                enrolled,
                lectureCount,
                s.getCreatedAt()
        );
    }

    private LectureResponse toLectureResponse(Lecture l) {
        return new LectureResponse(
                l.getId(),
                l.getSubject().getId(),
                l.getSubject().getCode(),
                l.getSubject().getName(),
                l.getLectureNumber(),
                l.getTitle(),
                l.getDescription(),
                l.getCreatedAt()
        );
    }

    private EnrollmentResponse toEnrollmentResponse(Enrollment e) {
        return new EnrollmentResponse(
                e.getId(),
                e.getStudent().getId(),
                e.getSubject().getId(),
                e.getSubject().getCode(),
                e.getSubject().getName(),
                e.getEnrolledAt()
        );
    }
}
