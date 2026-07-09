package com.sinasys.core.dao.models;


import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "mt_metadata")
public class Metadata extends BaseEntity {

    private String entityName;

    private String displayName;
}