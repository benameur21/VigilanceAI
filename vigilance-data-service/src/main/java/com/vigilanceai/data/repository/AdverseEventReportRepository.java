package com.vigilanceai.data.repository;

import com.vigilanceai.data.entity.AdverseEventReport;
import com.vigilanceai.data.entity.Severity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdverseEventReportRepository extends JpaRepository<AdverseEventReport, Long> {

    List<AdverseEventReport> findByDrugId(Long drugId);

    List<AdverseEventReport> findBySeverity(Severity severity);

    List<AdverseEventReport> findByDrugIdAndSeverity(Long drugId, Severity severity);

    List<AdverseEventReport> findByDrugNameContainingIgnoreCase(String drugName);

    List<AdverseEventReport> findByReactionContainingIgnoreCase(String reaction);

    boolean existsByCaseReferenceIgnoreCase(String caseReference);
}
