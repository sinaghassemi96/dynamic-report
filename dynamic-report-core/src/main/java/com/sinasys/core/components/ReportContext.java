package com.sinasys.core.components;

import com.sinasys.core.dao.models.MetadataColumn;

import java.util.Map;

/**
 * Resolved, ready-to-query shape of a ReportRequest: the JPA root entity and
 * the MetadataColumn definitions for every column referenced by the request
 * (selected columns plus any filtered-on columns). Shared by ReportBuilder
 * (JSON output) and CsvExporter (async CSV export) so both build the same
 * query the same way.
 */
public record ReportContext(
        Class<?> entityClass,
        Map<String, MetadataColumn> columns
) {
}
