// ReportBuilder.java
package com.sinasys.core.components;

import com.sinasys.core.dao.dto.ReportFilter;
import com.sinasys.core.dao.dto.ReportRequest;
import com.sinasys.core.dao.models.Metadata;
import com.sinasys.core.dao.models.MetadataColumn;
import com.sinasys.core.dao.repository.MetadataColumnRepository;
import com.sinasys.core.dao.repository.MetadataRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;


@Component
@RequiredArgsConstructor
public class ReportBuilder {

    private final EntityManager entityManager;
    private final MetadataRepository metadataRepository;
    private final MetadataColumnRepository metadataColumnRepository;
    private final EntityRegistry entityRegistry;
    private final CriteriaQueryBuilder specificationBuilder;
    private final EntityPropertyReader propertyReader;

    public Page<Map<String, Object>> execute(ReportRequest request) {
        ReportContext context = prepare(request);
        return executeQuery(context.entityClass(), request, context.columns());
    }

    /**
     * Resolves a ReportRequest into its JPA root entity and MetadataColumn
     * definitions, without running the query. Reused by CsvExporter so async
     * exports build the exact same query the interactive report does.
     */
    public ReportContext prepare(ReportRequest request) {
        Map<String, MetadataColumn> columns = loadColumns(
                request.getReportName(),
                request.getColumns(),
                request.getFilters()
        );

        Class<?> entityClass = resolveRootEntity(request.getReportName());

        return new ReportContext(entityClass, columns);
    }

    private Class<?> resolveRootEntity(String reportName) {
        Metadata metadata = metadataRepository.findByReportName(reportName)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No report definition found for reportName '" + reportName + "'"));
        return entityRegistry.resolve(metadata.getEntityName());
    }

    private Map<String, MetadataColumn> loadColumns(
            String reportName,
            List<String> requestedColumns,
            List<ReportFilter> filters
    ) {
        Set<String> requested = new LinkedHashSet<>(requestedColumns);
        if (!CollectionUtils.isEmpty(filters)) {
            filters.forEach(f -> requested.add(f.field())); // ASSUMPTION: ReportFilter#field() is the logicalName
        }

        List<MetadataColumn> found = metadataColumnRepository
                .findByReportNameAndLogicalNameIn(reportName, requested);

        Map<String, MetadataColumn> byLogicalName = found.stream()
                .collect(Collectors.toMap(MetadataColumn::getLogicalName, c -> c));

        for (String column : requested) {
            MetadataColumn col = byLogicalName.get(column);
            if (col == null) {
                throw new IllegalArgumentException(
                        "Column '" + column + "' is not defined for report '" + reportName + "'"
                );
            }
            if (!col.isVisible() && requestedColumns.contains(column)) {
                throw new IllegalArgumentException("Column '" + column + "' is not visible");
            }
        }

        // in loadColumns(), fail fast at request time on misconfigured metadata
        for (MetadataColumn col : found) {
            if (col.getPath() == null || col.getPath().isBlank()) {
                throw new IllegalStateException(
                        "MetadataColumn '" + col.getLogicalName() + "' has no path configured");
            }
            if (col.isFilterable() && col.getDataType() == null) {
                throw new IllegalStateException(
                        "MetadataColumn '" + col.getLogicalName() + "' is filterable but has no dataType");
            }
        }

        // enforce filterable separately from visible, since a column can be
        // filterable without being selected/visible in output
        for (ReportFilter filter : filters) {
            MetadataColumn col = byLogicalName.get(filter.field());
            if (!col.isFilterable()) {
                throw new IllegalArgumentException(
                        "Column '" + filter.field() + "' is not filterable"
                );
            }
        }

        return byLogicalName;
    }

    private <T> Page<Map<String, Object>> executeQuery(
            Class<T> entityClass,
            ReportRequest request,
            Map<String, MetadataColumn> columns
    ) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<T> cq = cb.createQuery(entityClass);
        Root<T> root = cq.from(entityClass);
        Map<String, Join<?, ?>> joinCache = new HashMap<>();
        Predicate predicate = specificationBuilder.buildPredicate(root, cb, request.getFilters(), columns, joinCache);
        if (predicate != null) cq.where(predicate);

        List<Order> orders = specificationBuilder.buildSortOrders(root, cb, request.getSorts(), columns, joinCache);
        if (!orders.isEmpty()) cq.orderBy(orders);

        // A to-many joined column in a filter or sort multiplies root rows in
        // the SQL result; distinct collapses that back down to one row per
        // root entity so pagination and mapping stay correct.
        if (!joinCache.isEmpty()) cq.distinct(true);

        TypedQuery<T> query = entityManager.createQuery(cq);
        query.setFirstResult(request.getPage() * request.getSize());
        query.setMaxResults(request.getSize());

        List<T> results = query.getResultList();

        CriteriaQuery<Long> countCq = cb.createQuery(Long.class);
        Root<T> countRoot = countCq.from(entityClass);
        Map<String, Join<?, ?>> countJoinCache = new HashMap<>();
        Predicate countPredicate = specificationBuilder.buildPredicate(countRoot, cb, request.getFilters(), columns, countJoinCache);
        if (countPredicate != null) countCq.where(countPredicate);
        countCq.select(countJoinCache.isEmpty() ? cb.count(countRoot) : cb.countDistinct(countRoot));
        long total = entityManager.createQuery(countCq).getSingleResult();

        List<Map<String, Object>> mapped = results.stream()
                .map(entity -> mapResult(entity, request.getColumns(), columns))
                .toList();

        return new PageImpl<>(mapped, PageRequest.of(request.getPage(), request.getSize()), total);
    }

    private <T> Map<String, Object> mapResult(
            T entity,
            List<String> requestedColumns,
            Map<String, MetadataColumn> columns
    ) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String logicalName : requestedColumns) {
            MetadataColumn col = columns.get(logicalName);
            result.put(logicalName, propertyReader.read(entity, col.getPath()));
        }
        return result;
    }
}
