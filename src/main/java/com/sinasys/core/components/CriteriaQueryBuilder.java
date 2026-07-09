package com.sinasys.core.components;// CriteriaQueryBuilder.java

import com.sinasys.core.dao.constants.DataType;
import com.sinasys.core.dao.dto.ReportFilter;
import com.sinasys.core.dao.models.MetadataColumn;
import jakarta.persistence.criteria.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class CriteriaQueryBuilder {

    public <T> Predicate buildPredicate(
            Root<T> root,
            CriteriaBuilder cb,
            List<ReportFilter> filters,
            Map<String, MetadataColumn> columns
    ) {
        // one join cache per query execution — pass it through so
        // both the WHERE predicates and the SELECT-side property reads
        // (if you ever move those into the query itself) reuse the same joins
        Map<String, Join<?, ?>> joinCache = new HashMap<>();

        List<Predicate> predicates = new ArrayList<>();
        for (ReportFilter filter : filters) {
            MetadataColumn column = columns.get(filter.field());
            predicates.add(createPredicate(root, cb, column, filter, joinCache));
        }
        return predicates.isEmpty() ? null : cb.and(predicates.toArray(new Predicate[0]));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Predicate createPredicate(
            Root<?> root,
            CriteriaBuilder cb,
            MetadataColumn column,
            ReportFilter filter,
            Map<String, Join<?, ?>> joinCache
    ) {
        Path<?> path = column.isJoinable()
                ? resolveJoinPath(root, column.getJoinPath(), column.getPath(), joinCache)
                : root.get(column.getPath());

        Object value = convert(filter.value(), column.getDataType());

        return switch (filter.operator()) {
            case EQUAL -> cb.equal(path, value);
            case LIKE -> cb.like(path.as(String.class), "%" + value + "%");
            case GREATER_THAN -> cb.greaterThan((Path<Comparable>) path, (Comparable) value);
            case LESS_THAN -> cb.lessThan((Path<Comparable>) path, (Comparable) value);
        };
    }

    /**
     * joinPath may itself be dotted (e.g. "customer.address") for nested
     * associations. Each segment is joined once and cached; the final
     * `path` (e.g. "city") is read off the last join, not joined itself.
     */
    private Path<?> resolveJoinPath(
            Root<?> root,
            String joinPath,
            String finalField,
            Map<String, Join<?, ?>> joinCache
    ) {
        String[] segments = joinPath.split("\\.");
        From<?, ?> current = root;
        StringBuilder cacheKeyBuilder = new StringBuilder();

        for (String segment : segments) {
            cacheKeyBuilder.append(segment);
            String cacheKey = cacheKeyBuilder.toString();

            Join<?, ?> join = joinCache.get(cacheKey);
            if (join == null) {
                // INNER by default; expose join type on MetadataColumn if you
                // need LEFT joins for optional associations (see note below)
                join = current.join(segment, JoinType.INNER);
                joinCache.put(cacheKey, join);
            }
            current = join;
            cacheKeyBuilder.append(".");
        }

        return current.get(finalField);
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
            case UUID -> null;
        };
    }

    public Path<?> resolvePath(
            Root<?> root,
            String path
    ) {
        String[] segments = path.split("\\.");

        Path<?> current = root;

        for (String segment : segments) {
            current = current.get(segment);
        }

        return current;
    }
}