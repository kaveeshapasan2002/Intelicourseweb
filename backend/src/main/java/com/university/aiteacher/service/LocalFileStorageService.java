package com.university.aiteacher.service;

import com.university.aiteacher.exception.BadRequestException;
import com.university.aiteacher.exception.StorageException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class LocalFileStorageService implements FileStorageService {

    private final Path rootLocation;

    public LocalFileStorageService(@Value("${app.storage.upload-dir:./uploads}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException ex) {
            throw new StorageException("Could not initialize upload storage directory", ex);
        }
    }

    @Override
    public String computeSha256(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new StorageException("Failed to hash uploaded file", ex);
        }
    }

    @Override
    public String storePdf(MultipartFile file, String subDirectory) {
        validatePdfFile(file);
        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.pdf"
        );
        String safeFileName = UUID.randomUUID() + "_" + originalName.replaceAll("[^a-zA-Z0-9._-]", "_");

        try {
            Path targetDir = rootLocation.resolve(subDirectory).normalize();
            if (!targetDir.startsWith(rootLocation)) {
                throw new StorageException("Invalid storage path");
            }
            Files.createDirectories(targetDir);
            Path destination = targetDir.resolve(safeFileName).normalize();
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return rootLocation.relativize(destination).toString();
        } catch (IOException ex) {
            throw new StorageException("Failed to store PDF file " + originalName, ex);
        }
    }

    @Override
    public Resource loadAsResource(String storagePath) {
        try {
            Path file = resolvePath(storagePath);
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new StorageException("Stored file is missing or unreadable: " + storagePath);
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new StorageException("Invalid file URI: " + storagePath, ex);
        }
    }

    @Override
    public Path resolvePath(String storagePath) {
        Path resolved = rootLocation.resolve(storagePath).normalize();
        if (!resolved.startsWith(rootLocation)) {
            throw new StorageException("Attempted path traversal outside upload directory");
        }
        return resolved;
    }

    @Override
    public void delete(String storagePath) {
        try {
            Path file = resolvePath(storagePath);
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            throw new StorageException("Failed to delete stored file: " + storagePath, ex);
        }
    }

    private void validatePdfFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file is empty");
        }
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        if (!fileName.endsWith(".pdf")) {
            throw new BadRequestException("Only PDF documents (.pdf) are supported");
        }
        // Verify PDF magic header (%PDF-)
        try (InputStream in = file.getInputStream()) {
            byte[] header = new byte[5];
            int read = in.read(header);
            if (read < 5 || !new String(header).equals("%PDF-")) {
                throw new BadRequestException("Uploaded file is not a valid PDF document");
            }
        } catch (IOException ex) {
            throw new StorageException("Could not read uploaded file for validation", ex);
        }
    }
}
