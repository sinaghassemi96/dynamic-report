package com.sinasys.core.controller;

import com.sinasys.core.service.MetadataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("metadata")
public class MetadataController {

    private final MetadataService service;

    @GetMapping
    public ResponseEntity<?> get(){
        return ResponseEntity
                .ok()
                .body(service.get());
    }

}
