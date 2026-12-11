package com.university.aiteacher.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

public interface FileStorageService {
    String computeSha256(MultipartFile file);
    String storePdf(MultipartFile file, String subDirectory);
    Resource loadAsResource(String storagePath);
    Path resolvePath(String storagePath);
    void delete(String storagePath);
}
