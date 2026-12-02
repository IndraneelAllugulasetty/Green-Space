package com.projectgreen.repository;

import com.projectgreen.entity.LandRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LandRequestRepository extends JpaRepository<LandRequest, Long> {
    Optional<LandRequest> findByRequestId(UUID requestId);
    List<LandRequest> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<LandRequest> findByRequestIdAndUserId(UUID requestId, Long userId);
    boolean existsByRequestId(UUID requestId);
}
