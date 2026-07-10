package com.sinasys.core.dao.models;

import com.sinasys.core.dao.constants.ExportStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "exp_export_job")
public class ExportJob extends BaseEntity {

    private String reportName;

    @Column(columnDefinition = "text", nullable = false)
    private String requestPayload;

    @Enumerated(EnumType.STRING)
    private ExportStatus status;

    private Long totalRows;

    private long processedRows;

    private String filePath;

    @Column(columnDefinition = "text")
    private String errorMessage;
}
