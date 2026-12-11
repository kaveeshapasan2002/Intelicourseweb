package com.university.aiteacher.controller;

import com.university.aiteacher.ai.AiTeachingService;
import com.university.aiteacher.dto.TeachingDtos.*;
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
@RequestMapping("/api/teaching")
@RequiredArgsConstructor
public class TeachingController {

    private final AiTeachingService teachingService;

    @PostMapping("/sessions")
    public ResponseEntity<SessionDetailResponse> startSession(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody StartSessionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(teachingService.startSession(principal.getId(), principal.getRole(), request));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<SessionResponse>> listMySessions(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) UUID subjectId
    ) {
        return ResponseEntity.ok(teachingService.listMySessions(principal.getId(), subjectId));
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<SessionDetailResponse> getSession(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID sessionId
    ) {
        return ResponseEntity.ok(teachingService.getSessionDetail(principal.getId(), sessionId));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<TeachingTurnResponse> sendMessage(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID sessionId,
            @Valid @RequestBody SendMessageRequest request
    ) {
        return ResponseEntity.ok(
                teachingService.sendMessage(principal.getId(), principal.getRole(), sessionId, request)
        );
    }

    @PatchMapping("/sessions/{sessionId}/mode")
    public ResponseEntity<SessionResponse> changeMode(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID sessionId,
            @Valid @RequestBody ChangeModeRequest request
    ) {
        return ResponseEntity.ok(teachingService.changeMode(principal.getId(), sessionId, request.learningMode()));
    }

    @PostMapping("/sessions/{sessionId}/complete")
    public ResponseEntity<SessionResponse> completeSession(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID sessionId
    ) {
        return ResponseEntity.ok(teachingService.completeSession(principal.getId(), sessionId));
    }
}
