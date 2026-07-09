package com.sinasys.core.dao.mapper;

import com.sinasys.core.dao.dto.MetadataDto;
import com.sinasys.core.dao.models.Metadata;
import org.mapstruct.Mapper;

@Mapper(
        componentModel = "spring"
)
public interface MetadataMapper {

    MetadataDto toDto(Metadata metadata);

}
