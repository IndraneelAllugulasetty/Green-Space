package com.projectgreen.repository;

import com.projectgreen.entity.ProcessingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProcessingLogRepository extends JpaRepository<ProcessingLog, Long> {
    List<ProcessingLog> findByLandRequestIdOrderByCreatedAtAsc(Long landRequestId);
}
