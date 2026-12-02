package com.projectgreen.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Abstraction for file storage, allowing easy mocking in unit tests.
 */
public interface FileStorageService {

    StoredFileInfo store(MultipartFile file) throws IOException;

    record StoredFileInfo(String storedFilename, String storagePath, String sha256Hash) {}
}
