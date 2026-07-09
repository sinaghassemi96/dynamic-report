package com.sinasys.core.dao.dto;

import com.sinasys.core.dao.constants.Direction;

public record ReportSort(
        String field,
        Direction direction
) {
}
