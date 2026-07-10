package com.sinasys.core.dao.repository;

import com.sinasys.core.dao.models.Metadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MetadataRepository extends JpaRepository<Metadata, UUID> {

    List<Metadata> findAllByEnabledIsTrue();

    Optional<Metadata> findByReportName(String reportName);

}
