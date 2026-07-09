package com.sinasys.core.service;

import com.sinasys.core.dao.dto.MetadataDto;
import com.sinasys.core.dao.mapper.MetadataMapper;
import com.sinasys.core.dao.repository.MetadataRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MetadataService {

    private final MetadataRepository repository;
    private final MetadataMapper mapper;

    public List<MetadataDto> get() {
        return repository.findAllByEnabledIsTrue()
                .stream()
                .map(mapper::toDto)
                .toList();
    }
}
