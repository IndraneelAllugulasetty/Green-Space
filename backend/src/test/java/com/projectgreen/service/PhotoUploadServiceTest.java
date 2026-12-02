package com.projectgreen.service;

import com.projectgreen.dto.response.UploadResponse;
import com.projectgreen.entity.LandRequest;
import com.projectgreen.entity.UploadedImage;
import com.projectgreen.entity.User;
import com.projectgreen.exception.InvalidCoordinatesException;
import com.projectgreen.exception.InvalidFileException;
import com.projectgreen.repository.LandRequestRepository;
import com.projectgreen.repository.UploadedImageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PhotoUploadServiceTest {

    @Mock private FileStorageService fileStorageService;
    @Mock private LandRequestRepository landRequestRepository;
    @Mock private UploadedImageRepository uploadedImageRepository;
    @Mock private ProcessingLogService logService;

    @InjectMocks
    private PhotoUploadService photoUploadService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("test@example.com");
    }

    @Test
    void uploadPhoto_validJpeg_succeeds() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "photo", "land.jpg", "image/jpeg", new byte[]{1, 2, 3, 4});

        when(fileStorageService.store(any())).thenReturn(
                new FileStorageService.StoredFileInfo("stored.jpg", "/path/stored.jpg", "abc123"));
        when(landRequestRepository.save(any())).thenAnswer(invocation -> {
            LandRequest req = invocation.getArgument(0);
            if (req.getRequestId() == null) {
                req.setRequestId(java.util.UUID.randomUUID());
            }
            return req;
        });
        when(uploadedImageRepository.save(any())).thenAnswer(invocation -> {
            UploadedImage img = invocation.getArgument(0);
            // simulate @PrePersist
            java.lang.reflect.Method m = UploadedImage.class.getDeclaredMethod("onCreate");
            m.setAccessible(true);
            m.invoke(img);
            return img;
        });

        UploadResponse response = photoUploadService.uploadPhoto(
                file, 12.2958, 76.6394, null, testUser);

        assertNotNull(response);
        assertNotNull(response.requestId());
        assertEquals("RECEIVED", response.status());
        assertEquals("land.jpg", response.originalFilename());
        verify(fileStorageService).store(file);
    }

    @Test
    void uploadPhoto_emptyFile_throwsInvalidFileException() {
        MockMultipartFile file = new MockMultipartFile(
                "photo", "empty.jpg", "image/jpeg", new byte[0]);

        assertThrows(InvalidFileException.class, () ->
                photoUploadService.uploadPhoto(file, 12.0, 76.0, null, testUser));
    }

    @Test
    void uploadPhoto_unsupportedType_throwsInvalidFileException() {
        MockMultipartFile file = new MockMultipartFile(
                "photo", "doc.pdf", "application/pdf", new byte[]{1, 2, 3});

        assertThrows(InvalidFileException.class, () ->
                photoUploadService.uploadPhoto(file, 12.0, 76.0, null, testUser));
    }

    @Test
    void uploadPhoto_invalidCoordinates_throwsInvalidCoordinatesException() {
        MockMultipartFile file = new MockMultipartFile(
                "photo", "land.jpg", "image/jpeg", new byte[]{1, 2, 3});

        assertThrows(InvalidCoordinatesException.class, () ->
                photoUploadService.uploadPhoto(file, 91.0, 76.0, null, testUser));
    }

    @Test
    void uploadPhoto_nullCoordinates_throwsInvalidCoordinatesException() {
        MockMultipartFile file = new MockMultipartFile(
                "photo", "land.jpg", "image/jpeg", new byte[]{1, 2, 3});

        assertThrows(InvalidCoordinatesException.class, () ->
                photoUploadService.uploadPhoto(file, null, null, null, testUser));
    }
}
