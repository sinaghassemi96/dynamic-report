package com.sinasys.core.service;

import com.sinasys.core.dao.constants.ExportStatus;
import com.sinasys.core.dao.dto.ExportJobStatusDto;
import com.sinasys.core.dao.dto.ReportRequest;
import com.sinasys.core.dao.models.ExportJob;
import com.sinasys.core.dao.repository.ExportJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExportService {

    private final ExportJobRepository exportJobRepository;
    private final ExportJobRunner exportJobRunner;
    private final ObjectMapper objectMapper;

    // Deliberately not @Transactional: exportJobRepository.save() below commits
    // in its own transaction before we hand off to the async runner. If this
    // whole method were transactional instead, the background thread's own
    // REQUIRES_NEW transaction could start before the INSERT commits and fail
    // to find the job row.
    public UUID startExport(ReportRequest request) {
        ExportJob job = new ExportJob();
        job.setReportName(request.getReportName());
        job.setRequestPayload(writeJson(request));
        job.setStatus(ExportStatus.PENDING);
        job.setProcessedRows(0);
        job = exportJobRepository.save(job);

        try {
            exportJobRunner.run(job.getId(), request);
        } catch (RejectedExecutionException e) {
            // The export thread pool's queue is saturated; the job row is
            // already committed, so mark it FAILED instead of leaving it
            // stuck at PENDING forever with nothing to explain why.
            log.error("Export executor rejected job {}", job.getId(), e);
            job.setStatus(ExportStatus.FAILED);
            job.setErrorMessage("Export queue is full, please retry later");
            exportJobRepository.save(job);
        }

        return job.getId();
    }

    @Transactional(readOnly = true)
    public ExportJobStatusDto getStatus(UUID jobId) {
        return ExportDtoMapper.toDto(getJob(jobId));
    }

    @Transactional(readOnly = true)
    public ExportJob getJob(UUID jobId) {
        return exportJobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Export job not found: " + jobId));
    }

    private String writeJson(ReportRequest request) {
        return objectMapper.writeValueAsString(request);
    }
}
