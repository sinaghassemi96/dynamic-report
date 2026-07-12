package com.sinasys.core.dao.dto;

import com.sinasys.core.dao.constants.ExportStatus;

import java.util.UUID;

public record ExportJobStatusDto(
        UUID jobId,
        String reportName,
        ExportStatus status,
        long processedRows,
        Long totalRows,
        String errorMessage,
        String downloadUrl
) {
}
