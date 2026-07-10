package com.sinasys.core.service;

import com.sinasys.core.dao.constants.ExportStatus;
import com.sinasys.core.dao.dto.ExportJobStatusDto;
import com.sinasys.core.dao.models.ExportJob;

final class ExportDtoMapper {

    private ExportDtoMapper() {
    }

    static ExportJobStatusDto toDto(ExportJob job) {
        String downloadUrl = job.getStatus() == ExportStatus.COMPLETED
                ? "/report/export/" + job.getId() + "/download"
                : null;

        return new ExportJobStatusDto(
                job.getId(),
                job.getReportName(),
                job.getStatus(),
                job.getProcessedRows(),
                job.getTotalRows(),
                job.getErrorMessage(),
                downloadUrl
        );
    }
}
