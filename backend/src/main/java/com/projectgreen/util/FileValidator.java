package com.projectgreen.util;

import com.projectgreen.exception.InvalidFileException;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public final class FileValidator {

    private static final List<String> ALLOWED_TYPES = List.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_SIZE = 10 * 1024 * 1024L; // 10 MB

    private FileValidator() {}

    public static void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("No file uploaded or file is empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new InvalidFileException("Invalid file type '" + contentType
                    + "'. Allowed types: JPEG, PNG, WebP");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new InvalidFileException("File size " + (file.getSize() / (1024 * 1024))
                    + " MB exceeds the maximum allowed size of 10 MB");
        }
        String filename = file.getOriginalFilename();
        if (filename != null && filename.contains("..")) {
            throw new InvalidFileException("Invalid filename: path traversal characters detected");
        }
    }
}
