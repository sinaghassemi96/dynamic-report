package com.sinasys.core.exporter;

import com.sinasys.core.components.CriteriaQueryBuilder;
import com.sinasys.core.components.ReportContext;
import com.sinasys.core.dao.dto.ReportFilter;
import com.sinasys.core.dao.dto.ReportRequest;
import com.sinasys.core.dao.models.MetadataColumn;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Selection;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;

/**
 * Streams a report's rows straight to CSV in fixed-size batches, clearing
 * the persistence context between batches so exporting a huge result set
 * doesn't accumulate every fetched entity in memory.
 *
 * Unlike the interactive report (one row per root entity, to-many columns
 * nested as a list), CSV selects every requested column as its own scalar
 * SQL expression off the shared join graph. A to-many joined column (e.g.
 * invoices.invoiceNumber on a Customer report) then naturally multiplies SQL
 * rows — one CSV line per invoice, with the customer's columns repeated —
 * instead of collapsing into a single cell.
 */
@Component
@RequiredArgsConstructor
public class CsvExporter {

    private static final int BATCH_SIZE = 500;
    private static final int CLEAR_EVERY_N_BATCHES = 5;

    private final EntityManager entityManager;
    private final CriteriaQueryBuilder specificationBuilder;

    @Transactional(readOnly = true)
    public long count(ReportContext context, ReportRequest request) {
        return count(context.entityClass(), request, context.columns());
    }

    @Transactional(readOnly = true)
    public long export(ReportContext context, ReportRequest request, Writer writer, LongConsumer onProgress) throws IOException {
        return export(context.entityClass(), request, context.columns(), writer, onProgress);
    }

    private <T> long export(
            Class<T> entityClass,
            ReportRequest request,
            Map<String, MetadataColumn> columns,
            Writer writer,
            LongConsumer onProgress
    ) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(headerNames(request.getColumns(), columns))
                .build();

        long processed = 0;
        try (CSVPrinter printer = new CSVPrinter(writer, format)) {
            int page = 0;
            int batchesSinceClear = 0;

            while (true) {
                List<Tuple> batch = fetchBatch(entityClass, request, columns, page, BATCH_SIZE);
                if (batch.isEmpty()) {
                    break;
                }

                for (Tuple tuple : batch) {
                    List<Object> row = new ArrayList<>(request.getColumns().size());
                    for (String logicalName : request.getColumns()) {
                        row.add(formatValue(tuple.get(logicalName)));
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

    private <T> List<Tuple> fetchBatch(
            Class<T> entityClass,
            ReportRequest request,
            Map<String, MetadataColumn> columns,
            int page,
            int size
    ) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Tuple> cq = cb.createTupleQuery();
        Root<T> root = cq.from(entityClass);
        Map<String, Join<?, ?>> joinCache = new HashMap<>();

        Predicate predicate = specificationBuilder.buildPredicate(root, cb, request.getFilters(), columns, joinCache);
        if (predicate != null) {
            cq.where(predicate);
        }

        List<Selection<?>> selections = new ArrayList<>();
        for (String logicalName : request.getColumns()) {
            MetadataColumn col = columns.get(logicalName);
            Path<?> path = specificationBuilder.resolvePath(root, col, joinCache);
            selections.add(path.alias(logicalName));
        }
        cq.multiselect(selections);

        // Same ordering the interactive report would apply, plus a stable
        // tiebreaker on every entity reached by a join (root included) so
        // offset pagination across batches never skips or repeats a line,
        // even once a to-many join has multiplied rows.
        List<Order> orders = new ArrayList<>(
                specificationBuilder.buildSortOrders(root, cb, request.getSorts(), columns, joinCache));
        orders.add(cb.asc(root.get(idAttributeName(entityClass))));
        for (Join<?, ?> join : joinCache.values()) {
            orders.add(cb.asc(join.get(idAttributeName(join.getJavaType()))));
        }
        cq.orderBy(orders);

        TypedQuery<Tuple> query = entityManager.createQuery(cq);
        query.setFirstResult(page * size);
        query.setMaxResults(size);
        return query.getResultList();
    }

    private <T> long count(Class<T> entityClass, ReportRequest request, Map<String, MetadataColumn> columns) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<T> root = cq.from(entityClass);
        Map<String, Join<?, ?>> joinCache = new HashMap<>();

        Predicate predicate = specificationBuilder.buildPredicate(root, cb, request.getFilters(), columns, joinCache);
        if (predicate != null) {
            cq.where(predicate);
        }

        // Join the same columns the export itself selects (not just the
        // filtered-on ones) so a to-many display column shapes the FROM
        // clause here too — the count must match the flattened row count.
        for (String logicalName : request.getColumns()) {
            specificationBuilder.resolvePath(root, columns.get(logicalName), joinCache);
        }

        cq.select(cb.count(root));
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
        return value == null ? "" : value;
    }
}
