package com.sinasys.core.dao.repository;

import com.sinasys.core.dao.models.MetadataColumn;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Set;

public interface MetadataColumnRepository extends JpaRepository<MetadataColumn,Long> {

    List<MetadataColumn> findByReportNameAndLogicalNameIn(String name, Set<String> requested);

}
