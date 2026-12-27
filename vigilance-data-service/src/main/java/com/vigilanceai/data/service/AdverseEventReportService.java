package com.vigilanceai.data.service;

import com.vigilanceai.data.dto.AdverseEventReportRequest;
import com.vigilanceai.data.entity.AdverseEventReport;
import com.vigilanceai.data.entity.Drug;
import com.vigilanceai.data.entity.Severity;
import com.vigilanceai.data.exception.ResourceNotFoundException;
import com.vigilanceai.data.repository.AdverseEventReportRepository;
import com.vigilanceai.data.repository.DrugRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdverseEventReportService {

    private final AdverseEventReportRepository reportRepository;
    private final DrugRepository drugRepository;

    public AdverseEventReportService(AdverseEventReportRepository reportRepository, DrugRepository drugRepository) {
        this.reportRepository = reportRepository;
        this.drugRepository = drugRepository;
    }

    public List<AdverseEventReport> findAll(Long drugId, Severity severity) {
        if (drugId != null && severity != null) {
            return reportRepository.findByDrugIdAndSeverity(drugId, severity);
        }
        if (drugId != null) {
            return reportRepository.findByDrugId(drugId);
        }
        if (severity != null) {
            return reportRepository.findBySeverity(severity);
        }
        return reportRepository.findAll();
    }

    public AdverseEventReport findById(Long id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Adverse event report not found with id: " + id));
    }

    @Transactional
    public AdverseEventReport create(AdverseEventReportRequest request) {
        Drug drug = findDrug(request.drugId());
        AdverseEventReport report = new AdverseEventReport();
        applyRequest(report, request, drug);
        return reportRepository.save(report);
    }

    @Transactional
    public AdverseEventReport update(Long id, AdverseEventReportRequest request) {
        AdverseEventReport existing = findById(id);
        Drug drug = findDrug(request.drugId());
        applyRequest(existing, request, drug);
        return reportRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        AdverseEventReport existing = findById(id);
        reportRepository.delete(existing);
    }

    private Drug findDrug(Long drugId) {
        return drugRepository.findById(drugId)
                .orElseThrow(() -> new ResourceNotFoundException("Drug not found with id: " + drugId));
    }

    private void applyRequest(AdverseEventReport report, AdverseEventReportRequest request, Drug drug) {
        report.setCaseReference(request.caseReference());
        report.setReaction(request.reaction());
        report.setDescription(request.description());
        report.setSeverity(request.severity());
        report.setOutcome(request.outcome());
        report.setPatientAge(request.patientAge());
        report.setPatientSex(request.patientSex());
        report.setReportDate(request.reportDate() != null ? request.reportDate() : LocalDate.now());
        report.setReporterRole(request.reporterRole());
        report.setDrug(drug);
    }
}
