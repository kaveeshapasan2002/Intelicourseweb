package com.university.aiteacher.controller;

import com.university.aiteacher.assessment.AssessmentService;
import com.university.aiteacher.dto.AssessmentDtos.*;
import com.university.aiteacher.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/assessments/quizzes")
@RequiredArgsConstructor
public class AssessmentController {

    private final AssessmentService assessmentService;

    @PostMapping("/generate")
    public ResponseEntity<QuizResponse> generate(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody GenerateQuizRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assessmentService.generateQuiz(principal.getId(), principal.getRole(), request));
    }

    @GetMapping
    public ResponseEntity<List<QuizResponse>> listMyQuizzes(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) UUID subjectId
    ) {
        return ResponseEntity.ok(assessmentService.listMyQuizzes(principal.getId(), subjectId));
    }

    @GetMapping("/{quizId}")
    public ResponseEntity<QuizResponse> getQuiz(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID quizId
    ) {
        return ResponseEntity.ok(assessmentService.getQuiz(principal.getId(), quizId));
    }

    @PostMapping("/{quizId}/submit")
    public ResponseEntity<QuizResponse> submitQuiz(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID quizId,
            @Valid @RequestBody SubmitQuizRequest request
    ) {
        return ResponseEntity.ok(assessmentService.submitQuiz(principal.getId(), quizId, request));
    }
}
