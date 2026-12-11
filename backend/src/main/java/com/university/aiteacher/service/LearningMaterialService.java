package com.university.aiteacher.service;

import com.university.aiteacher.dto.MaterialDtos.*;
import com.university.aiteacher.entity.*;
import com.university.aiteacher.exception.BadRequestException;
import com.university.aiteacher.exception.ResourceNotFoundException;
import com.university.aiteacher.rag.DocumentIngestionService;
import com.university.aiteacher.rag.EmbeddingService;
import com.university.aiteacher.repository.LearningMaterialRepository;
import com.university.aiteacher.repository.LectureRepository;
import com.university.aiteacher.repository.SubjectRepository;
import com.university.aiteacher.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LearningMaterialService {

    private final LearningMaterialRepository materialRepository;
    private final SubjectRepository subjectRepository;
    private final LectureRepository lectureRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final DocumentIngestionService documentIngestionService;
    private final EmbeddingService embeddingService;
    private final AcademicService academicService;

    @Transactional
    public MaterialResponse uploadMaterial(
            UUID uploaderId,
            UUID subjectId,
            UUID lectureId,
            String title,
            MaterialType materialType,
            MultipartFile file
    ) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found"));
        User uploader = userRepository.findById(uploaderId)
                .orElseThrow(() -> new ResourceNotFoundException("Uploader user not found"));

        Lecture lecture = null;
        if (lectureId != null) {
            lecture = lectureRepository.findById(lectureId)
                    .orElseThrow(() -> new ResourceNotFoundException("Lecture not found"));
            if (!lecture.getSubject().getId().equals(subjectId)) {
                throw new BadRequestException("Selected lecture does not belong to the specified subject");
            }
        }

        String sha256 = fileStorageService.computeSha256(file);

        // Deduplicate unchanged active uploads in the same subject/lecture scope
        Optional<LearningMaterial> existing = lectureId != null
                ? materialRepository.findFirstBySubjectIdAndLectureIdAndSha256HashAndActiveTrue(subjectId, lectureId, sha256)
                : materialRepository.findFirstBySubjectIdAndLectureIsNullAndSha256HashAndActiveTrue(subjectId, sha256);

        if (existing.isPresent() && existing.get().getProcessingStatus() == ProcessingStatus.COMPLETED) {
            return toResponse(existing.get(), true);
        }

        String subDir = subject.getCode().toLowerCase();
        String storagePath = fileStorageService.storeMaterial(file, subDir);
        String originalFileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.pdf";
        String detectedContentType = fileStorageService.detectContentType(originalFileName);

        String effectiveTitle = (title != null && !title.isBlank())
                ? title.trim()
                : stripExtension(originalFileName);

        LearningMaterial material = LearningMaterial.builder()
                .subject(subject)
                .lecture(lecture)
                .uploadedBy(uploader)
                .title(effectiveTitle)
                .fileName(originalFileName)
                .contentType(detectedContentType)
                .fileSizeBytes(file.getSize())
                .storagePath(storagePath)
                .sha256Hash(sha256)
                .materialType(materialType != null ? materialType : MaterialType.LECTURE_NOTES)
                .processingStatus(ProcessingStatus.PENDING)
                .active(true)
                .build();

        LearningMaterial saved = materialRepository.save(material);
        scheduleIngestionAfterCommit(saved.getId());
        return toResponse(saved, false);
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> listMaterials(UUID subjectId, UUID lectureId, UUID userId, Role role) {
        if (subjectId != null) {
            academicService.assertCanAccessSubject(userId, role, subjectId);
        }
        boolean isStaff = role == Role.ADMIN || role == Role.LECTURER;

        List<LearningMaterial> materials;
        if (lectureId != null) {
            materials = isStaff
                    ? materialRepository.findByLectureIdOrderByCreatedAtDesc(lectureId)
                    : materialRepository.findByLectureIdAndActiveTrueOrderByCreatedAtDesc(lectureId);
        } else if (subjectId != null) {
            materials = isStaff
                    ? materialRepository.findBySubjectIdOrderByCreatedAtDesc(subjectId)
                    : materialRepository.findBySubjectIdAndActiveTrueOrderByCreatedAtDesc(subjectId);
        } else if (isStaff) {
            materials = materialRepository.findAll();
        } else {
            throw new BadRequestException("Students must specify a subjectId or lectureId");
        }

        return materials.stream().map(m -> toResponse(m, false)).toList();
    }

    @Transactional(readOnly = true)
    public MaterialStatusResponse getStatus(UUID materialId) {
        LearningMaterial m = materialRepository.findById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning material not found"));
        return new MaterialStatusResponse(
                m.getId(),
                m.getProcessingStatus(),
                m.getPageCount(),
                m.getChunkCount(),
                m.getErrorMessage(),
                m.getUpdatedAt()
        );
    }

    @Transactional
    public MaterialResponse updateMaterial(UUID materialId, MaterialUpdateRequest req) {
        LearningMaterial m = materialRepository.findWithDetailsById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning material not found"));

        boolean wasActive = m.isActive();
        if (req.title() != null && !req.title().isBlank()) {
            m.setTitle(req.title().trim());
        }
        if (req.materialType() != null) {
            m.setMaterialType(req.materialType());
        }
        if (req.active() != null) {
            m.setActive(req.active());
        }

        LearningMaterial saved = materialRepository.save(m);

        if (wasActive && !saved.isActive()) {
            embeddingService.deleteByMaterialId(saved.getId());
        } else if (!wasActive && saved.isActive()) {
            saved.setProcessingStatus(ProcessingStatus.PENDING);
            materialRepository.save(saved);
            scheduleIngestionAfterCommit(saved.getId());
        }

        return toResponse(saved, false);
    }

    @Transactional
    public MaterialResponse reprocessMaterial(UUID materialId) {
        LearningMaterial m = materialRepository.findWithDetailsById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning material not found"));
        m.setProcessingStatus(ProcessingStatus.PENDING);
        m.setErrorMessage(null);
        LearningMaterial saved = materialRepository.save(m);
        scheduleIngestionAfterCommit(saved.getId());
        return toResponse(saved, false);
    }

    @Transactional
    public void deleteMaterial(UUID materialId) {
        LearningMaterial m = materialRepository.findById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning material not found"));
        embeddingService.deleteByMaterialId(materialId);
        fileStorageService.delete(m.getStoragePath());
        materialRepository.delete(m);
    }

    @Transactional(readOnly = true)
    public DownloadPayload downloadMaterial(UUID materialId, UUID userId, Role role) {
        LearningMaterial m = materialRepository.findWithDetailsById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning material not found"));
        academicService.assertCanAccessSubject(userId, role, m.getSubject().getId());
        Resource resource = fileStorageService.loadAsResource(m.getStoragePath());
        return new DownloadPayload(m.getFileName(), m.getContentType(), resource);
    }

    private void scheduleIngestionAfterCommit(UUID materialId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    documentIngestionService.ingestAsync(materialId);
                }
            });
        } else {
            documentIngestionService.ingestAsync(materialId);
        }
    }

    private String stripExtension(String fileName) {
        if (fileName == null || fileName.isBlank()) return "Untitled Document";
        int idx = fileName.lastIndexOf('.');
        return idx > 0 ? fileName.substring(0, idx) : fileName;
    }

    private MaterialResponse toResponse(LearningMaterial m, boolean deduplicated) {
        return new MaterialResponse(
                m.getId(),
                m.getSubject().getId(),
                m.getSubject().getCode(),
                m.getSubject().getName(),
                m.getLecture() != null ? m.getLecture().getId() : null,
                m.getLecture() != null ? m.getLecture().getLectureNumber() : null,
                m.getLecture() != null ? m.getLecture().getTitle() : null,
                m.getUploadedBy().getFullName(),
                m.getTitle(),
                m.getFileName(),
                m.getFileSizeBytes(),
                m.getMaterialType(),
                m.getProcessingStatus(),
                m.getErrorMessage(),
                m.getPageCount(),
                m.getChunkCount(),
                m.isActive(),
                deduplicated,
                m.getCreatedAt(),
                m.getUpdatedAt()
        );
    }

    public record DownloadPayload(String fileName, String contentType, Resource resource) {}
}
