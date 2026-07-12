package com.sinasys.core.dao.dto;

import com.sinasys.core.dao.constants.Operator;

public record ReportFilter(
        String field,
        Operator operator,
        Object value
) {
}