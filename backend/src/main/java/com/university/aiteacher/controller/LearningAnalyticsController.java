package com.university.aiteacher.controller;

import com.university.aiteacher.dto.AnalyticsDtos.*;
import com.university.aiteacher.learning.LearningAnalyticsService;
import com.university.aiteacher.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/learning")
@RequiredArgsConstructor
public class LearningAnalyticsController {

    private final LearningAnalyticsService analyticsService;

    @GetMapping("/progress")
    public ResponseEntity<StudentProgressDashboardResponse> getMyProgress(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(analyticsService.getStudentProgress(principal.getId()));
    }

    @GetMapping("/admin/overview")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<AdminOverviewStatsResponse> getAdminOverview() {
        return ResponseEntity.ok(analyticsService.getAdminOverview());
    }
}
