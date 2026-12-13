package com.mybudget.server.controllers;

import com.mybudget.server.dto.importing.ImportBatchResponse;
import com.mybudget.server.dto.importing.ImportCheckResponse;
import com.mybudget.server.dto.importing.ImportRequest;
import com.mybudget.server.services.importing.ImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user/import")
public class ImportController {

    private final ImportService importService;

    // which rows are already there, before importing
    @PostMapping("/check")
    public ImportCheckResponse check(@RequestBody ImportRequest request) {
        return importService.check(request);
    }

    // all the rows or none (400 IMPORT_INVALID with each row's problem)
    @PostMapping
    public ResponseEntity<ImportBatchResponse> importRows(@RequestBody ImportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(importService.importRows(request));
    }

    @GetMapping
    public List<ImportBatchResponse> list() {
        return importService.list();
    }

    // deletes the rows of one import and puts the balances back
    @DeleteMapping("/{id}")
    public ImportBatchResponse undo(@PathVariable String id) {
        return importService.undo(id);
    }
}
