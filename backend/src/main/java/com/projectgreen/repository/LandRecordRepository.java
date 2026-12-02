package com.projectgreen.repository;

import com.projectgreen.entity.LandRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LandRecordRepository extends JpaRepository<LandRecord, Long> {
    List<LandRecord> findByLandRequestId(Long landRequestId);
}
