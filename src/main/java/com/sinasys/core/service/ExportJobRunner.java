package com.sinasys.core.service;

import com.sinasys.core.components.ReportBuilder;
import com.sinasys.core.components.ReportContext;
import com.sinasys.core.dao.dto.ReportRequest;
import com.sinasys.core.exporter.CsvExporter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Runs a single export job on a background thread. Lives in its own bean
 * (separate from ExportService) so @Async is dispatched through Spring's
 * proxy rather than a same-class self-invocation, which would otherwise run
 * synchronously on the caller's thread. Job state mutations are delegated to
 * ExportJobProgressTracker for the same reason — see its javadoc.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ExportJobRunner {

    // One DB update + websocket push per this many batches (of BATCH_SIZE
    // rows each in CsvExporter), so a multi-million-row export doesn't spend
    // as much time on progress bookkeeping as on the export itself.
    private static final int PROGRESS_PUBLISH_EVERY_N_BATCHES = 5;

    private final ReportBuilder reportBuilder;
    private final CsvExporter csvExporter;
    private final ExportJobProgressTracker progressTracker;

    @Value("${report.export.directory:exports}")
    private String exportDirectory;

    @Async("exportTaskExecutor")
    public void run(UUID jobId, ReportRequest request) {
        try {
            progressTracker.markRunning(jobId);

            ReportContext context = reportBuilder.prepare(request);
            long total = csvExporter.count(context, request);
            progressTracker.updateTotal(jobId, total);
            progressTracker.publish(jobId);

            Path dir = Path.of(exportDirectory);
            Files.createDirectories(dir);
            Path file = dir.resolve(jobId + ".csv");

            int[] batchCount = {0};
            long rowsWritten;
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                rowsWritten = csvExporter.export(context, request, writer, processed -> {
                    if (++batchCount[0] % PROGRESS_PUBLISH_EVERY_N_BATCHES == 0) {
                        progressTracker.updateProgress(jobId, processed);
                        progressTracker.publish(jobId);
                    }
                });
            }

            progressTracker.updateProgress(jobId, rowsWritten);
            progressTracker.markCompleted(jobId, file.toString());
            progressTracker.publish(jobId);
        } catch (Exception e) {
            log.error("Export job {} failed", jobId, e);
            progressTracker.markFailed(jobId, e.getMessage());
            progressTracker.publish(jobId);
        }
    }
}
