package com.sinasys.core.service;

import com.sinasys.core.dao.constants.ExportStatus;
import com.sinasys.core.dao.models.ExportJob;
import com.sinasys.core.dao.repository.ExportJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Persists ExportJob state transitions, each in its own committed
 * transaction. Kept as a bean separate from ExportJobRunner so these
 * @Transactional methods are invoked through Spring's proxy — calling them
 * as this.method() from within the same class (as ExportJobRunner.run does)
 * would bypass the proxy entirely, silently no-op the transactions, and
 * leave every mutation on a detached, never-persisted entity.
 */
@Component
@RequiredArgsConstructor
public class ExportJobProgressTracker {

    private final ExportJobRepository exportJobRepository;
    // ObjectProvider so the tracker works whether or not the opt-in websocket
    // (and therefore a SimpMessagingTemplate bean) is present.
    private final ObjectProvider<SimpMessagingTemplate> messagingTemplate;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markRunning(UUID jobId) {
        get(jobId).setStatus(ExportStatus.RUNNING);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateTotal(UUID jobId, long total) {
        get(jobId).setTotalRows(total);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateProgress(UUID jobId, long processed) {
        get(jobId).setProcessedRows(processed);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(UUID jobId, String filePath) {
        ExportJob job = get(jobId);
        job.setStatus(ExportStatus.COMPLETED);
        job.setFilePath(filePath);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID jobId, String message) {
        ExportJob job = get(jobId);
        job.setStatus(ExportStatus.FAILED);
        job.setErrorMessage(message);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void publish(UUID jobId) {
        SimpMessagingTemplate template = messagingTemplate.getIfAvailable();
        if (template == null) {
            // Websocket disabled — clients poll the status endpoint instead.
            return;
        }
        template.convertAndSend("/topic/exports/" + jobId, ExportDtoMapper.toDto(get(jobId)));
    }

    private ExportJob get(UUID jobId) {
        return exportJobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Export job not found: " + jobId));
    }
}
