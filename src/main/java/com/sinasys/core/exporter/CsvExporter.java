package com.sinasys.core.exporter;

import com.sinasys.core.components.CriteriaQueryBuilder;
import com.sinasys.core.components.EntityPropertyReader;
import com.sinasys.core.components.ReportContext;
import com.sinasys.core.dao.dto.ReportFilter;
import com.sinasys.core.dao.dto.ReportRequest;
import com.sinasys.core.dao.models.MetadataColumn;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;
import java.util.stream.Collectors;

/**
 * Streams a report's rows straight to CSV in fixed-size batches, clearing
 * the persistence context between batches so exporting a huge result set
 * doesn't accumulate every fetched entity in memory.
 */
@Component
@RequiredArgsConstructor
public class CsvExporter {

    private static final int BATCH_SIZE = 500;
    private static final int CLEAR_EVERY_N_BATCHES = 5;

    private final EntityManager entityManager;
    private final CriteriaQueryBuilder specificationBuilder;
    private final EntityPropertyReader propertyReader;

    @Transactional(readOnly = true)
    public long count(ReportContext context, ReportRequest request) {
        return count(context.entityClass(), request.getFilters(), context.columns());
    }

    @Transactional(readOnly = true)
    public long export(ReportContext context, ReportRequest request, Writer writer, LongConsumer onProgress) throws IOException {
        return export(context.entityClass(), context, request, writer, onProgress);
    }

    private <T> long export(Class<T> entityClass, ReportContext context, ReportRequest request, Writer writer, LongConsumer onProgress) throws IOException {
        Map<String, MetadataColumn> columns = context.columns();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(headerNames(request.getColumns(), columns))
                .build();

        long processed = 0;
        try (CSVPrinter printer = new CSVPrinter(writer, format)) {
            int page = 0;
            int batchesSinceClear = 0;

            while (true) {
                List<T> batch = fetchBatch(entityClass, request, columns, page, BATCH_SIZE);
                if (batch.isEmpty()) {
                    break;
                }

                for (T entity : batch) {
                    List<Object> row = new ArrayList<>(request.getColumns().size());
                    for (String logicalName : request.getColumns()) {
                        MetadataColumn col = columns.get(logicalName);
                        row.add(formatValue(propertyReader.read(entity, col.getPath())));
                    }
                    printer.printRecord(row);
                }

                processed += batch.size();
                onProgress.accept(processed);

                boolean lastBatch = batch.size() < BATCH_SIZE;
                if (lastBatch) {
                    break;
                }

                page++;
                if (++batchesSinceClear >= CLEAR_EVERY_N_BATCHES) {
                    printer.flush();
                    entityManager.clear();
                    batchesSinceClear = 0;
                }
            }
            printer.flush();
        }
        return processed;
    }

    private <T> List<T> fetchBatch(
            Class<T> entityClass,
            ReportRequest request,
            Map<String, MetadataColumn> columns,
            int page,
            int size
    ) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> cq = cb.createQuery(entityClass);
        Root<T> root = cq.from(entityClass);
        Map<String, Join<?, ?>> joinCache = new HashMap<>();

        Predicate predicate = specificationBuilder.buildPredicate(root, cb, request.getFilters(), columns, joinCache);
        if (predicate != null) {
            cq.where(predicate);
        }

        // Same ordering the interactive report would apply, plus a stable
        // tiebreaker on the primary key so offset pagination across batches
        // never skips or repeats rows for ties in the requested sort.
        List<Order> orders = new ArrayList<>(
                specificationBuilder.buildSortOrders(root, cb, request.getSorts(), columns, joinCache));
        orders.add(cb.asc(root.get(idAttributeName(entityClass))));
        cq.orderBy(orders);

        // A to-many joined column in a filter or sort multiplies root rows in
        // the SQL result; distinct collapses that back down to one row per
        // root entity so batch pagination doesn't skip/repeat/duplicate rows.
        if (!joinCache.isEmpty()) {
            cq.distinct(true);
        }

        TypedQuery<T> query = entityManager.createQuery(cq);
        query.setFirstResult(page * size);
        query.setMaxResults(size);
        return query.getResultList();
    }

    private <T> long count(Class<T> entityClass, List<ReportFilter> filters, Map<String, MetadataColumn> columns) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<T> root = cq.from(entityClass);

        Map<String, Join<?, ?>> joinCache = new HashMap<>();
        Predicate predicate = specificationBuilder.buildPredicate(root, cb, filters, columns, joinCache);
        if (predicate != null) {
            cq.where(predicate);
        }
        cq.select(joinCache.isEmpty() ? cb.count(root) : cb.countDistinct(root));

        return entityManager.createQuery(cq).getSingleResult();
    }

    private String idAttributeName(Class<?> entityClass) {
        return entityManager.getMetamodel().entity(entityClass).getId(Object.class).getName();
    }

    private String[] headerNames(List<String> requestedColumns, Map<String, MetadataColumn> columns) {
        return requestedColumns.stream()
                .map(name -> {
                    MetadataColumn col = columns.get(name);
                    String display = col.getDisplayEn();
                    return (display != null && !display.isBlank()) ? display : name;
                })
                .toArray(String[]::new);
    }

    private Object formatValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream()
                    .map(this::formatValue)
                    .map(String::valueOf)
                    .collect(Collectors.joining("; "));
        }
        return value;
    }
}
