package com.sinasys.core.dao.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ReportRequest {
    private String reportName;
    private List<String> columns = new ArrayList<>();
    private List<ReportFilter> filters = new ArrayList<>();
    private List<ReportSort> sorts  = new ArrayList<>();
    private int page = 0;
    private int size = 10;
}