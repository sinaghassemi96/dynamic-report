package com.sinasys.core.dao.models;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "mt_metadata")
public class Metadata extends BaseEntity {

    /**
     * The report name this metadata row defines. Authoritative source for
     * resolving a report's root JPA entity — ReportBuilder looks this up by
     * reportName instead of inferring it from MetadataColumn rows.
     */
    @Column(unique = true, nullable = false)
    private String reportName;

    private String entityName;

    private String displayName;
}