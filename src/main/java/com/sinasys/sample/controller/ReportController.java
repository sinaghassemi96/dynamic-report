package com.sinasys.sample.controller;

import com.sinasys.core.components.ReportBuilder;
import com.sinasys.core.dao.dto.ReportRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("report")
public class ReportController {

    private final ReportBuilder reportBuilder;

    @GetMapping
    public ResponseEntity<?> report(@RequestBody ReportRequest request){
        return ResponseEntity.ok(
                reportBuilder.execute(request)
        );
    }
}
