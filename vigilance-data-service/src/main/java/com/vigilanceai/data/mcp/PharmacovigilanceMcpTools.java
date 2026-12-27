package com.vigilanceai.data.mcp;

import com.vigilanceai.data.entity.AdverseEventReport;
import com.vigilanceai.data.entity.Drug;
import com.vigilanceai.data.entity.Severity;
import com.vigilanceai.data.repository.AdverseEventReportRepository;
import com.vigilanceai.data.repository.DrugRepository;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class PharmacovigilanceMcpTools {

    private final DrugRepository drugRepository;
    private final AdverseEventReportRepository reportRepository;

    public PharmacovigilanceMcpTools(
            DrugRepository drugRepository,
            AdverseEventReportRepository reportRepository
    ) {
        this.drugRepository = drugRepository;
        this.reportRepository = reportRepository;
    }

    @McpTool(
            name = "list_all_drugs",
            description = "List all drugs registered in the VigilanceAI MySQL database. " +
                    "Use when the user asks which drugs are tracked or wants an overview of registered medications. " +
                    "Do NOT use when searching for adverse reaction reports or scientific literature."
    )
    public List<Map<String, Object>> listAllDrugs() {
        return drugRepository.findAll().stream()
                .map(this::toDrugMap)
                .toList();
    }

    @McpTool(
            name = "get_drug_details",
            description = "Get structured details (active ingredient, therapeutic class, manufacturer) for one specific drug by name. " +
                    "Use when the user asks about a drug's metadata in the database. " +
                    "Do NOT use to retrieve ADR reports or general medical advice."
    )
    public Map<String, Object> getDrugDetails(
            @McpToolParam(description = "Exact or partial drug name, e.g. Amoxicillin, Ibuprofen, Warfarin", required = true)
            String drugName
    ) {
        Drug drug = findDrug(drugName);
        if (drug == null) {
            return Map.of("found", false, "message", "No drug found in database matching: " + drugName);
        }
        return Map.of("found", true, "drug", toDrugMap(drug));
    }

    @McpTool(
            name = "get_adverse_reports_by_drug",
            description = "Retrieve all adverse drug reaction (ADR) reports linked to a specific drug in the MySQL database. " +
                    "Use when the user asks for details, reactions, outcomes, or case references (VIG-xxxx) for a named drug. " +
                    "Do NOT use if you only need the numeric count (use count_adverse_reports_by_drug) or when searching PDF/TXT reference documents."
    )
    public Map<String, Object> getAdverseReportsByDrug(
            @McpToolParam(description = "Exact or partial drug name, e.g. Amoxicillin, Warfarin", required = true)
            String drugName
    ) {
        Drug drug = findDrug(drugName);
        if (drug == null) {
            return Map.of("found", false, "message", "No drug found in database matching: " + drugName);
        }
        List<AdverseEventReport> reports = reportRepository.findByDrugId(drug.getId());
        return Map.of(
                "found", true,
                "drug", toDrugMap(drug),
                "count", reports.size(),
                "reports", reports.stream().map(this::toReportMap).toList()
        );
    }

    @McpTool(
            name = "count_adverse_reports_by_drug",
            description = "Return the exact count and severity breakdown of ADR reports registered for a specific drug. " +
                    "Use when the user asks 'how many cases/reports' exist for a drug. " +
                    "Do NOT use when the user needs full narrative descriptions of individual reports."
    )
    public Map<String, Object> countAdverseReportsByDrug(
            @McpToolParam(description = "Drug name to count ADR reports for, e.g. Amoxicillin", required = true)
            String drugName
    ) {
        Drug drug = findDrug(drugName);
        if (drug == null) {
            return Map.of("found", false, "totalReports", 0, "message", "No drug found matching: " + drugName);
        }
        List<AdverseEventReport> reports = reportRepository.findByDrugId(drug.getId());
        Map<String, Long> bySeverity = reports.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getSeverity().name(),
                        Collectors.counting()
                ));
        return Map.of(
                "found", true,
                "drugName", drug.getName(),
                "totalReports", reports.size(),
                "bySeverity", bySeverity
        );
    }

    @McpTool(
            name = "get_adverse_reports_by_severity",
            description = "List all ADR reports matching a given severity level in the MySQL database. " +
                    "Use when the user asks for mild, moderate, severe, or life-threatening cases across all drugs. " +
                    "Do NOT use to search by drug name or free-text reaction symptoms."
    )
    public Map<String, Object> getAdverseReportsBySeverity(
            @McpToolParam(description = "Severity level: MILD, MODERATE, SEVERE, or LIFE_THREATENING", required = true)
            String severity
    ) {
        Severity level;
        try {
            level = Severity.valueOf(severity.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return Map.of(
                    "found", false,
                    "message", "Invalid severity '" + severity + "'. Allowed values: MILD, MODERATE, SEVERE, LIFE_THREATENING."
            );
        }
        List<AdverseEventReport> reports = reportRepository.findBySeverity(level);
        return Map.of(
                "found", !reports.isEmpty(),
                "severity", level.name(),
                "count", reports.size(),
                "reports", reports.stream().map(this::toReportMap).toList()
        );
    }

    @McpTool(
            name = "search_adverse_reports_by_reaction",
            description = "Search registered ADR reports in MySQL whose reaction matches a keyword (e.g. 'bleeding', 'rash', 'acidosis', 'anaphylactic'). " +
                    "Use when the user asks for structured database cases involving a specific symptom or reaction. " +
                    "Do NOT use for unstructured guidelines or PDF literature search."
    )
    public Map<String, Object> searchAdverseReportsByReaction(
            @McpToolParam(description = "Reaction keyword to search for, e.g. bleeding, rash, shock", required = true)
            String reactionKeyword
    ) {
        List<AdverseEventReport> reports = reportRepository.findByReactionContainingIgnoreCase(reactionKeyword.trim());
        return Map.of(
                "found", !reports.isEmpty(),
                "keyword", reactionKeyword,
                "count", reports.size(),
                "reports", reports.stream().map(this::toReportMap).toList()
        );
    }

    private Drug findDrug(String drugName) {
        if (drugName == null || drugName.isBlank()) {
            return null;
        }
        String target = drugName.trim().toLowerCase();
        return drugRepository.findByNameIgnoreCase(drugName.trim())
                .orElseGet(() -> drugRepository.findAll().stream()
                        .filter(d -> d.getName().toLowerCase().contains(target))
                        .findFirst()
                        .orElse(null));
    }

    private Map<String, Object> toDrugMap(Drug drug) {
        return Map.of(
                "id", drug.getId(),
                "name", drug.getName(),
                "activeIngredient", drug.getActiveIngredient(),
                "therapeuticClass", drug.getTherapeuticClass() == null ? "" : drug.getTherapeuticClass(),
                "manufacturer", drug.getManufacturer() == null ? "" : drug.getManufacturer()
        );
    }

    private Map<String, Object> toReportMap(AdverseEventReport r) {
        return Map.of(
                "id", r.getId(),
                "caseReference", r.getCaseReference(),
                "drugName", r.getDrug().getName(),
                "reaction", r.getReaction(),
                "description", r.getDescription() == null ? "" : r.getDescription(),
                "severity", r.getSeverity().name(),
                "outcome", r.getOutcome() == null ? "UNKNOWN" : r.getOutcome().name(),
                "patientAge", r.getPatientAge() == null ? "N/A" : r.getPatientAge(),
                "patientSex", r.getPatientSex() == null ? "N/A" : r.getPatientSex(),
                "reportDate", r.getReportDate() == null ? "N/A" : r.getReportDate().toString()
        );
    }
}
