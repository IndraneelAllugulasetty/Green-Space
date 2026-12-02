package com.projectgreen.service;

import com.projectgreen.dto.response.UploadResponse;
import com.projectgreen.entity.LandRequest;
import com.projectgreen.entity.UploadedImage;
import com.projectgreen.entity.User;
import com.projectgreen.repository.LandRequestRepository;
import com.projectgreen.repository.UploadedImageRepository;
import com.projectgreen.util.CoordinateValidator;
import com.projectgreen.util.FileValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;

@Service
public class PhotoUploadService {

    private static final Logger log = LoggerFactory.getLogger(PhotoUploadService.class);

    private final FileStorageService fileStorageService; // interface — DiskFileStorageService in production
    private final LandRequestRepository landRequestRepository;
    private final UploadedImageRepository uploadedImageRepository;
    private final ProcessingLogService logService;

    public PhotoUploadService(FileStorageService fileStorageService,
                              LandRequestRepository landRequestRepository,
                              UploadedImageRepository uploadedImageRepository,
                              ProcessingLogService logService) {
        this.fileStorageService = fileStorageService;
        this.landRequestRepository = landRequestRepository;
        this.uploadedImageRepository = uploadedImageRepository;
        this.logService = logService;
    }

    @Transactional
    public UploadResponse uploadPhoto(MultipartFile file,
                                      Double latitude,
                                      Double longitude,
                                      Instant captureTimestamp,
                                      User user) {
        long start = System.currentTimeMillis();

        // 1. Validate file
        FileValidator.validate(file);

        // 2. Validate coordinates
        CoordinateValidator.validate(latitude, longitude);

        // 3. Store file on disk
        FileStorageService.StoredFileInfo stored;
        try {
            stored = fileStorageService.store(file);
        } catch (IOException e) {
            throw new com.projectgreen.exception.ProcessingException("Failed to store uploaded file", e);
        }

        // 4. Create LandRequest
        LandRequest request = new LandRequest();
        request.setUser(user);
        request.setLatitude(latitude);
        request.setLongitude(longitude);
        request.setCaptureTimestamp(captureTimestamp != null ? captureTimestamp : Instant.now());
        request.setCoordinateSource("CLIENT_GPS");
        request.setStatus(LandRequest.ProcessingStatus.RECEIVED);
        landRequestRepository.save(request);

        // 5. Create UploadedImage
        UploadedImage image = new UploadedImage();
        image.setLandRequest(request);
        image.setOriginalFilename(file.getOriginalFilename());
        image.setStoredFilename(stored.storedFilename());
        image.setContentType(file.getContentType());
        image.setFileSizeBytes(file.getSize());
        image.setSha256Hash(stored.sha256Hash());
        image.setStoragePath(stored.storagePath());
        image.setExifGpsPresent(false); // Could be enhanced with EXIF extraction
        uploadedImageRepository.save(image);

        long duration = System.currentTimeMillis() - start;
        logService.log(request, "UPLOAD", "SUCCESS",
                "Photo uploaded successfully: " + file.getOriginalFilename(), duration);

        log.info("Photo uploaded for request {} in {} ms", request.getRequestId(), duration);

        return new UploadResponse(
                request.getRequestId(),
                request.getStatus().name(),
                stored.storedFilename(),
                file.getOriginalFilename(),
                file.getSize(),
                latitude,
                longitude,
                image.isExifGpsPresent(),
                image.getUploadedAt(),
                "Photograph uploaded successfully. Use POST /api/v1/land/process/"
                        + request.getRequestId() + " to begin processing."
        );
    }
}
