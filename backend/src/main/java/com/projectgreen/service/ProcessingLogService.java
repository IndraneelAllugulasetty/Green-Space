package com.projectgreen.service;

import com.projectgreen.entity.LandRequest;
import com.projectgreen.entity.ProcessingLog;
import com.projectgreen.repository.ProcessingLogRepository;
import org.springframework.stereotype.Service;

@Service
public class ProcessingLogService {

    private final ProcessingLogRepository processingLogRepository;

    public ProcessingLogService(ProcessingLogRepository processingLogRepository) {
        this.processingLogRepository = processingLogRepository;
    }

    public void log(LandRequest landRequest, String stepName, String status,
                    String message, Long durationMs) {
        ProcessingLog entry = new ProcessingLog(landRequest, stepName, status, message, durationMs);
        processingLogRepository.save(entry);
    }
}
