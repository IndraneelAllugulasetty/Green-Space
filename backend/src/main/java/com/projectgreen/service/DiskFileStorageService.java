package com.projectgreen.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Disk-backed implementation of {@link FileStorageService}.
 */
@Service
public class DiskFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(DiskFileStorageService.class);

    private final Path storageDir;

    public DiskFileStorageService(@Value("${project-green.upload.storage-dir}") String storageDir) {
        this.storageDir = Path.of(storageDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.storageDir);
            log.info("Upload storage directory: {}", this.storageDir);
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload storage directory", e);
        }
    }

    @Override
    public StoredFileInfo store(MultipartFile file) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf('.'));
        }
        String storedFilename = UUID.randomUUID() + extension;
        Path targetPath = storageDir.resolve(storedFilename).normalize();

        if (!targetPath.startsWith(storageDir)) {
            throw new IOException("Cannot store file outside the upload directory");
        }

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }

        String sha256 = computeSha256(targetPath);

        log.info("Stored file '{}' as '{}' ({} bytes, SHA-256: {})",
                originalFilename, storedFilename, file.getSize(), sha256);

        return new StoredFileInfo(storedFilename, targetPath.toString(), sha256);
    }

    private String computeSha256(Path path) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] fileBytes = Files.readAllBytes(path);
            byte[] hash = digest.digest(fileBytes);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
