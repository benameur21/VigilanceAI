package com.vigilanceai.data.controller;

import com.vigilanceai.data.dto.AdverseEventReportRequest;
import com.vigilanceai.data.entity.AdverseEventReport;
import com.vigilanceai.data.entity.Severity;
import com.vigilanceai.data.service.AdverseEventReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class AdverseEventReportController {

    private final AdverseEventReportService reportService;

    public AdverseEventReportController(AdverseEventReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public List<AdverseEventReport> getAll(
            @RequestParam(required = false) Long drugId,
            @RequestParam(required = false) Severity severity
    ) {
        return reportService.findAll(drugId, severity);
    }

    @GetMapping("/{id}")
    public AdverseEventReport getById(@PathVariable Long id) {
        return reportService.findById(id);
    }

    @PostMapping
    public ResponseEntity<AdverseEventReport> create(@Valid @RequestBody AdverseEventReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportService.create(request));
    }

    @PutMapping("/{id}")
    public AdverseEventReport update(
            @PathVariable Long id,
            @Valid @RequestBody AdverseEventReportRequest request
    ) {
        return reportService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        reportService.delete(id);
    }
}
