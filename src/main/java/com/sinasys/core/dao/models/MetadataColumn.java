package com.sinasys.core.dao.models;

import com.sinasys.core.dao.constants.DataType;
import com.sinasys.core.dao.constants.JoinType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Setter
@Getter
@Table(name = "mt_metadata_column")
public class MetadataColumn extends BaseEntity {

    private String reportName;

    private String logicalName;

    /**
     * Descriptive only: the entity that conceptually owns this field (e.g.
     * "Invoice" for invoices.invoiceNumber shown on a Customer report). Not
     * used to resolve the report's root entity — that comes from
     * Metadata#reportName -> Metadata#entityName.
     */
    private String entityName;

    /**
     * Full dotted path from the report's root entity to this field, e.g.
     * "invoiceNumber", "customer.lastName", or "invoices.invoiceNumber".
     * A single segment means the field lives directly on the root entity;
     * more than one segment means every segment but the last is a join.
     */
    private String path;

    private String displayEn;

    private String displayFa;

    @Enumerated(EnumType.STRING)
    private DataType dataType;

    private boolean filterable;

    private boolean sortable;

    private boolean exportable;

    private boolean visible;

    /**
     * Join type applied to every association segment of {@link #path} when
     * this column is joinable. Ignored for single-segment paths.
     */
    @Enumerated(EnumType.STRING)
    private JoinType joinType = JoinType.INNER;

    public boolean isJoinable() {
        return path != null && path.indexOf('.') >= 0;
    }
}
