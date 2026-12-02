package com.projectgreen.repository;

import com.projectgreen.entity.ParcelInformation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ParcelInformationRepository extends JpaRepository<ParcelInformation, Long> {
    Optional<ParcelInformation> findByLandRequestId(Long landRequestId);
}
