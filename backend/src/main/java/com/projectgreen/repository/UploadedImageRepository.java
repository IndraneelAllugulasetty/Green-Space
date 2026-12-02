package com.projectgreen.repository;

import com.projectgreen.entity.UploadedImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UploadedImageRepository extends JpaRepository<UploadedImage, Long> {
    List<UploadedImage> findByLandRequestId(Long landRequestId);
}
