package com.sinasys.core.controller;

import com.sinasys.core.dao.dto.ExportJobStatusDto;
import com.sinasys.core.dao.dto.ReportRequest;
import com.sinasys.core.dao.models.ExportJob;
import com.sinasys.core.dao.constants.ExportStatus;
import com.sinasys.core.service.ExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("report/export")
public class ExportController {

    private final ExportService exportService;

    @PostMapping
    public ResponseEntity<Map<String, UUID>> start(@RequestBody ReportRequest request) {
        UUID jobId = exportService.startExport(request);
        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(Map.of("jobId", jobId));
    }

    @GetMapping("{jobId}/status")
    public ResponseEntity<ExportJobStatusDto> status(@PathVariable UUID jobId) {
        return ResponseEntity.ok(exportService.getStatus(jobId));
    }

    @GetMapping("{jobId}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID jobId) {
        ExportJob job = exportService.getJob(jobId);

        if (job.getStatus() != ExportStatus.COMPLETED) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        Resource resource = new FileSystemResource(Path.of(job.getFilePath()));
        String filename = job.getReportName() + "-" + jobId + ".csv";

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(resource);
    }
}
