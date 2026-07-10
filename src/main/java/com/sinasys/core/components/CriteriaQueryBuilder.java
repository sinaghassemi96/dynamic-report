package com.sinasys.core.components;// CriteriaQueryBuilder.java

import com.sinasys.core.dao.constants.DataType;
import com.sinasys.core.dao.constants.Direction;
import com.sinasys.core.dao.constants.JoinType;
import com.sinasys.core.dao.dto.ReportFilter;
import com.sinasys.core.dao.dto.ReportSort;
import com.sinasys.core.dao.models.MetadataColumn;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class CriteriaQueryBuilder {

    public <T> Predicate buildPredicate(
            Root<T> root,
            CriteriaBuilder cb,
            List<ReportFilter> filters,
            Map<String, MetadataColumn> columns,
            Map<String, Join<?, ?>> joinCache
    ) {
        List<Predicate> predicates = new ArrayList<>();
        for (ReportFilter filter : filters) {
            MetadataColumn column = columns.get(filter.field());
            predicates.add(createPredicate(root, cb, column, filter, joinCache));
        }
        return predicates.isEmpty() ? null : cb.and(predicates.toArray(new Predicate[0]));
    }

    /**
     * Builds ORDER BY clauses for the requested sorts, reusing joinCache so a
     * field referenced by both a filter and a sort within the same query
     * doesn't produce a duplicate join. Shared by ReportBuilder (interactive
     * paging) and CsvExporter (async export) so both order rows identically.
     */
    public <T> List<Order> buildSortOrders(
            Root<T> root,
            CriteriaBuilder cb,
            List<ReportSort> sorts,
            Map<String, MetadataColumn> columns,
            Map<String, Join<?, ?>> joinCache
    ) {
        List<Order> orders = new ArrayList<>();
        if (sorts == null) {
            return orders;
        }

        for (ReportSort sort : sorts) {
            MetadataColumn column = columns.get(sort.field());
            if (column == null) {
                throw new IllegalArgumentException("Unknown sort field: " + sort.field());
            }

            Path<?> path = resolvePath(root, column, joinCache);
            orders.add(sort.direction() == Direction.ASC ? cb.asc(path) : cb.desc(path));
        }

        return orders;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Predicate createPredicate(
            Root<?> root,
            CriteriaBuilder cb,
            MetadataColumn column,
            ReportFilter filter,
            Map<String, Join<?, ?>> joinCache
    ) {
        Path<?> path = resolvePath(root, column, joinCache);
        Object value = convert(filter.value(), column.getDataType());

        return switch (filter.operator()) {
            case EQUAL -> cb.equal(path, value);
            case LIKE -> cb.like(path.as(String.class), "%" + escapeLike(String.valueOf(value)) + "%", '\\');
            case GREATER_THAN -> cb.greaterThan((Path<Comparable>) path, (Comparable) value);
            case LESS_THAN -> cb.lessThan((Path<Comparable>) path, (Comparable) value);
        };
    }

    private String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /**
     * Resolves a MetadataColumn's dotted path from the query root, joining
     * (and caching, per-query) every association segment but the last. The
     * same joinCache must be reused across every column resolved within one
     * query execution (predicates, sorts) so a field referenced by both a
     * filter and a sort doesn't produce a duplicate join.
     */
    public Path<?> resolvePath(
            From<?, ?> root,
            MetadataColumn column,
            Map<String, Join<?, ?>> joinCache
    ) {
        String[] segments = column.getPath().split("\\.");
        From<?, ?> current = root;
        StringBuilder cacheKeyBuilder = new StringBuilder();

        for (int i = 0; i < segments.length - 1; i++) {
            cacheKeyBuilder.append(segments[i]);
            String cacheKey = cacheKeyBuilder.toString();

            Join<?, ?> join = joinCache.get(cacheKey);
            if (join == null) {
                jakarta.persistence.criteria.JoinType joinType = column.getJoinType() == JoinType.LEFT
                        ? jakarta.persistence.criteria.JoinType.LEFT
                        : jakarta.persistence.criteria.JoinType.INNER;
                join = current.join(segments[i], joinType);
                joinCache.put(cacheKey, join);
            }
            current = join;
            cacheKeyBuilder.append(".");
        }

        return current.get(segments[segments.length - 1]);
    }

    private Object convert(Object rawValue, DataType type) {
        if (rawValue == null) return null;
        String s = rawValue.toString();
        return switch (type) {
            case STRING -> s;
            case INTEGER -> Integer.valueOf(s);
            case LONG -> Long.valueOf(s);
            case DECIMAL -> new BigDecimal(s);
            case DATE -> LocalDate.parse(s);
            case DATETIME -> LocalDateTime.parse(s);
            case BOOLEAN -> Boolean.valueOf(s);
            case UUID -> UUID.fromString(s);
        };
    }
}
