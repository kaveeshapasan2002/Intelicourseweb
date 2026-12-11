package com.university.aiteacher.controller;

import com.university.aiteacher.dto.MaterialDtos.*;
import com.university.aiteacher.entity.MaterialType;
import com.university.aiteacher.security.CustomUserDetails;
import com.university.aiteacher.service.LearningMaterialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/materials")
@RequiredArgsConstructor
public class MaterialController {

    private final LearningMaterialService materialService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<MaterialResponse> upload(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam UUID subjectId,
            @RequestParam(required = false) UUID lectureId,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "LECTURE_NOTES") MaterialType materialType,
            @RequestPart("file") MultipartFile file
    ) {
        MaterialResponse response = materialService.uploadMaterial(
                principal.getId(), subjectId, lectureId, title, materialType, file
        );
        HttpStatus status = response.deduplicated() ? HttpStatus.OK : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping(value = "/upload/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<List<MaterialResponse>> uploadBatch(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam UUID subjectId,
            @RequestParam(required = false) UUID lectureId,
            @RequestParam(defaultValue = "LECTURE_NOTES") MaterialType materialType,
            @RequestPart("files") List<MultipartFile> files
    ) {
        List<MaterialResponse> results = files.stream()
                .map(file -> materialService.uploadMaterial(
                        principal.getId(), subjectId, lectureId, null, materialType, file
                ))
                .toList();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(results);
    }

    @GetMapping
    public ResponseEntity<List<MaterialResponse>> list(
            @RequestParam(required = false) UUID subjectId,
            @RequestParam(required = false) UUID lectureId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(materialService.listMaterials(subjectId, lectureId, principal.getId(), principal.getRole()));
    }

    @GetMapping("/{materialId}/status")
    public ResponseEntity<MaterialStatusResponse> status(@PathVariable UUID materialId) {
        return ResponseEntity.ok(materialService.getStatus(materialId));
    }

    @PutMapping("/{materialId}")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<MaterialResponse> update(
            @PathVariable UUID materialId,
            @Valid @RequestBody MaterialUpdateRequest request
    ) {
        return ResponseEntity.ok(materialService.updateMaterial(materialId, request));
    }

    @PostMapping("/{materialId}/reprocess")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<MaterialResponse> reprocess(@PathVariable UUID materialId) {
        return ResponseEntity.accepted().body(materialService.reprocessMaterial(materialId));
    }

    @DeleteMapping("/{materialId}")
    @PreAuthorize("hasAnyRole('ADMIN','LECTURER')")
    public ResponseEntity<Void> delete(@PathVariable UUID materialId) {
        materialService.deleteMaterial(materialId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{materialId}/download")
    public ResponseEntity<Resource> download(
            @PathVariable UUID materialId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        LearningMaterialService.DownloadPayload payload =
                materialService.downloadMaterial(materialId, principal.getId(), principal.getRole());
        MediaType mediaType = MediaType.parseMediaType(
                payload.contentType() != null ? payload.contentType() : MediaType.APPLICATION_PDF_VALUE
        );
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + payload.fileName() + "\"")
                .body(payload.resource());
    }
}
