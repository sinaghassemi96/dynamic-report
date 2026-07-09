package com.sinasys.core.dao.dto;

import lombok.Data;
import lombok.Value;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO for {@link com.sinasys.core.dao.models.Metadata}
 */
@Data
public class MetadataDto  {
    UUID id;
    String entityName;
    String displayName;
}