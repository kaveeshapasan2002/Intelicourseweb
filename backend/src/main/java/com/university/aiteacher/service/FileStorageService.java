package com.university.aiteacher.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

public interface FileStorageService {
    String computeSha256(MultipartFile file);
    String storeMaterial(MultipartFile file, String subDirectory);
    String detectContentType(String fileName);
    Resource loadAsResource(String storagePath);
    Path resolvePath(String storagePath);
    void delete(String storagePath);
}
