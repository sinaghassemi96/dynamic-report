// ReportBuilder.java
package com.sinasys.core.components;

import com.sinasys.core.dao.constants.Direction;
import com.sinasys.core.dao.dto.ReportFilter;
import com.sinasys.core.dao.dto.ReportRequest;
import com.sinasys.core.dao.dto.ReportSort;
import com.sinasys.core.dao.models.MetadataColumn;
import com.sinasys.core.dao.repository.MetadataColumnRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.beans.PropertyDescriptor;
import java.util.*;
import java.util.stream.Collectors;


@Component
@RequiredArgsConstructor
public class ReportBuilder {

    private final EntityManager entityManager;
    private final MetadataColumnRepository metadataColumnRepository;
    private final EntityRegistry entityRegistry; // maps entityName -> Class<?>
    private final CriteriaQueryBuilder specificationBuilder;

    public Page<Map<String, Object>> execute(ReportRequest request) {

        // ASSUMPTION: ReportRequest#reportName() identifies which set of
        // ReportColumn rows applies (a "report definition"), since ReportColumn
        // has a reportName field. Adjust if the lookup key is different.
        Map<String, MetadataColumn> columns = loadColumns(
                request.getReportName(),
                request.getColumns(),
                request.getFilters()
        );

        // ASSUMPTION: the "root" entity of the report is the entityName shared
        // by the non-joined columns. If you have an explicit request.entityName(),
        // use that instead — it's more robust than inferring it.
        String rootEntityName = resolveRootEntityName(columns);
        Class<?> entityClass = entityRegistry.resolve(rootEntityName);

        return executeQuery(entityClass, request, columns);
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

    private String resolveRootEntityName(Map<String, MetadataColumn> columns) {
        return columns.values().stream()
                .filter(c -> !c.isJoinable())
                .map(MetadataColumn::getEntityName)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Could not determine root entity for report"));
    }

    private <T> Page<Map<String, Object>> executeQuery(
            Class<T> entityClass,
            ReportRequest request,
            Map<String, MetadataColumn> columns
    ) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<T> cq = cb.createQuery(entityClass);
        Root<T> root = cq.from(entityClass);
        Predicate predicate = specificationBuilder.buildPredicate(root, cb, request.getFilters(), columns);
        if (predicate != null) cq.where(predicate);

        addSortOptions(root, request, cb, columns, cq);

        TypedQuery<T> query = entityManager.createQuery(cq);
        query.setFirstResult(request.getPage() * request.getSize());
        query.setMaxResults(request.getSize());

        List<T> results = query.getResultList();

        CriteriaQuery<Long> countCq = cb.createQuery(Long.class);
        Root<T> countRoot = countCq.from(entityClass);
        countCq.select(cb.count(countRoot));
        Predicate countPredicate = specificationBuilder.buildPredicate(countRoot, cb, request.getFilters(), columns);
        if (countPredicate != null) countCq.where(countPredicate);
        long total = entityManager.createQuery(countCq).getSingleResult();

        List<Map<String, Object>> mapped = results.stream()
                .map(entity -> mapResult(entity, request.getColumns(), columns))
                .toList();

        return new PageImpl<>(mapped, PageRequest.of(request.getPage(), request.getSize()), total);
    }

    private void addSortOptions(
            Root<?> root,
            ReportRequest request,
            CriteriaBuilder cb,
            Map<String, MetadataColumn> columns,
            CriteriaQuery<?> cq) {
        List<Order> orders = new ArrayList<>();

        if (request.getSorts() != null) {
            for (ReportSort sort : request.getSorts()) {

                MetadataColumn column = columns.get(sort.field());

                if (column == null) {
                    throw new IllegalArgumentException(
                            "Unknown sort field: " + sort.field()
                    );
                }

                    Path<?> path = specificationBuilder.resolvePath(root, column.getPath());

                orders.add(
                        sort.direction() == Direction.ASC
                                ? cb.asc(path)
                                : cb.desc(path)
                );
            }
        }

        if (!orders.isEmpty()) {
            cq.orderBy(orders);
        }
    }

    private <T> Map<String, Object> mapResult(
            T entity,
            List<String> requestedColumns,
            Map<String, MetadataColumn> columns
    ) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String logicalName : requestedColumns) {
            MetadataColumn col = columns.get(logicalName);
            result.put(logicalName, readProperty(entity, col.getPath()));
        }
        return result;
    }

    private Object readProperty(Object target, String path) {
        if (target == null || path == null || path.isBlank()) {
            return target;
        }

        return readProperty(target, path.split("\\."), 0);
    }

    private Object readProperty(
            Object current,
            String[] parts,
            int index
    ) {
        if (current == null) {
            return null;
        }

        if (index >= parts.length) {
            return current;
        }

        // If the current object is a collection, evaluate the remaining path
        // for every element in the collection.
        if (current instanceof Collection<?> collection) {
            return collection.stream()
                    .map(item -> readProperty(item, parts, index))
                    .toList();
        }

        try {
            Object value = new PropertyDescriptor(parts[index], current.getClass())
                    .getReadMethod()
                    .invoke(current);

            return readProperty(value, parts, index + 1);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Unable to read path '" +
                            String.join(".", Arrays.copyOfRange(parts, index, parts.length)) +
                            "' from " +
                            current.getClass().getSimpleName(),
                    e
            );
        }
    }
}