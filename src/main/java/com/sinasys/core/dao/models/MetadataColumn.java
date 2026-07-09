package com.sinasys.core.dao.models;

import com.sinasys.core.dao.constants.DataType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Setter
@Getter
@Table(name = "mt_metadata_column")
public class MetadataColumn extends BaseEntity {

    private String reportName;

    private String logicalName;

    private String entityName;

    private String path;

    private String displayEn;

    private String displayFa;

    @Enumerated(EnumType.STRING)
    private DataType dataType;

    private boolean filterable;

    private boolean sortable;

    private boolean exportable;

    private boolean visible;

    private boolean joinable;

    private String joinPath;
}