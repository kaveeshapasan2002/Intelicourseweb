package com.university.aiteacher.controller;

import com.university.aiteacher.dto.AcademicDtos.*;
import com.university.aiteacher.security.CustomUserDetails;
import com.university.aiteacher.service.AcademicService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/academics")
@RequiredArgsConstructor
public class AcademicController {

    private final AcademicService academicService;

    @GetMapping("/faculties")
    public ResponseEntity<List<FacultyResponse>> listFaculties() {
        return ResponseEntity.ok(academicService.listFaculties());
    }

    @PostMapping("/faculties")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<FacultyResponse> createFaculty(@Valid @RequestBody FacultyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createFaculty(request));
    }

    @GetMapping("/programmes")
    public ResponseEntity<List<DegreeProgrammeResponse>> listProgrammes(
            @RequestParam(required = false) UUID facultyId
    ) {
        return ResponseEntity.ok(academicService.listProgrammes(facultyId));
    }

    @PostMapping("/programmes")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<DegreeProgrammeResponse> createProgramme(@Valid @RequestBody DegreeProgrammeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createProgramme(request));
    }

    @GetMapping("/subjects")
    public ResponseEntity<List<SubjectResponse>> listSubjects(
            @RequestParam(required = false) UUID programmeId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        UUID uid = principal != null ? principal.getId() : null;
        return ResponseEntity.ok(academicService.listSubjects(programmeId, uid));
    }

    @GetMapping("/my-subjects")
    public ResponseEntity<List<SubjectResponse>> listMySubjects(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(academicService.listMyEnrolledSubjects(principal.getId()));
    }

    @PostMapping("/subjects")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<SubjectResponse> createSubject(@Valid @RequestBody SubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createSubject(request));
    }

    @DeleteMapping("/subjects/{subjectId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteSubject(@PathVariable UUID subjectId) {
        academicService.deleteSubject(subjectId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/subjects/{subjectId}/enroll")
    public ResponseEntity<EnrollmentResponse> enroll(
            @PathVariable UUID subjectId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(academicService.enrollStudent(principal.getId(), subjectId));
    }

    @DeleteMapping("/subjects/{subjectId}/enroll")
    public ResponseEntity<Void> unenroll(
            @PathVariable UUID subjectId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        academicService.unenrollStudent(principal.getId(), subjectId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/subjects/{subjectId}/lectures")
    public ResponseEntity<List<LectureResponse>> listLectures(@PathVariable UUID subjectId) {
        return ResponseEntity.ok(academicService.listLectures(subjectId));
    }

    @PostMapping("/lectures")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<LectureResponse> createLecture(@Valid @RequestBody LectureRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createLecture(request));
    }

    @DeleteMapping("/lectures/{lectureId}")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<Void> deleteLecture(@PathVariable UUID lectureId) {
        academicService.deleteLecture(lectureId);
        return ResponseEntity.noContent().build();
    }
}
